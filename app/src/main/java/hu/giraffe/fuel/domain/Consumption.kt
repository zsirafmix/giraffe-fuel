package hu.giraffe.fuel.domain

import hu.giraffe.fuel.data.FuelEntry
import kotlin.math.abs

/** Egy teletankolástól teletankolásig tartó mérési időszak eredménye. */
data class ConsumptionSegment(
    /** A záró (teletank) bejegyzés id-ja – ehhez tartozik a fogyasztási érték. */
    val endEntryId: Long,
    val endTimestamp: Long,
    val distanceKm: Long,
    val fuelUsed: Double,
    val consumptionPer100: Double,
    val costFt: Long,
    val costPerKm: Double,
    /** Igaz, ha köztes kimaradt tankolást jelöltek – az érték pontatlan lehet. */
    val uncertain: Boolean
)

/**
 * Tényleges fogyasztás két egymást követő teletankolás között,
 * a köztes részleges tankolásokkal együtt.
 * A kezdő teletankolás mennyisége NEM számít bele az időszakba.
 */
object ConsumptionCalculator {

    fun segments(entries: List<FuelEntry>): List<ConsumptionSegment> {
        val sorted = entries.sortedWith(compareBy({ it.timestamp }, { it.id }))
        val result = mutableListOf<ConsumptionSegment>()
        var startFull: FuelEntry? = null
        var fuelSinceStart = 0.0
        var costSinceStart = 0L
        var uncertain = false

        for (entry in sorted) {
            val start = startFull
            if (start == null) {
                if (entry.fullTank && entry.odoKm != null) {
                    startFull = entry
                    fuelSinceStart = 0.0
                    costSinceStart = 0L
                    uncertain = false
                }
                continue
            }
            // A kezdő teletank utáni minden tankolás beleszámít.
            fuelSinceStart += entry.amount
            costSinceStart += entry.totalFt
            if (entry.missedPrevious) uncertain = true

            if (entry.fullTank && entry.odoKm != null && start.odoKm != null) {
                val distance = entry.odoKm - start.odoKm
                if (distance > 0 && fuelSinceStart > 0) {
                    result += ConsumptionSegment(
                        endEntryId = entry.id,
                        endTimestamp = entry.timestamp,
                        distanceKm = distance,
                        fuelUsed = fuelSinceStart,
                        consumptionPer100 = fuelSinceStart / distance * 100.0,
                        costFt = costSinceStart,
                        costPerKm = costSinceStart.toDouble() / distance,
                        uncertain = uncertain
                    )
                }
                startFull = entry
                fuelSinceStart = 0.0
                costSinceStart = 0L
                uncertain = false
            }
        }
        return result
    }

    /** Súlyozott átlagfogyasztás az összes mérési időszakból. */
    fun weightedAverage(entries: List<FuelEntry>): Double? {
        val segs = segments(entries)
        val dist = segs.sumOf { it.distanceKm }
        if (dist <= 0) return null
        return segs.sumOf { it.fuelUsed } / dist * 100.0
    }

    fun weightedUnitPrice(entries: List<FuelEntry>): Double? {
        val amount = entries.sumOf { it.amount }
        if (amount <= 0) return null
        return entries.sumOf { it.totalFt }.toDouble() / amount
    }

    /**
     * Matematikai ellenőrzés: mennyiség × egységár ≈ végösszeg.
     * Visszaadja az eltérés arányát (0.0 = tökéletes), vagy null-t ha nem számolható.
     */
    fun priceCheckDeviation(amount: Double?, unitPrice: Double?, totalFt: Long?): Double? {
        if (amount == null || unitPrice == null || totalFt == null) return null
        if (amount <= 0 || unitPrice <= 0 || totalFt <= 0) return null
        val expected = amount * unitPrice
        return abs(expected - totalFt) / totalFt
    }

