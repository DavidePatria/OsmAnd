package net.osmand.plus.plugins.meteomont

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.vividsolutions.jts.geom.Coordinate
import com.vividsolutions.jts.geom.Envelope
import com.vividsolutions.jts.geom.Geometry
import com.vividsolutions.jts.geom.GeometryFactory
import com.vividsolutions.jts.geom.LinearRing
import com.vividsolutions.jts.geom.Polygon
import com.vividsolutions.jts.io.WKTReader
import net.osmand.PlatformUtil
import net.osmand.core.jni.PointI
import net.osmand.util.MapUtils
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.Executors

/** One Meteomont mountain group: source geometry plus its current forecast record. */
internal class MeteomontGroup(
    val id: String,
    val name: String,
    val geometry: Geometry,
    val forecast: JSONObject,
    /** Raw source `codiceSettore` (e.g. "06"); the bulletin endpoint takes this exact padded sector identity. */
    val sectorCode: String,
    /** Raw source `codiceSottoSett` (e.g. "1"); the bulletin endpoint takes this exact subsector identity. */
    val subSectorCode: String,
    /** Raw source `externalLink`, blank unless the area is flagged external and carries a link. */
    val externalLink: String,
) {
    /** Validated ISO source date from `dataRif`; null when absent, JSON null or unparseable. */
    val referenceDate: LocalDate? = runCatching { LocalDate.parse(forecast.optString("dataRif").take(10)) }.getOrNull()
    val reference: String = referenceDate?.toString() ?: "—"
    /** True when a forecast record was joined; false for areas the source does not forecast here. */
    val hasForecast: Boolean = forecast.length() > 0
    val polygons: List<Polygon> = (0 until geometry.numGeometries).map { geometry.getGeometryN(it) as Polygon }
    val holes: Int = polygons.sumOf { it.numInteriorRing }
    val bounds: Envelope = geometry.envelopeInternal
    val polygonBounds: List<Envelope> = polygons.map { it.envelopeInternal }
    /**
     * Distinct raw source danger-band codes in source order (primary `colorePericolo1`, then
     * secondary `colorePericolo2`). Codes are kept verbatim — the "00" sentinel is preserved and
     * no meaning is inferred. Empty when the group has no forecast record or no band codes.
     */
    val dangerCodes: List<String> = sequenceOf(forecast.optString("colorePericolo1"), forecast.optString("colorePericolo2"))
        .filter { it.isNotBlank() && it != "null" }
        .distinct()
        .toList()

    private val ringAreas by lazy {
        polygons.map { polygon ->
            geometry.factory.createPolygon(polygon.exteriorRing as LinearRing, null) to
                (0 until polygon.numInteriorRing).map {
                    geometry.factory.createPolygon(polygon.getInteriorRingN(it) as LinearRing, null)
                }
        }
    }
    val rings31: List<List<List<PointI>>> by lazy {
        polygons.map { polygon ->
            (listOf(polygon.exteriorRing) + (0 until polygon.numInteriorRing).map { polygon.getInteriorRingN(it) }).map { ring ->
                ring.coordinates.map { PointI(MapUtils.get31TileNumberX(it.x), MapUtils.get31TileNumberY(it.y)) }
            }
        }
    }
    val interior: Coordinate by lazy { geometry.interiorPoint.coordinate }
    val holeProbe: Coordinate? by lazy {
        polygons.flatMap { polygon ->
            (0 until polygon.numInteriorRing).map { geometry.factory.createPolygon(polygon.getInteriorRingN(it) as LinearRing, null) }
        }.sortedByDescending { it.area }.map { it.interiorPoint.coordinate }
            .firstOrNull { !contains(it.x, it.y) }
    }

    fun contains(longitude: Double, latitude: Double): Boolean {
        if (!bounds.contains(longitude, latitude)) return false
        val point = geometry.factory.createPoint(Coordinate(longitude, latitude))
        return ringAreas.any { (shell, holes) -> shell.covers(point) && holes.none { it.contains(point) } }
    }

    fun value(key: String): String = forecast.optString(key).takeIf { it.isNotBlank() && it != "null" } ?: "—"
}

/** Fetches the live area + forecast feeds and joins them; result cached in memory. */
internal object MeteomontData {
    private const val AREAS_URL = "https://servizimeteomont.csifa.carabinieri.it/api/meteomontweb/sottosettorisito"
    private const val FORECAST_URL =
        "https://servizimeteomont.csifa.carabinieri.it/api/meteomontweb/previsioni/getprevisionivalangheCL/data?data="
    private val LOG = PlatformUtil.getLog(MeteomontData::class.java)

