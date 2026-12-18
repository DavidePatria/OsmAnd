package net.osmand.plus.plugins.junction

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.gson.Gson
import net.osmand.PlatformUtil
import net.osmand.plus.OsmandApplication
import net.osmand.plus.routing.NextDirectionInfo
import net.osmand.plus.routing.RouteCalculationResult
import net.osmand.plus.settings.backend.ApplicationMode
import net.osmand.router.junction.JunctionCompiler
import net.osmand.router.junction.JunctionFixClock
import net.osmand.router.junction.JunctionGeometry
import net.osmand.router.junction.JunctionRoadReader
import net.osmand.router.junction.JunctionProgress
import net.osmand.router.junction.JunctionSnapshotCache
import net.osmand.router.junction.JunctionSnapshotCache.State
import net.osmand.router.junction.JunctionWindow
import net.osmand.router.junction.JunctionLayers
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicReference

/** Optional read-only exporter. Routing observation is serialized with UI lifecycle;
 * map IO/geometry use one worker and worker-owned streams. No native router changes.
 */
class JunctionSnapshotProvider(private val app: OsmandApplication) : AutoCloseable {
    @Volatile private var closed = false
    private val cache = JunctionSnapshotCache()
    private val fixClock = JunctionFixClock()
    private val main = Handler(Looper.getMainLooper())
    private val pending = AtomicReference<FutureTask<Bundle?>?>()
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "JunctionGeometry").apply { isDaemon = true }
    }
    private var retryJunction = -1
    private var retryRoute: RouteCalculationResult? = null
    private var retryProfile: JunctionCompiler.RoadProfile? = null
    private var retryAfter = 0L
    private val gson = Gson()

    /** Disable invalidates in-flight tickets before releasing the worker and UI callbacks. */
    override fun close() {
        closed = true
        cache.observe(null, -1, State.UNAVAILABLE)
        pending.getAndSet(null)?.cancel(false)
        main.removeCallbacksAndMessages(null)
        worker.shutdownNow()
    }

    /** Never wait for map work. A busy UI returns absent data, never old guidance. */
    fun snapshot(): Bundle? {
        if (closed) return null
        if (Looper.myLooper() == Looper.getMainLooper()) return try {
            capture()?.let { ageAdjusted(it) }
        } catch (error: Exception) {
            LOG.error("Junction snapshot observation failed", error)
            null
        }
        var task = pending.get()
        if (task == null) {
            val created = FutureTask<Bundle?> { capture() }
            if (pending.compareAndSet(null, created)) {
                task = created
                main.post {
                    try {
                        if (!closed) created.run() else created.cancel(false)
                    } finally { pending.compareAndSet(created, null) }
                }
            } else task = pending.get()
        }
        return try {
            val result = task?.get(200, TimeUnit.MILLISECONDS) ?: return null
            if (closed) null else ageAdjusted(result)
        } catch (_: java.util.concurrent.CancellationException) {
            null
        } catch (_: TimeoutException) {
            null
        } catch (error: Exception) {
            if (error is InterruptedException) Thread.currentThread().interrupt()
            LOG.error("Junction snapshot observation failed", error)
            null
        }
    }

    private fun ageAdjusted(result: Bundle): Bundle {
        val elapsed = SystemClock.elapsedRealtime() - result.getLong("capturedElapsedMs")
        return Bundle(result).apply { putInt("exportAgeMs", if (elapsed < 0) 60_000 else elapsed.coerceAtMost(60_000).toInt()) }
    }

    private fun capture(): Bundle? {
        check(Looper.myLooper() == Looper.getMainLooper())
        if (closed) return null
        val helper = app.routingHelper
        var capturedAt = 0L
        val scene = synchronized(helper) {
            val now = SystemClock.elapsedRealtime()
            capturedAt = now
            val route = helper.route
            val roadProfile = if (helper.appMode.isDerivedRoutingFrom(ApplicationMode.BICYCLE))
                JunctionCompiler.RoadProfile.BICYCLE else JunctionCompiler.RoadProfile.MOTORCYCLE
            val info = helper.getNextRouteDirectionInfo(NextDirectionInfo(), false)
            val direction = info?.directionInfo
            val index = direction?.let { selected -> route.immutableAllDirections.indexOfFirst { it === selected } } ?: -1
            val state = when {
                app.isApplicationInitializing -> State.UNAVAILABLE
                helper.isRouteBeingCalculated -> State.RECALCULATING
                helper.isRouteWasFinished -> State.ARRIVED
                helper.isPauseNavigation -> State.PAUSED
                !helper.isFollowingMode || !route.isCalculated -> State.IDLE
                helper.isDeviatedFromRoute -> State.OFF_ROUTE
                index < 0 || direction == null -> State.UNAVAILABLE
                else -> State.ACTIVE
            }
            cache.observe(route, index, state, roadProfile)
            if (state != State.ACTIVE || retryRoute !== route || retryProfile != roadProfile) {
                retryJunction = -1
                retryAfter = 0L
                retryRoute = null
                retryProfile = null
            }
            val fix = helper.lastFixedLocation
            val fixAge = if (fix == null) 60_000 else fixClock.age(fix.time, System.currentTimeMillis(), now)
            // Before entry, distance refers to the decision anchor. While inside
            // a native roundabout, it refers to the exit that OsmAnd selected.
            val target = direction?.let { JunctionProgress.targetIndex(route.currentRoute,
                it.routePointOffset, it.routeEndPointOffset, it.turnType.isRoundAbout,
                route.immutableAllLocations.size) } ?: -1
            val distance = if (target < 0) 0 else
                route.getDistanceToPoint(helper.lastProjection, target).coerceAtLeast(0)
            // false/toSpeak uses consecutive native directions. Never advance
            // from this queue; only the observation above chooses the current one.
            fun request(target: Int) = if (target != retryJunction || now >= retryAfter)
                cache.requestBuild(target) else null
            val ticket = request(index) ?: if (index + 1 < route.immutableAllDirections.size)
                request(index + 1) else null
            if (ticket != null) {
                try {
                    val points = route.immutableAllLocations
                    val directions = route.immutableAllDirections
                    val input = JunctionWindow.copy(points.size, directions.size, ticket.junction,
                        { position -> points[position].let {
                            val road = route.immutableAllSegments.getOrNull(position)?.`object`
                            JunctionGeometry.Geo(it.latitude, it.longitude, null,
                                JunctionLayers.level(road?.getValue("layer"), road?.getValue("bridge"), road?.getValue("tunnel")))
                        } },
                        { position -> directions[position].let { JunctionGeometry.Decision(it.routePointOffset,
                            it.turnType.toXmlString(), it.streetName, it.turnType.exitOut,
                            if (it.turnType.isRoundAbout) it.routeEndPointOffset else -1) } })
                    worker.execute {
                        var scene: JunctionGeometry.Scene? = null
                        try {
                            val maps = app.resourceManager.routingMapFiles.map { it.file }.distinct()
                            val context = JunctionRoadReader().read(maps, input.points[input.decisions[0].routeIndex-input.indexBase]) { closed || !cache.isCurrent(ticket) }
                            if (!closed && cache.isCurrent(ticket)) scene = JunctionCompiler().compile(input, 0, context, roadProfile)
                        } catch (error: Exception) {
                            LOG.error("Junction geometry unavailable", error)
                        }
                        val result = scene
                        main.post {
                            if (closed) return@post
                            // Re-observe route/lifecycle before publishing a completed
                            // worker result, even when no client polled meanwhile.
                            try { capture() } catch (error: Exception) {
                                cache.observe(null, -1, State.UNAVAILABLE)
                                LOG.error("Junction completion observation failed", error)
                            }
                            if (cache.complete(ticket, result) && result == null) {
                                retryJunction = ticket.junction
                                retryRoute = route
                                retryProfile = roadProfile
                                retryAfter = SystemClock.elapsedRealtime() + 5000
                            }
                        }
                    }
                } catch (error: Exception) {
                    cache.complete(ticket, null)
                    retryJunction = ticket.junction
                    retryRoute = route
                    retryProfile = roadProfile
                    retryAfter = now + 5000
                    LOG.error("Junction route input unavailable", error)
                }
            }
            // The watch applies at most one second of progress age, once. Never
            // estimate from a speed that belongs to a different projection.
            val speed = if (fix == null) 0 else JunctionFixClock.matchedSpeedDmps(
                fix.time, helper.lastProjection?.time ?: 0L, fix.hasSpeed(), fix.speed)
            cache.snapshot(distance, fixAge, fixAge, speed).apply {
                if (state == State.ACTIVE) put("remainingTimeSeconds", helper.leftTime.coerceIn(0, 1_000_000))
            }
        }
        // Serialization is deliberately outside the routing lock.
        return Bundle().apply {
            putInt("version", 1)
            putString("sceneJson", gson.toJson(scene))
            putLong("capturedElapsedMs", capturedAt)
            putInt("exportAgeMs", 0)
        }
    }

    companion object { private val LOG = PlatformUtil.getLog(JunctionSnapshotProvider::class.java) }
}
