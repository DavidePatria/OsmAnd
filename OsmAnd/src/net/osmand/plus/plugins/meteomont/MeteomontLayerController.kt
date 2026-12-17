package net.osmand.plus.plugins.meteomont

import android.content.Context
import android.graphics.Canvas
import android.graphics.PointF
import android.os.Looper
import net.osmand.PlatformUtil
import net.osmand.core.jni.MapLayerConfiguration
import net.osmand.core.jni.PointI
import net.osmand.data.RotatedTileBox
import net.osmand.plus.OsmandApplication
import net.osmand.plus.utils.NativeUtilities
import net.osmand.plus.views.OsmandMapTileView
import net.osmand.plus.views.layers.base.BaseMapLayer
import net.osmand.util.MapUtils
import org.json.JSONObject
import java.util.concurrent.Executors
import kotlin.math.ln

/** Owns the Meteomont overlay layer shared by the plugin. */
internal class MeteomontLayerController private constructor() {
    companion object {
        private val LOG = PlatformUtil.getLog(MeteomontLayerController::class.java)
        private val worker = Executors.newSingleThreadExecutor()

        @Volatile private var layer: PrototypeLayer? = null
        private var layerOwner: String? = null
        private var savedCamera: RotatedTileBox? = null
        private var savedElevation: Float? = null
        // Request bookkeeping. All mutations are UI-confined (entry points marshal through
        // runInUIThread; onReceive and the worker completions run on the main thread), so no locks
        // and show/hide ordering is main-thread queue order. Every show/refresh and every hide bumps
        // `generation`, invalidating pending attachments; `pending` drives isLoading(). `layerOwner`
        // is diagnostic only — an explicit hideFromPlugin removes the overlay whichever owner
        // attached it; passive plugin updateLayers must return instead of calling hide.
        private const val OWNER_DEBUG = "debug"
        private const val OWNER_PLUGIN = "plugin"
        private var generation = 0
        @Volatile private var pending = 0

        /**
         * Plugin entry point: attaches the layer without moving the camera. No-op (callback with
         * null) while loading or already visible unless [force] replaces it. [onFinished] runs on
         * the UI thread exactly once on every path (success, failure, no-op, cancellation), so a
         * plugin waiting flag can never get stuck. Callable from any thread.
         */
        fun showFromPlugin(app: OsmandApplication, force: Boolean = false, onFinished: (Throwable?) -> Unit) {
            // Registration on the UI thread keeps the generation bump ordered with queued hides.
            app.runInUIThread {
                if (!force && (layer != null || isLoading())) {
                    onFinished(null)
                    return@runInUIThread
                }
                requestShow(app, force, owner = OWNER_PLUGIN, fitCamera = false, saveCamera = false,
                    onFinished = onFinished)
            }
        }

        /**
         * Plugin entry point for an EXPLICIT user Off/disable: removes the current overlay whichever
         * owner attached it and cancels all pending requests; keeps the camera. The passive
         * updateLayers path must return without hiding. Marshalled to the UI thread.
         */
        fun hideFromPlugin(app: OsmandApplication) {
            app.runInUIThread { hide(app, restoreCamera = false) }
        }

        fun hasLayer(): Boolean = layer != null

        fun isLoading(): Boolean = pending > 0

        /** Explicit camera move fitting all groups; requires an attached layer, no-op otherwise. */
        fun focusAllFromPlugin(app: OsmandApplication) {
            app.runInUIThread { focusAll(app) }
        }

        /**
         * Shared show/refresh pipeline, UI thread only (both entry points guarantee it): fetch on the worker,
         * then the UI completion checks the generation token BEFORE any
         * map/camera/layer mutation and calls [onFinished] exactly once, outside the attach
         * try/catch. [saveCamera]/[fitCamera] stay false for the plugin path. The map activity is
         * resolved at completion, never retained across the fetch.
         */
        private fun requestShow(app: OsmandApplication, force: Boolean, owner: String,
                                fitCamera: Boolean, saveCamera: Boolean, onFinished: (Throwable?) -> Unit) {
            check(Looper.myLooper() == Looper.getMainLooper()) { "requestShow must run on the UI thread" }
            pending++
            generation++
            val token = generation
            worker.execute {
                var error: Throwable? = null
                var groups: List<MeteomontGroup>? = null
                try {
                    groups = MeteomontData.load(force = force)
                } catch (thrown: Exception) {
                    LOG.error("Meteomont prototype load failed", thrown)
                    error = thrown
                }
                app.runInUIThread {
                    pending--
                    // Superseded test FIRST, before any map/camera/layer mutation: a hide or a newer
                    // request dropped this one, and the overlay must stay dropped.
                    if (generation != token) {
                        onFinished(null)
                        return@runInUIThread
                    }
                    // The callback stays OUTSIDE the attach try/catch (a throwing callback must not
                    // invoke onFinished twice); attach failures are collected and reported once.
                    var attachError: Throwable? = error
                    if (attachError == null) {
                        try {
                            check(!app.isApplicationInitializing) { "App is initializing" }
                            val map = checkNotNull(app.osmandMap?.mapView) { "Map view unavailable" }
                            // Resolve the map activity now; never retain one across the async fetch.
                            check(map.mapActivity != null) { "Open the map activity first" }
                            val created = PrototypeLayer(app, groups!!)
                            created.setMapActivity(map.mapActivity)
                            // Replace only once the new layer is fully initialized: a failure keeps the current layer.
                            layer?.let { map.removeLayer(it) }
                            if (saveCamera && savedCamera == null) {
                                // Capture the pre-overlay camera only once, so repeated show/refresh cannot
                                // overwrite the baseline that hide restores.
                                savedCamera = map.rotatedTileBox.copy()
                                savedElevation = map.elevationAngle
                            }
                            layer = created
                            layerOwner = owner
                            map.addLayer(created, 200f)
                            if (fitCamera) fitAll(map, created.orderedGroups)
                            map.refreshMap()
                        } catch (thrown: Exception) {
                            LOG.error("Meteomont prototype attach failed", thrown)
                            attachError = thrown
                        }
                    }
                    onFinished(attachError)
                }
            }
        }

        /**
         * Shared hide, UI thread only: bumps the generation first so pending attachments are dropped
         * at their completion check, then removes whatever layer is attached (any owner) and clears
         * the debug camera baseline. Only the explicit debug hide restores the camera.
         */
        private fun hide(app: OsmandApplication, restoreCamera: Boolean) {
            generation++
            val map = app.osmandMap?.mapView
            if (map != null) {
                layer?.let { map.removeLayer(it) }
                if (restoreCamera) {
                    savedCamera?.let { saved ->
                        map.setLatLon(saved.latitude, saved.longitude)
                        map.setZoomWithFloatPart(saved.zoom, saved.zoomFloatPart.toFloat())
                        map.setRotate(saved.rotate, true)
                        map.setElevationAngle(savedElevation ?: 90f)
                    }
                }
            }
            layer = null
            layerOwner = null
            savedCamera = null
            savedElevation = null
        }

        /** Renderer-aware fit to all groups of the attached layer; no-op when nothing is attached. */
        private fun focusAll(app: OsmandApplication) {
            val current = layer ?: return
            val map = app.osmandMap?.mapView ?: return
            fitAll(map, current.orderedGroups)
        }

        /** Renderer-aware fit: measure the real projected extent of the whole dataset and solve zoom in one step. */
        private fun fitAll(map: OsmandMapTileView, groups: List<MeteomontGroup>) {
            val minLon = groups.minOf { it.bounds.minX }; val maxLon = groups.maxOf { it.bounds.maxX }
            val minLat = groups.minOf { it.bounds.minY }; val maxLat = groups.maxOf { it.bounds.maxY }
            map.setElevationAngle(90f)
            map.setRotate(0f, true)
            val centerLat = (minLat + maxLat) / 2; val centerLon = (minLon + maxLon) / 2
            map.setLatLon(centerLat, centerLon)
            // An upright top-down projection scales all screen distances uniformly with 2^zoom, so measuring the
            // actual projected spans at the current zoom and correcting by log2 makes this exact for any renderer,
            // density, magnifier and shifted center. tileBox math is the built-in fallback when no renderer exists.
            val box = map.rotatedTileBox
            val renderer = map.mapRenderer
            fun px(lat: Double, lon: Double) = NativeUtilities.getPixelFromLatLon(renderer, box, lat, lon)
            val widthPx = maxOf(px(centerLat, maxLon).x - px(centerLat, minLon).x, 0.5f)
            val heightPx = maxOf(px(minLat, centerLon).y - px(maxLat, centerLon).y, 0.5f)
            val zx = ln(box.pixWidth * 0.92 / widthPx) / ln(2.0)
            val zy = ln(box.pixHeight * 0.82 / heightPx) / ln(2.0)
            val target = Math.floor(box.fullZoom + minOf(zx, zy)).toInt().coerceIn(3, 17)
            map.setIntZoom(target)
        }
    }
}

