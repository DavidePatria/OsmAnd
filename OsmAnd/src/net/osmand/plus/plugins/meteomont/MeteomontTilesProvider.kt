package net.osmand.plus.plugins.meteomont

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.LruCache
import androidx.core.graphics.ColorUtils
import net.osmand.core.jni.AlphaChannelPresence
import net.osmand.core.jni.IMapTiledDataProvider
import net.osmand.core.jni.MapStubStyle
import net.osmand.core.jni.SWIGTYPE_p_QByteArray
import net.osmand.core.jni.SwigUtilities
import net.osmand.core.jni.ZoomLevel
import net.osmand.core.jni.interface_ImageMapLayerProvider
import net.osmand.data.RotatedTileBox
import net.osmand.plus.OsmandApplication
import net.osmand.plus.utils.AndroidUtils
import net.osmand.plus.utils.NativeUtilities
import net.osmand.util.MapUtils

/** One paint decision per group from the verbatim source band codes. */
internal class GroupStyle(val fill: Int, val outline: Int, val rank: Int)

/** The Meteomont fill/outline policy, shared by the tile provider and the debug layer. */
internal object MeteomontStyle {
    // Colours verified in the official site JS (createPattern): 01 #00ac00, 02 #f8f400, 03 #f18100,
    // 04 #fe0000, 05 #000000, 00 #aaaaaa, drawn at globalAlpha 0.5 (fill alpha 0x80 below).
    private val DANGER_COLORS = mapOf(
        "01" to 0xFF00AC00.toInt(), "02" to 0xFFF8F400.toInt(), "03" to 0xFFF18100.toInt(),
        "04" to 0xFFFE0000.toInt(), "05" to 0xFF000000.toInt(),
    )
    private val ZERO_COLOR = 0xFFAAAAAA.toInt()
    // Deliberately darker than the source 00 "no snow" grey so a no-forecast area is not mistaken for it.
    private val NO_DATA_COLOR = 0xFF5A5A5A.toInt()
    private const val FILL_ALPHA = 0x80

    /** Ascending highest valid danger code; absent/00/unknown-only paint first (bottom), higher danger on top. */
    fun paintOrder(groups: List<MeteomontGroup>): List<MeteomontGroup> =
        groups.sortedBy { style(it).rank }

    private fun dangerColor(code: String): Int = DANGER_COLORS[code.padStart(2, '0')] ?: ZERO_COLOR

    /**
     * A group without a forecast record is hollow (transparent fill, #777777 outline); a record
     * present without any usable code is the source 00 grey; a 00/unknown band mixed with valid
     * levels stays visible in the outline. Fill = highest valid code, outline = next band code.
     */
    fun style(group: MeteomontGroup): GroupStyle {
        // No forecast record (external provider or off-season): the site still shades these areas,
        // so paint a neutral grey distinctly darker than the 00 "no snow" grey.
        if (!group.hasForecast) return GroupStyle(ColorUtils.setAlphaComponent(NO_DATA_COLOR, FILL_ALPHA), NO_DATA_COLOR, 0)
        val valid = group.dangerCodes.filter { (it.toIntOrNull() ?: 0) in 1..5 }.sortedByDescending { it.toInt() }
        val fill = if (valid.isEmpty()) ZERO_COLOR else dangerColor(valid.first())
        val outline = when {
            valid.size > 1 -> dangerColor(valid[1])
            valid.isNotEmpty() && valid.size < group.dangerCodes.size -> ZERO_COLOR
            else -> fill
        }
        return GroupStyle(ColorUtils.setAlphaComponent(fill, FILL_ALPHA), outline, valid.firstOrNull()?.toInt() ?: 0)
    }
}

/**
 * Renders the Meteomont areas as native map tiles (the Weather-layer mechanism) so they move
 * with the map. [setGroups] swaps the snapshot and invalidates every cached tile; rendering runs
 * on the renderer's tile threads, so all state is lock-guarded.
 */
internal class MeteomontTilesProvider(private val app: OsmandApplication) : interface_ImageMapLayerProvider() {

    private val lock = Any()
    private var groups: List<MeteomontGroup> = emptyList()
    private var currentGeneration = 0
    private val tileCache = LruCache<String, ByteArray>(MAX_CACHED_TILES)

    fun setGroups(newGroups: List<MeteomontGroup>) {
        synchronized(lock) { groups = newGroups }
        invalidate()
    }

    /** Drops every cached tile and invalidates in-flight renders started under an older generation. */
    fun invalidate() {
        synchronized(lock) {
            currentGeneration++
            tileCache.evictAll()
        }
    }

    val generation: Int get() = synchronized(lock) { currentGeneration }

    fun hasGroups(): Boolean = synchronized(lock) { groups.isNotEmpty() }