    @Volatile private var cached: List<MeteomontGroup>? = null

    /** Cache-only lookup: the in-memory groups, or null when nothing was loaded in this process. Never fetches, never blocks. */
    fun cachedGroups(): List<MeteomontGroup>? = cached

    fun load(force: Boolean): List<MeteomontGroup> {
        val current = cached
        if (current != null && !force) return current
        synchronized(this) {
            val again = cached
            if (again != null && !force) return again
            val fetched = fetch()
            cached = fetched
            return fetched
        }
    }

    private fun fetch(): List<MeteomontGroup> {
        val date = LocalDate.now(ZoneOffset.UTC).toString()
        val areas = JSONArray(get(AREAS_URL))
        val records = JSONObject(get(FORECAST_URL + date + "T00:00:00"))
            .optJSONObject("giorno0")?.optJSONArray("previsioneValanga") ?: JSONArray()
        val byId = HashMap<String, JSONObject>()
        for (i in 0 until records.length()) {
            val record = records.getJSONObject(i)
            byId[key(record.optString("codSett"), record.optString("codSottoSett"))] = record
        }
        val reader = WKTReader(GeometryFactory())
        val groups = ArrayList<MeteomontGroup>(areas.length())
        for (i in 0 until areas.length()) {
            val area = areas.getJSONObject(i)
            val shape = area.optString("shape")
            if (shape.isBlank()) continue
            val id = key(area.optString("codiceSettore"), area.optString("codiceSottoSett"))
            // Android optString() yields the literal "null" for a JSON null value.
            val externalLink = if (area.optBoolean("isExternal") && !area.isNull("externalLink")) {
                area.optString("externalLink")
            } else {
                ""
            }
            groups.add(MeteomontGroup(id, area.optString("descrizione"), reader.read(shape), byId[id] ?: JSONObject(),
                area.optString("codiceSettore"), area.optString("codiceSottoSett"), externalLink))
        }
        LOG.info("Meteomont: ${groups.size} groups, forecast $date")
        return groups
    }

    private fun key(sector: String, sub: String) =
        "${sector.trimStart('0').ifBlank { "0" }}:${sub.trimStart('0').ifBlank { "0" }}"

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 60000
        try {
            if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

/** Loads source pictograms from the bundled assets, else from the Meteomont icon endpoint. */
internal object MeteomontIcons {
    private const val BASE = "https://servizimeteomont.csifa.carabinieri.it/Img/Icone/All/"
    private val cache = HashMap<String, Bitmap>()
    private val worker = Executors.newSingleThreadExecutor()

    fun load(context: Context, name: String, onLoaded: (Bitmap?) -> Unit) {
        if (!name.matches(Regex("[A-Za-z0-9_.-]+"))) { onLoaded(null); return }
        synchronized(cache) { cache[name] }?.let { onLoaded(it); return }
        worker.execute {
            val bitmap = runCatching {
                runCatching { context.assets.open("meteomont-icons/$name").use { BitmapFactory.decodeStream(it) } }
                    .getOrNull()
                    ?: (URL(BASE + name).openConnection() as HttpURLConnection).let { connection ->
                        connection.connectTimeout = 15000
                        connection.readTimeout = 30000
                        try { connection.inputStream.use { BitmapFactory.decodeStream(it) } } finally { connection.disconnect() }
                    }
            }.getOrNull()
            synchronized(cache) { if (bitmap != null) cache[name] = bitmap }
            onLoaded(bitmap)
        }
    }
}

/** Loads the bundled danger-scale and avalanche-problem pictograms (assets only, never the network). */
internal object MeteomontLegendIcons {
    private val cache = HashMap<String, Bitmap>()
    private val worker = Executors.newSingleThreadExecutor()

    fun load(context: Context, name: String, onLoaded: (Bitmap?) -> Unit) {
        synchronized(cache) { cache[name] }?.let { onLoaded(it); return }
        worker.execute {
            val bitmap = runCatching { read(context, name) }.getOrNull()
            synchronized(cache) { if (bitmap != null) cache[name] = bitmap }
            onLoaded(bitmap)
        }
    }

    // The source artwork is up to 816 px wide but is drawn ~64 dp; downsample to keep memory small.
    private fun read(context: Context, name: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open("meteomont-legend/$name").use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 200) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.assets.open("meteomont-legend/$name").use { BitmapFactory.decodeStream(it, null, options) }
    }
}
