package hu.giraffe.fuel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.giraffe.fuel.data.FuelEntry
import hu.giraffe.fuel.data.Vehicle
import hu.giraffe.fuel.domain.ConsumptionCalculator
import hu.giraffe.fuel.domain.StatsCalculator
import java.util.Calendar

@Composable
fun HistoryScreen(
    vehicle: Vehicle?,
    entries: List<FuelEntry>,
    onEdit: (FuelEntry) -> Unit,
    onDelete: (FuelEntry) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<FuelEntry?>(null) }
    val segmentsByEnd = remember(entries) {
        ConsumptionCalculator.segments(entries).associateBy { it.endEntryId }
    }
    val filtered = entries
        .filter {
            query.isBlank() || it.station.contains(query, true) ||
                it.note.contains(query, true) || fmtDate(it.timestamp).contains(query)
        }
        .sortedByDescending { it.timestamp }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tankolások", style = MaterialTheme.typography.headlineMedium)
        Text(
            vehicle?.let { "${it.name} • ${entries.size} bejegyzés" } ?: "Nincs kiválasztott jármű",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Keresés benzinkút, megjegyzés, dátum alapján") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        if (filtered.isEmpty()) {
            InfoCard(Modifier.fillMaxWidth()) {
                Text(
                    if (entries.isEmpty()) "Még nincs tankolás rögzítve. Az „Új tankolás” gombbal két fotóból rögzítheted az elsőt."
                    else "Nincs találat a keresésre.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { entry ->
                val seg = segmentsByEnd[entry.id]
                InfoCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${fmtNum(entry.amount)} ${vehicle?.fuel?.unit ?: "L"}  •  ${fmtFt(entry.totalFt)}",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                            )
                            Text(
                                buildString {
                                    append(fmtDateTime(entry.timestamp))
                                    if (entry.station.isNotBlank()) append("  •  ${entry.station}")
                                    append("  •  ${fmtNum(entry.unitPriceFt, 1)} Ft/${vehicle?.fuel?.unit ?: "L"}")
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                            )
                            Text(
                                buildString {
                                    entry.odoKm?.let { append(fmtKm(it)) }
                                    append(if (entry.fullTank) "  •  Teletank" else "  •  Részleges")
                                    if (entry.missedPrevious) append("  •  Kimaradt előző")
                                },
                                fontSize = 13.sp
                            )
                            if (seg != null) {
                                Text(
                                    "Fogyasztás: ${fmtNum(seg.consumptionPer100)} ${vehicle?.fuel?.unit ?: "L"}/100 km" +
                                        "  (${fmtKm(seg.distanceKm)} alatt)" +
                                        if (seg.uncertain) "  ⚠ pontatlan lehet" else "",
                                    color = if (seg.uncertain) Attention else Energy,
                                    fontWeight = FontWeight.SemiBold, fontSize = 13.sp
                                )
                            }
                            if (entry.note.isNotBlank()) {
                                Text(entry.note, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            }
                        }
                        Column {
                            IconButton(onClick = { onEdit(entry) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Szerkesztés")
                            }
                            IconButton(onClick = { toDelete = entry }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Törlés",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Tankolás törlése") },
            text = { Text("Biztosan törlöd a(z) ${fmtDate(entry.timestamp)}-i tankolást? A statisztikák újraszámolódnak.") },
            confirmButton = {
                TextButton(onClick = { onDelete(entry); toDelete = null }) { Text("Törlés") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Mégse") }
            }
        )
    }
}

enum class StatsPeriod(val label: String) {
    DAYS30("30 nap"), MONTH("Hónap"), YEAR("Év"), ALL("Összes")
}

@Composable
fun StatsScreen(vehicle: Vehicle?, entries: List<FuelEntry>) {
    var period by remember { mutableStateOf(StatsPeriod.ALL) }
    val now = System.currentTimeMillis()
    val from = when (period) {
        StatsPeriod.DAYS30 -> now - 30L * 24 * 3600 * 1000
        StatsPeriod.MONTH -> Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        }.timeInMillis
        StatsPeriod.YEAR -> Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        }.timeInMillis
        StatsPeriod.ALL -> 0L
    }
    val filtered = entries.filter { it.timestamp >= from }
    val unit = vehicle?.fuel?.unit ?: "L"
    val segments = remember(entries) { ConsumptionCalculator.segments(entries) }
        .filter { it.endTimestamp >= from }
    val monthly = remember(filtered) { StatsCalculator.monthlyCosts(filtered) }
    val totalCost = filtered.sumOf { it.totalFt }
    val totalAmount = filtered.sumOf { it.amount }
    val avgPrice = ConsumptionCalculator.weightedUnitPrice(filtered)
    val avgCons = ConsumptionCalculator.weightedAverage(entries)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Statisztika", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsPeriod.entries.forEach { p ->
                FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Összes költség", fmtFt(totalCost), Modifier.weight(1f))
            StatTile("Összes üzemanyag", "${fmtNum(totalAmount, 1)} $unit", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Átlagfogyasztás", avgCons?.let { "${fmtNum(it)} $unit/100 km" } ?: "–", Modifier.weight(1f), accent = Energy)
            StatTile("Súlyozott átlagár", avgPrice?.let { "${fmtNum(it, 1)} Ft/$unit" } ?: "–", Modifier.weight(1f))
        }

        InfoCard(Modifier.fillMaxWidth()) {
            Column {
                Text("ÁTLAGFOGYASZTÁS VÁLTOZÁSA ($unit/100 KM)", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                LineChart(segments.map { it.consumptionPer100 }, Modifier.fillMaxWidth().height(150.dp))
                if (segments.isNotEmpty()) {
                    Text(
                        "Utolsó: ${fmtNum(segments.last().consumptionPer100)} $unit/100 km",
                        color = Energy, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        InfoCard(Modifier.fillMaxWidth()) {
            Column {
                Text("ÜZEMANYAGÁR VÁLTOZÁSA (FT/$unit)", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                LineChart(
                    filtered.sortedBy { it.timestamp }.map { it.unitPriceFt },
                    Modifier.fillMaxWidth().height(150.dp), color = Attention
                )
            }
        }

        InfoCard(Modifier.fillMaxWidth()) {
            Column {
                Text("HAVI TANKOLÁSI KÖLTSÉG", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                BarChart(
                    monthly.takeLast(8).map { fmtMonth(it.first) to it.second.toDouble() },
                    Modifier.fillMaxWidth().height(170.dp),
                    formatValue = { fmtFt(it.toLong()).removeSuffix(" Ft") }
                )
            }
        }

        // Benzinkutak összehasonlítása
        val byStation = filtered.filter { it.station.isNotBlank() }
            .groupBy { it.station.trim() }
            .mapValues { (_, list) -> list.map { it.unitPriceFt }.average() }
            .entries.sortedBy { it.value }
        if (byStation.isNotEmpty()) {
            InfoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BENZINKUTAK ÁTLAGÁRA (FT/$unit)", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    byStation.forEachIndexed { i, (station, price) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(station, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (i == 0) Energy else MaterialTheme.colorScheme.onSurface)
                            Text(fmtNum(price, 1))
                        }
                    }
                }
            }
        }

        // Tényleges vs. fedélzeti fogyasztás
        val boardValues = filtered.mapNotNull { it.boardConsumption }
        if (avgCons != null && boardValues.isNotEmpty()) {
            val boardAvg = boardValues.average()
            InfoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("TÉNYLEGES VS. MŰSZERFAL", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text("Tényleges: ${fmtNum(avgCons)} $unit/100 km")
                    Text("Fedélzeti számítógép: ${fmtNum(boardAvg)} $unit/100 km")
                    Text(
                        "Eltérés: ${fmtNum(avgCons - boardAvg)} $unit/100 km",
                        color = Attention, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