    /**
     * Debug-probe only (NOT in the draw loop): rasterises the drawn overlay into a 1x1 bitmap the
     * same way the old PrototypeLayer projected path did, and returns the sampled ARGB. May be slow.
     */
    fun samplePixel(tileBox: RotatedTileBox, x: Int, y: Int): Int {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.translate(-x.toFloat(), -y.toFloat())
        val renderer = app.osmandMap?.mapView?.mapRenderer
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
        val snapshot = synchronized(lock) { groups }
        for (group in MeteomontStyle.paintOrder(snapshot)) {
            val style = MeteomontStyle.style(group)
            fill.color = style.fill
            stroke.color = style.outline
            for (rings in group.rings31) {
                val ringPaths = rings.map { ring ->
                    Path().apply {
                        ring.forEachIndexed { index, point ->
                            val pixel = NativeUtilities.getPixelFrom31(renderer, tileBox, point)
                            if (index == 0) moveTo(pixel.x, pixel.y) else lineTo(pixel.x, pixel.y)
                        }
                        close()
                    }
                }
                val path = componentPath(ringPaths)
                canvas.drawPath(path, fill)
                canvas.drawPath(path, stroke)
            }
        }
        val pixel = bitmap.getPixel(0, 0)
        bitmap.recycle()
        return pixel
    }

    override fun getDesiredStubsStyle(): MapStubStyle = MapStubStyle.Unspecified

    override fun getMinZoom(): ZoomLevel = ZoomLevel.swigToEnum(MIN_ZOOM)

    override fun getMaxZoom(): ZoomLevel = ZoomLevel.swigToEnum(MAX_ZOOM)

    override fun getMinVisibleZoom(): ZoomLevel = getMinZoom()

    override fun getMaxVisibleZoom(): ZoomLevel = getMaxZoom()

    override fun supportsNaturalObtainData(): Boolean = true

    override fun supportsObtainImage(): Boolean = false

    override fun supportsNaturalObtainDataAsync(): Boolean = true

    override fun getTileSize(): Long = TILE.toLong()

    override fun getTileDensityFactor(): Float = 1.0f

    override fun getAlphaChannelPresence(): AlphaChannelPresence = AlphaChannelPresence.Present

    /** Called off the UI thread by the renderer: renders one 256x256 tile from the locked snapshot. */
    override fun obtainImageData(request: IMapTiledDataProvider.Request, byteArray: SWIGTYPE_p_QByteArray): Long {
        request.getQueryController()?.let { if (it.isAborted()) return 0 }
        val zoom = request.getZoom().swigValue()
        val tileX = request.getTileId().getX()
        val tileY = request.getTileId().getY()
        val key = "$zoom/$tileX/$tileY"
        val entryGeneration = synchronized(lock) {
            tileCache.get(key)?.let { cached ->
                SwigUtilities.appendToQByteArray(byteArray, cached)
                return (TILE.toLong() shl 32) or TILE.toLong()
            }
            currentGeneration
        }
        val span = 1L shl 31
        val tileSpan = span shr zoom
        val x31Left = tileX.toLong() * tileSpan
        val y31Top = tileY.toLong() * tileSpan
        val minLon = MapUtils.get31LongitudeX(x31Left.toInt())
        val maxLon = MapUtils.get31LongitudeX((x31Left + tileSpan).toInt())
        val maxLat = MapUtils.get31LatitudeY(y31Top.toInt())
        val minLat = MapUtils.get31LatitudeY((y31Top + tileSpan).toInt())
        val scale = TILE.toDouble() / tileSpan
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
        val bitmap = Bitmap.createBitmap(TILE, TILE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        var drew = false
        val snapshot = synchronized(lock) { groups }
        for (group in MeteomontStyle.paintOrder(snapshot)) {
            val bounds = group.bounds
            if (bounds.minX > maxLon || bounds.maxX < minLon || bounds.minY > maxLat || bounds.maxY < minLat) continue
            val style = MeteomontStyle.style(group)
            fill.color = style.fill
            stroke.color = style.outline
            for (rings in group.rings31) {
                val ringPaths = rings.map { ring ->
                    Path().apply {
                        ring.forEachIndexed { index, point ->
                            val px = ((point.x.toLong() - x31Left) * scale).toFloat()
                            val py = ((point.y.toLong() - y31Top) * scale).toFloat()
                            if (index == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                }
                val path = componentPath(ringPaths)
                canvas.drawPath(path, fill)
                canvas.drawPath(path, stroke)
                drew = true
            }
        }
        if (!drew) {
            // No group in this tile: no image at all, to save memory.
            bitmap.recycle()
            return 0
        }
        val bytes = AndroidUtils.getByteArrayFromBitmap(bitmap)
        bitmap.recycle()
        synchronized(lock) {
            // A setGroups()/invalidate() during the render supersedes this result: never serve it.
            if (currentGeneration != entryGeneration) return 0
            tileCache.put(key, bytes)
            SwigUtilities.appendToQByteArray(byteArray, bytes)
        }
        return (TILE.toLong() shl 32) or TILE.toLong()
    }

    companion object {
        private const val TILE = 256
        private const val MIN_ZOOM = 3
        private const val MAX_ZOOM = 20
        private const val MAX_CACHED_TILES = 64
    }
}