/**
 * Selection/reporting layer: the filled areas are drawn by the OpenGL core through the native
 * image-layer provider (MeteomontTilesProvider), exactly like the Weather raster layer, so the
 * overlay moves with the map without any Android Canvas drawing over the GL surface.
 */
private class PrototypeLayer(
    context: Context,
    private val groups: List<MeteomontGroup>,
) : BaseMapLayer(context) {
    // Paint order: ascending highest danger code, so higher-danger groups paint on top and selection
    // (last match) agrees with what is visually on top. Ties keep source order.
    val orderedGroups: List<MeteomontGroup> = MeteomontStyle.paintOrder(groups)
    var lastDispatchedTapAccepted: Boolean? = null
    private var provider: MeteomontTilesProvider? = null

    override fun drawInScreenPixels() = false

    override fun onDraw(canvas: Canvas, tileBox: RotatedTileBox, settings: DrawSettings) {
    }

    /** Registers the native image-layer provider with the GL core (Weather pattern); data is fixed per layer. */
    override fun onPrepareBufferImage(canvas: Canvas, tileBox: RotatedTileBox, settings: DrawSettings) {
        super.onPrepareBufferImage(canvas, tileBox, settings)
        val mapRenderer = getMapRenderer() ?: return
        if (provider == null || mapRendererChanged || mapActivityInvalidated) {
            val current = provider ?: MeteomontTilesProvider(getApplication()).also { provider = it }
            current.setGroups(orderedGroups)
            val layerIndex = view.getLayerIndex(this)
            // An interface_*LayerProvider is a proxy base; the renderer needs the instantiated proxy.
            mapRenderer.setMapLayerProvider(layerIndex, current.instantiateProxy(true))
            current.swigReleaseOwnership()
            val configuration = MapLayerConfiguration()
            configuration.setOpacityFactor(1.0f)
            mapRenderer.setMapLayerConfiguration(layerIndex, configuration)
        }
        mapRendererChanged = false
        mapActivityInvalidated = false
    }

    override fun cleanupResources() {
        super.cleanupResources()
        getMapRenderer()?.resetMapLayerProvider(view.getLayerIndex(this))
        provider = null
    }

    override fun onSingleTap(point: PointF, tileBox: RotatedTileBox): Boolean {
        val location = NativeUtilities.getLatLonFromPixel(mapRenderer, tileBox, point.x, point.y) ?: return false
        // Same rule as paint order: the topmost (last painted) group containing the point wins.
        val group = orderedGroups.lastOrNull { it.contains(location.longitude, location.latitude) } ?: return false
        MeteomontBottomSheet.show(mapActivity ?: return false, group.id)
        return true
    }

    /** The pixel the GL core really draws at (x, y), sampled through the native provider. */
    fun sampleOverlayPixel(tileBox: RotatedTileBox, x: Int, y: Int): Int =
        provider?.samplePixel(tileBox, x, y) ?: 0

    fun report(map: OsmandMapTileView): JSONObject {
        val result = JSONObject()
            .put("groups", groups.size)
            .put("components", groups.sumOf { it.polygons.size }).put("holes", groups.sumOf { it.holes })
            .put("coordinates", groups.sumOf { it.geometry.numPoints })
            .put("source", "live Meteomont feeds")
            .put("coverageRule", "component shell minus all its holes via componentPath; raw source retained; no hole pre-filtering")
            .put("transform", "native-raster")
            .put("openGlBasemap", map.mapRenderer != null)
            .put("lastDispatchedTapAccepted", lastDispatchedTapAccepted ?: JSONObject.NULL)
            .put("dangerPolicy", DANGER_POLICY)
            .put("dangerCounts", dangerCounts())
        val box = map.rotatedTileBox
        // Scale diagnostics for magnifier regression checks (magnifier moves mapDensity, not fullZoom).
        result.put("fullZoom", box.fullZoom).put("mapDensity", box.mapDensity)
        val center = box.centerLatLon
        orderedGroups.lastOrNull { it.contains(center.longitude, center.latitude) }?.let { group ->
            val pixel = NativeUtilities.getPixelFromLatLon(map.mapRenderer, box, group.interior.y, group.interior.x)
            result.put("centerGroup", group.id).put("centerGroupName", group.name)
                .put("insideScreen", JSONObject().put("x", pixel.x).put("y", pixel.y))
        }
        return result
    }

    /** Raw per-group band lists, verbatim: no parsing, no max, no silent 00 folding. */
    private fun dangerCounts(): JSONObject {
        val counts = JSONObject()
        for (group in orderedGroups) {
            val label = when {
                !group.hasForecast -> "missing"
                group.dangerCodes.isEmpty() -> "no-code"
                else -> group.dangerCodes.joinToString("|")
            }
            counts.put(label, counts.optInt(label) + 1)
        }
        return counts
    }

    companion object {
        const val DANGER_POLICY = "site colours 01=#00ac00 02=#f8f400 03=#f18100 04=#fe0000 05=#000000 at 50% alpha; " +
            "00/unknown band=#aaaaaa; absent forecast record=hollow with #777777 outline; " +
            "fill=highest valid code; outline=next band code, or #aaaaaa when mixed with a 00/unknown band"
    }
}