    /** Ha a három adatból csak kettő ismert, kiszámolja a harmadikat. */
    fun completeTriple(amount: Double?, unitPrice: Double?, totalFt: Long?): Triple<Double?, Double?, Long?> {
        var a = amount; var p = unitPrice; var t = totalFt
        when {
            a != null && p != null && t == null -> t = Math.round(a * p)
            a != null && t != null && p == null && a > 0 -> p = t / a
            p != null && t != null && a == null && p > 0 -> a = t / p
        }
        return Triple(a, p, t)
    }
}

data class PeriodStats(
    val totalCostFt: Long = 0,
    val totalAmount: Double = 0.0,
    val entryCount: Int = 0
)

object StatsCalculator {
    fun between(entries: List<FuelEntry>, fromMs: Long, toMs: Long): PeriodStats {
        val inPeriod = entries.filter { it.timestamp in fromMs..toMs }
        return PeriodStats(
            totalCostFt = inPeriod.sumOf { it.totalFt },
            totalAmount = inPeriod.sumOf { it.amount },
            entryCount = inPeriod.size
        )
    }

    /** Havi költségek (év-hónap kulcs, időrendben). */
    fun monthlyCosts(entries: List<FuelEntry>): List<Pair<String, Long>> {
        val cal = java.util.Calendar.getInstance()
        val map = sortedMapOf<String, Long>()
        for (e in entries) {
            cal.timeInMillis = e.timestamp
            val key = "%04d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
            map[key] = (map[key] ?: 0L) + e.totalFt
        }
        return map.entries.map { it.key to it.value }
    }

    fun distanceKm(entries: List<FuelEntry>): Long {
        val odos = entries.mapNotNull { it.odoKm }
        if (odos.size < 2) return 0
        return (odos.max() - odos.min()).coerceAtLeast(0)
    }
}

/** Szabályalapú, helyi elemzések – csak elegendő adat esetén. */
object Insights {
    fun generate(entries: List<FuelEntry>): List<String> {
        val out = mutableListOf<String>()
        val segs = ConsumptionCalculator.segments(entries)
        if (segs.size >= 3) {
            val last = segs.last().consumptionPer100
            val prevAvg = segs.dropLast(1).takeLast(3).map { it.consumptionPer100 }.average()
            if (prevAvg > 0) {
                val change = (last - prevAvg) / prevAvg * 100
                when {
                    change >= 5 -> out += "Az átlagfogyasztásod ${"%.0f".format(change)}%-kal magasabb a megszokottnál. Érdemes figyelni, de önmagában nem jelent műszaki hibát."
                    change <= -5 -> out += "Az átlagfogyasztásod ${"%.0f".format(-change)}%-kal alacsonyabb a megszokottnál. Szép munka!"
                }
            }
        }
        if (entries.size >= 4) {
            val lastPrice = entries.maxByOrNull { it.timestamp }?.unitPriceFt ?: 0.0
            val avgPrice = ConsumptionCalculator.weightedUnitPrice(entries.dropLast(1)) ?: 0.0
            if (avgPrice > 0 && lastPrice > avgPrice * 1.05) {
                out += "Az utolsó tankolás egységára magasabb volt az átlagosnál."
            } else if (avgPrice > 0 && lastPrice < avgPrice * 0.95 && lastPrice > 0) {
                out += "Az utolsó tankolás egységára kedvezőbb volt az átlagosnál."
            }
        }
        // Benzinkút-összehasonlítás
        val byStation = entries.filter { it.station.isNotBlank() }
            .groupBy { it.station.trim() }
            .filterValues { it.size >= 2 }
        if (byStation.size >= 2) {
            val cheapest = byStation.minByOrNull { (_, list) -> list.map { it.unitPriceFt }.average() }
            if (cheapest != null) {
                out += "A rögzített adatok alapján a(z) ${cheapest.key} kútnál tankoltál átlagosan a legkedvezőbb áron."
            }
        }
        return out
    }
}
