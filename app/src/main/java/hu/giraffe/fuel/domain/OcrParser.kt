package hu.giraffe.fuel.domain

import kotlin.math.abs

data class PumpResult(
    val amount: Double? = null,
    val totalFt: Long? = null,
    val unitPriceFt: Double? = null,
    val station: String? = null,
    val fuelTypeName: String? = null,
    /** Számított (nem közvetlenül leolvasott) mezők nevei. */
    val calculatedFields: Set<String> = emptySet(),
    val rawText: String = ""
)

data class DashboardResult(
    val odoKm: Long? = null,
    val tripKm: Double? = null,
    val boardConsumption: Double? = null,
    val rangeKm: Long? = null,
    val rawText: String = ""
)

/**
 * OCR-szövegből strukturált tankolási adat.
 * Elv: soha nem talál ki adatot – ami nem ismerhető fel biztosan, az null marad,
 * a felhasználó az ellenőrző képernyőn javíthatja.
 */
object OcrParser {

    private val numberRegex = Regex("""\d{1,3}(?:[ .]\d{3})+(?:[.,]\d+)?|\d+(?:[.,]\d+)?""")

    private val stationNames = listOf(
        "MOL", "SHELL", "OMV", "ORLEN", "LUKOIL", "AUCHAN", "TESCO", "AVIA",
        "ENI", "AGIP", "BP", "ESSO", "JET", "Q8", "TAMOIL", "GULF", "OIL!",
        "ARAL", "TOTAL", "CIRCLE K", "SOCAR", "PETROM", "ROMPETROL"
    )

    internal fun parseNumber(token: String): Double? {
        var t = token.trim().replace(" ", "")
        // Ezres elválasztó pont: 26.350 -> 26350 (ha utána pontosan 3 számjegy és nincs tizedes)
        if (Regex("""^\d{1,3}(\.\d{3})+$""").matches(t)) {
            t = t.replace(".", "")
        } else {
            t = t.replace(",", ".")
            // 1.234.56 típusú maradék pontok kezelése
            if (t.count { it == '.' } > 1) {
                val last = t.lastIndexOf('.')
                t = t.substring(0, last).replace(".", "") + t.substring(last)
            }
        }
        return t.toDoubleOrNull()
    }

    internal fun numbersIn(text: String): List<Double> =
        numberRegex.findAll(text).mapNotNull { parseNumber(it.value) }.toList()

    private fun lineValue(lines: List<String>, keywords: List<String>): Double? {
        for (line in lines) {
            val lower = line.lowercase()
            if (keywords.any { lower.contains(it) }) {
                val nums = numbersIn(line)
                if (nums.isNotEmpty()) return nums.max()
            }
        }
        return null
    }

    fun detectStation(text: String): String? {
        val upper = text.uppercase()
        return stationNames.firstOrNull { name ->
            Regex("""(?<![A-ZÁÉÍÓÖŐÚÜŰ])${Regex.escape(name)}(?![A-ZÁÉÍÓÖŐÚÜŰ])""").containsMatchIn(upper)
        }?.let { if (it == "OIL!") "OIL!" else it.lowercase().replaceFirstChar { c -> c.uppercase() } }
    }

    fun detectFuel(text: String): String? {
        val lower = text.lowercase()
        return when {
            "adblue" in lower && "dízel" !in lower && "diesel" !in lower && "gázolaj" !in lower -> null
            "lpg" in lower || "autógáz" in lower -> "LPG"
            "cng" in lower -> "CNG"
            "dízel" in lower || "diesel" in lower || "gázolaj" in lower -> "DIESEL"
            "benzin" in lower || "e10" in lower || "95" in lower || "100" in lower -> "PETROL"
            else -> null
        }
    }

    /** Benzinkút kijelzője vagy blokk/számla feldolgozása. */
    fun parsePump(text: String): PumpResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var total = lineValue(lines, listOf("fizetendő", "végösszeg", "összeg", "total", "fizetve", "összesen"))
            ?.takeIf { it in 100.0..500_000.0 }?.let { Math.round(it) }
        var amount = lineValue(lines, listOf("mennyiség", "liter", "quantity", "volume"))
            ?.takeIf { it in 0.5..300.0 }
        var price = lineValue(lines, listOf("egységár", "literenként", "ár/l", "ft/l", "unit price"))
            ?.takeIf { it in 30.0..3_000.0 }

