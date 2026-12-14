package hu.giraffe.fuel.domain

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import org.json.JSONArray
import org.json.JSONObject

/** Egy GPS alapján talált benzinkút-jelölt. */
data class StationCandidate(
    val name: String,
    val address: String,
    val distanceM: Int,
    val latitude: Double,
    val longitude: Double
) {
    /** A tankoláshoz mentendő név, pl. „OMV – Veszprém, Budapest út 12". */
    val displayName: String
        get() = if (address.isBlank()) name else "$name – $address"
}

/**
 * Benzinkút azonosítása GPS-koordináták alapján, internetről.
 *
 * Elsődleges forrás az OpenStreetMap Nominatim keresője (környező
 * benzinkutak), tartalék az Overpass API. Kulcs nem kell, fizetős szolgáltatás
 * nincs. A koordináták csak a felhasználó által indított azonosításkor
 * kerülnek elküldésre, folyamatos helykövetés nincs.
 */
object StationFinder {

    private const val USER_AGENT = "GIRAFFE-Fuel/1.0.1 (Android tankolasnaplo)"
    private const val MAX_DISTANCE_M = 1000

    sealed class Result {
        data class Found(val candidates: List<StationCandidate>) : Result()
        object NoneNearby : Result()
        data class Failed(val reason: String) : Result()
    }

    /** Blokkoló hívás – IO dispatcher-en futtatandó. */
    fun findNearby(latitude: Double, longitude: Double): Result {
        var lastError: String? = null
        try {
            val found = searchNominatim(latitude, longitude)
            if (found.isNotEmpty()) return Result.Found(found)
        } catch (e: Exception) {
            lastError = e.message
        }
        try {
            val found = searchOverpass(latitude, longitude)
            if (found.isNotEmpty()) return Result.Found(found)
            return if (lastError == null) Result.NoneNearby
            else Result.Failed("A benzinkút-kereső szolgáltatás nem érhető el. Ellenőrizd az internetkapcsolatot, vagy írd be kézzel a kút nevét.")
        } catch (e: Exception) {
            return Result.Failed("A benzinkút-kereső szolgáltatás nem érhető el. Ellenőrizd az internetkapcsolatot, vagy írd be kézzel a kút nevét.")
        }
    }

    private fun searchNominatim(lat: Double, lon: Double): List<StationCandidate> {
        // ~1 km-es keresődoboz a koordináták körül
        val dLat = 0.009
        val dLon = 0.013
        val viewbox = "${lon - dLon},${lat + dLat},${lon + dLon},${lat - dLat}"
        val q = URLEncoder.encode("benzinkút", "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$q" +
            "&viewbox=$viewbox&bounded=1&limit=10&addressdetails=1&extratags=1"
        val body = httpGet(url)
        return parseNominatim(body, lat, lon)
    }

    private fun searchOverpass(lat: Double, lon: Double): List<StationCandidate> {
        val query = "[out:json][timeout:15];" +
            "nwr[\"amenity\"=\"fuel\"](around:$MAX_DISTANCE_M,$lat,$lon);out center tags;"
        val body = httpPost(
            "https://overpass-api.de/api/interpreter",
            "data=" + URLEncoder.encode(query, "UTF-8")
        )
        return parseOverpass(body, lat, lon)
    }

    internal fun parseNominatim(body: String, lat: Double, lon: Double): List<StationCandidate> {
        val arr = JSONArray(body)
        val out = mutableListOf<StationCandidate>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (item.optString("type") != "fuel") continue
            val itemLat = item.optString("lat").toDoubleOrNull() ?: continue
            val itemLon = item.optString("lon").toDoubleOrNull() ?: continue
            val extra = item.optJSONObject("extratags")
            val address = item.optJSONObject("address")
            val name = firstNonBlank(
                item.optString("name"),
                extra?.optString("brand").orEmpty(),
                extra?.optString("operator").orEmpty(),
                address?.optString("amenity").orEmpty()
            ) ?: "Benzinkút"
            val addr = buildAddress(
                city = address?.optString("city").orEmpty()
                    .ifBlank { address?.optString("town").orEmpty() }
                    .ifBlank { address?.optString("village").orEmpty() },
                street = address?.optString("road").orEmpty(),
                houseNumber = address?.optString("house_number").orEmpty()
            )
            out += StationCandidate(name, addr, distanceM(lat, lon, itemLat, itemLon), itemLat, itemLon)
        }
        return out.filter { it.distanceM <= MAX_DISTANCE_M }
            .sortedBy { it.distanceM }
            .distinctBy { it.displayName }
    }

    internal fun parseOverpass(body: String, lat: Double, lon: Double): List<StationCandidate> {
        val elements = JSONObject(body).optJSONArray("elements") ?: return emptyList()
        val out = mutableListOf<StationCandidate>()
        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val center = el.optJSONObject("center")
            val itemLat = if (el.has("lat")) el.optDouble("lat") else center?.optDouble("lat")
            val itemLon = if (el.has("lon")) el.optDouble("lon") else center?.optDouble("lon")
            if (itemLat == null || itemLon == null || itemLat.isNaN() || itemLon.isNaN()) continue
            val tags = el.optJSONObject("tags") ?: continue
            val name = firstNonBlank(
                tags.optString("name"),
                tags.optString("brand"),
                tags.optString("operator")
            ) ?: "Benzinkút"
            val addr = buildAddress(
                city = tags.optString("addr:city"),
                street = tags.optString("addr:street"),
                houseNumber = tags.optString("addr:housenumber")
            )
            out += StationCandidate(name, addr, distanceM(lat, lon, itemLat, itemLon), itemLat, itemLon)
        }
        return out.filter { it.distanceM <= MAX_DISTANCE_M }
            .sortedBy { it.distanceM }
            .distinctBy { it.displayName }
    }

    internal fun buildAddress(city: String, street: String, houseNumber: String): String {
        val streetPart = listOf(street.trim(), houseNumber.trim())
            .filter { it.isNotBlank() }.joinToString(" ")
        return listOf(city.trim(), streetPart)
            .filter { it.isNotBlank() }.joinToString(", ")
    }

    internal fun distanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return (r * 2 * atan2(sqrt(a), sqrt(1 - a))).toInt()
    }

    private fun firstNonBlank(vararg values: String): String? =
        values.firstOrNull { it.isNotBlank() }?.trim()

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 10000
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.setRequestProperty("Accept-Language", "hu")
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPost(url: String, formBody: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 8000
        conn.readTimeout = 20000
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        try {
            conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