        // Címke nélküli kijelző: a mennyiség × ár ≈ összeg összefüggés alapján keresünk hármast.
        if (total == null || amount == null || price == null) {
            val nums = numbersIn(text)
                .filterNot { it in 2020.0..2035.0 && it == Math.floor(it) } // évszámok ki
                .distinct()
            var best: Triple<Double, Double, Long>? = null
            var bestDev = Double.MAX_VALUE
            for (a in nums.filter { it in 1.0..300.0 }) {
                for (p in nums.filter { it in 30.0..3_000.0 && it != a }) {
                    for (t in nums.filter { it in 500.0..500_000.0 && it == Math.floor(it) }) {
                        val dev = abs(a * p - t) / t
                        if (dev < bestDev) {
                            bestDev = dev
                            best = Triple(a, p, Math.round(t))
                        }
                    }
                }
            }
            if (best != null && bestDev < 0.02) {
                if (amount == null) amount = best.first
                if (price == null) price = best.second
                if (total == null) total = best.third
            } else {
                // Nincs megbízható hármas: csak a legvalószínűbb egyedi értékeket adjuk vissza.
                if (amount == null) amount = nums.firstOrNull { it in 5.0..150.0 && it != Math.floor(it) }
                if (total == null) total = nums.filter { it in 1_000.0..200_000.0 && it == Math.floor(it) }
                    .maxOrNull()?.let { Math.round(it) }
                if (price == null) price = nums.firstOrNull {
                    it in 300.0..1_500.0 && it != amount && (total == null || it != total.toDouble())
                }
            }
        }

        val calculated = mutableSetOf<String>()
        val (a2, p2, t2) = ConsumptionCalculator.completeTriple(amount, price, total)
        if (amount == null && a2 != null) calculated += "amount"
        if (price == null && p2 != null) calculated += "unitPrice"
        if (total == null && t2 != null) calculated += "total"

        return PumpResult(
            amount = a2, totalFt = t2, unitPriceFt = p2,
            station = detectStation(text),
            fuelTypeName = detectFuel(text),
            calculatedFields = calculated,
            rawText = text
        )
    }

    /** Műszerfal feldolgozása: ODO, TRIP, átlagfogyasztás, hatótáv. */
    fun parseDashboard(text: String): DashboardResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val nums = numbersIn(text)

        var odo = lineValue(lines, listOf("odo", "összes", "total km"))
            ?.takeIf { it in 1_000.0..2_000_000.0 }?.let { Math.round(it) }
        if (odo == null) {
            // A legnagyobb 5-7 jegyű egész szám a legvalószínűbb kilométeróra-állás.
            odo = nums.filter { it in 10_000.0..2_000_000.0 && it == Math.floor(it) }
                .maxOrNull()?.let { Math.round(it) }
        }

        var trip = lineValue(lines, listOf("trip"))
            ?.takeIf { it in 0.0..9_999.0 && (odo == null || it != odo.toDouble()) }

        var board = lineValue(lines, listOf("l/100", "átlag", "avg", "fogyasztás"))
            ?.takeIf { it in 2.0..40.0 }
        if (board == null) {
            board = nums.firstOrNull { it in 3.0..25.0 && it != Math.floor(it) && it != trip }
        }

        val range = lineValue(lines, listOf("hatótáv", "range", "hátralévő"))
            ?.takeIf { it in 10.0..2_000.0 }?.let { Math.round(it) }

        if (trip == null) {
            trip = nums.firstOrNull {
                it in 1.0..9_999.0 && it != Math.floor(it) && it != board &&
                    (odo == null || it < odo)
            }
        }

        return DashboardResult(
            odoKm = odo, tripKm = trip, boardConsumption = board,
            rangeKm = range, rawText = text
        )
    }
}
