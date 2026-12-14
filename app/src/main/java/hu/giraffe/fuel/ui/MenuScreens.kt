package hu.giraffe.fuel.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.giraffe.fuel.data.FuelEntry
import hu.giraffe.fuel.data.FuelType
import hu.giraffe.fuel.data.ServiceCategories
import hu.giraffe.fuel.data.ServiceEntry
import hu.giraffe.fuel.data.Vehicle
import hu.giraffe.fuel.domain.ConsumptionCalculator

enum class MenuSection(val label: String) {
    ROOT("Menü"), VEHICLES("Járművek"), SERVICE("Szerviznapló"),
    CALCULATOR("Útiköltség-kalkulátor"), EXPORT("Exportálás"), SETTINGS("Beállítások")
}

@Composable
fun MenuScreen(
    section: MenuSection,
    onSection: (MenuSection) -> Unit,
    vehicles: List<Vehicle>,
    selected: Vehicle?,
    entries: List<FuelEntry>,
    serviceEntries: List<ServiceEntry>,
    themeMode: ThemeMode,
    vm: FuelViewModel
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (section != MenuSection.ROOT) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSection(MenuSection.ROOT) }) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Vissza")
                }
                Text(section.label, style = MaterialTheme.typography.headlineMedium)
            }
        } else {
            Text("Menü", style = MaterialTheme.typography.headlineMedium)
        }

        when (section) {
            MenuSection.ROOT -> {
                MenuItem(Icons.Filled.DirectionsCar, "Járművek",
                    "${vehicles.size} jármű • korlátlan számú kezelhető") { onSection(MenuSection.VEHICLES) }
                MenuItem(Icons.Filled.Build, "Szerviz- és költségnapló",
                    "Olajcsere, biztosítás, matrica és minden egyéb költség") { onSection(MenuSection.SERVICE) }
                MenuItem(Icons.Filled.Calculate, "Útiköltség-kalkulátor",
                    "Tervezett utazás várható költsége") { onSection(MenuSection.CALCULATOR) }
                MenuItem(Icons.Filled.Download, "Exportálás és mentés",
                    "CSV és JSON export a kiválasztott helyre") { onSection(MenuSection.EXPORT) }
                MenuItem(Icons.Filled.Settings, "Beállítások",
                    "Téma, demóadatok, adatvédelem") { onSection(MenuSection.SETTINGS) }
                Spacer(Modifier.height(8.dp))
                Text("GIRAFFE Fuel 1.0.0 • Két fotó. Egy tankolás. Minden adat.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text("Minden adat a készülékeden marad. Nincs regisztráció, reklám vagy követés.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            MenuSection.VEHICLES -> VehiclesSection(vehicles, selected, vm)
            MenuSection.SERVICE -> ServiceSection(selected, serviceEntries, vm)
            MenuSection.CALCULATOR -> CalculatorSection(selected, entries)
            MenuSection.EXPORT -> ExportSection(selected, entries, serviceEntries, vm)
            MenuSection.SETTINGS -> SettingsSection(themeMode, vehicles, vm)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MenuItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    InfoCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Energy)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            TextButton(onClick = onClick) { Text("Megnyitás") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehiclesSection(vehicles: List<Vehicle>, selected: Vehicle?, vm: FuelViewModel) {
    var editing by remember { mutableStateOf<Vehicle?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Vehicle?>(null) }

    vehicles.forEach { v ->
        InfoCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(v.name + if (v.isDemo) "  (demó)" else "",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        listOf(v.make, v.model, v.year?.toString() ?: "", v.plate)
                            .filter { it.isNotBlank() }.joinToString(" • "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                    )
                    Text(v.fuel.label + (v.tankSize?.let { "  •  Tank: ${fmtNum(it, 0)} ${v.fuel.unit}" } ?: ""),
                        fontSize = 13.sp)
                }
                if (v.id == selected?.id) {
                    Text("Aktív", color = Energy, fontWeight = FontWeight.Bold)
                } else {
                    TextButton(onClick = { vm.selectVehicle(v.id) }) { Text("Kiválasztás") }
                }
                IconButton(onClick = { editing = v; showForm = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Szerkesztés")
                }
                IconButton(onClick = { toDelete = v }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Törlés",
                        tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    Button(onClick = { editing = null; showForm = true }, Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Text("   Új jármű")
    }

    if (showForm) {
        VehicleFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { vehicle ->
                vm.saveVehicle(vehicle)
                showForm = false
            }
        )
    }
    toDelete?.let { v ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Jármű törlése") },
            text = { Text("A(z) ${v.name} jármű és az összes tankolása, szervizbejegyzése törlődik. Ez nem vonható vissza.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteVehicle(v); toDelete = null }) { Text("Törlés") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Mégse") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleFormDialog(initial: Vehicle?, onDismiss: () -> Unit, onSave: (Vehicle) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var make by remember { mutableStateOf(initial?.make ?: "") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var year by remember { mutableStateOf(initial?.year?.toString() ?: "") }
    var plate by remember { mutableStateOf(initial?.plate ?: "") }
    var tank by remember { mutableStateOf(initial?.tankSize?.toString()?.replace('.', ',') ?: "") }
    var startOdo by remember { mutableStateOf(initial?.startOdoKm?.toString() ?: "") }
    var fuelType by remember { mutableStateOf(initial?.fuel ?: FuelType.PETROL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Új jármű" else "Jármű szerkesztése") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextFieldSimple("Jármű neve *", name, { name = it })
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextFieldSimple("Gyártó", make, { make = it }, Modifier.weight(1f))
                    TextFieldSimple("Modell", model, { model = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("Évjárat", year, { year = it }, Modifier.weight(1f))
                    TextFieldSimple("Rendszám", plate, { plate = it }, Modifier.weight(1f))
                }
                Text("Üzemanyag típusa", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FuelType.entries.forEach { ft ->
                        FilterChip(selected = fuelType == ft, onClick = { fuelType = ft },
                            label = { Text(ft.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField("Tank mérete", tank, { tank = it }, Modifier.weight(1f), suffix = fuelType.unit)
                    NumberField("Kezdő km-állás", startOdo, { startOdo = it }, Modifier.weight(1f), suffix = "km")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: Vehicle(name = name.trim())).copy(
                            name = name.trim(), make = make.trim(), model = model.trim(),
                            year = year.toIntOrNull(), plate = plate.trim().uppercase(),
                            fuelType = fuelType.name, tankSize = parseUserDouble(tank),
                            startOdoKm = parseUserLong(startOdo)
                        )
                    )
                }
            ) { Text("Mentés") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Mégse") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceSection(vehicle: Vehicle?, service: List<ServiceEntry>, vm: FuelViewModel) {
    if (vehicle == null) {
        InfoCard(Modifier.fillMaxWidth()) { Text("Előbb adj hozzá egy járművet.") }
        return
    }
    var category by remember { mutableStateOf(ServiceCategories.all.first()) }
    var title by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var odo by remember { mutableStateOf("") }

    val total = service.sumOf { it.costFt }
    StatTile("Szerviz- és egyéb költségek összesen", fmtFt(total), Modifier.fillMaxWidth())

    InfoCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Új költség", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceCategories.all.forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c },
                        label = { Text(c) })
                }
            }
            TextFieldSimple("Megnevezés", title, { title = it })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Összeg", cost, { cost = it }, Modifier.weight(1f), suffix = "Ft")
                NumberField("Km-állás", odo, { odo = it }, Modifier.weight(1f), suffix = "km")
            }
            Button(
                enabled = (parseUserLong(cost) ?: 0) > 0,
                onClick = {
                    vm.saveService(
                        ServiceEntry(
                            vehicleId = vehicle.id, timestamp = System.currentTimeMillis(),
                            category = category,
                            title = title.ifBlank { category },
                            costFt = parseUserLong(cost) ?: 0,
                            odoKm = parseUserLong(odo)
                        )
                    )
                    title = ""; cost = ""; odo = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Költség rögzítése") }
        }
    }

    service.forEach { s ->
        InfoCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${s.category} – ${s.title}", fontWeight = FontWeight.SemiBold)
                    Text(fmtDate(s.timestamp) + (s.odoKm?.let { "  •  ${fmtKm(it)}" } ?: ""),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
                Text(fmtFt(s.costFt), fontWeight = FontWeight.Bold)
                IconButton(onClick = { vm.deleteService(s) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Törlés",
                        tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CalculatorSection(vehicle: Vehicle?, entries: List<FuelEntry>) {
    val unit = vehicle?.fuel?.unit ?: "L"
    val avgCons = ConsumptionCalculator.weightedAverage(entries)
    val lastPrice = entries.maxByOrNull { it.timestamp }?.unitPriceFt
    var distance by remember { mutableStateOf("300") }
    var roundTrip by remember { mutableStateOf(true) }
    var consumption by remember(avgCons) { mutableStateOf(avgCons?.let { fmtNum(it) } ?: "6,5") }
    var price by remember(lastPrice) { mutableStateOf(lastPrice?.let { fmtNum(it, 0) } ?: "620") }
    var passengers by remember { mutableStateOf("2") }
    var toll by remember { mutableStateOf("") }
    var other by remember { mutableStateOf("") }

    val dist = (parseUserDouble(distance) ?: 0.0) * if (roundTrip) 2 else 1
    val cons = parseUserDouble(consumption) ?: 0.0
    val pr = parseUserDouble(price) ?: 0.0
    val fuelNeeded = dist * cons / 100.0
    val fuelCost = fuelNeeded * pr
    val totalCost = fuelCost + (parseUserDouble(toll) ?: 0.0) + (parseUserDouble(other) ?: 0.0)
    val pax = (parseUserDouble(passengers) ?: 1.0).coerceAtLeast(1.0)

    InfoCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField("Távolság (egy irány)", distance, { distance = it }, suffix = "km")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Oda-vissza út", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Switch(checked = roundTrip, onCheckedChange = { roundTrip = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Átlagfogyasztás", consumption, { consumption = it },
                    Modifier.weight(1f), suffix = "$unit/100 km")
                NumberField("Üzemanyagár", price, { price = it },
                    Modifier.weight(1f), suffix = "Ft/$unit")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Utasok száma", passengers, { passengers = it }, Modifier.weight(1f))
                NumberField("Autópályadíj", toll, { toll = it }, Modifier.weight(1f), suffix = "Ft")
            }
            NumberField("Egyéb költség", other, { other = it }, suffix = "Ft")
            if (avgCons != null) {
                Text("A fogyasztás a járműved mért átlaga alapján van kitöltve.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile("Szükséges üzemanyag", "${fmtNum(fuelNeeded, 1)} $unit", Modifier.weight(1f))
        StatTile("Üzemanyagköltség", fmtFt(Math.round(fuelCost)), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile("Teljes utazási költség", fmtFt(Math.round(totalCost)), Modifier.weight(1f), accent = Energy)
        StatTile("Egy főre jutó költség", fmtFt(Math.round(totalCost / pax)), Modifier.weight(1f))
    }
}

@Composable
private fun ExportSection(
    vehicle: Vehicle?,
    entries: List<FuelEntry>,
    service: List<ServiceEntry>,
    vm: FuelViewModel
) {
    val context = LocalContext.current
    var pendingContent by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val content = pendingContent
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess { message = "Export kész: ${entries.size} tankolás mentve." }
                .onFailure { message = "Az export nem sikerült: ${it.message}" }
        }
        pendingContent = null
    }

    InfoCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("A kiválasztott jármű adatai exportálhatók. A mentés helyét te választod ki.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                enabled = vehicle != null,
                onClick = {
                    pendingContent = vm.buildCsv(vehicle, entries)
                    createDoc.launch("giraffe-fuel-tankolasok.csv")
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("CSV export (Excelben megnyitható)") }
            OutlinedButton(
                enabled = vehicle != null,
                onClick = {
                    pendingContent = vm.buildJson(vehicle, entries, service)
                    createDoc.launch("giraffe-fuel-mentes.json")
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("JSON biztonsági mentés") }
            message?.let { Text(it, color = Energy, fontWeight = FontWeight.SemiBold) }
        }
    }
    Text(
        "Az XLSX- és PDF-riport, valamint a felhőszinkron a következő ütemben érkezik. " +
            "A CSV Excelben és LibreOffice-ban is megnyitható.",
        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
    )
}

@Composable
private fun SettingsSection(themeMode: ThemeMode, vehicles: List<Vehicle>, vm: FuelViewModel) {
    var confirmDeleteAll by remember { mutableStateOf(false) }

    InfoCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Megjelenés", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = themeMode == ThemeMode.DARK,
                    onClick = { vm.setTheme(ThemeMode.DARK) }, label = { Text("Sötét") })
                FilterChip(selected = themeMode == ThemeMode.LIGHT,
                    onClick = { vm.setTheme(ThemeMode.LIGHT) }, label = { Text("Világos") })
                FilterChip(selected = themeMode == ThemeMode.SYSTEM,
                    onClick = { vm.setTheme(ThemeMode.SYSTEM) }, label = { Text("Rendszer") })
            }
        }
    }
    InfoCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Demóadatok", style = MaterialTheme.typography.titleMedium)
            Text("A demójármű mintaadatai külön jelölve vannak, a valódi adatokkal nem keverednek.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            if (vehicles.any { it.isDemo }) {
                OutlinedButton(onClick = { vm.deleteDemoData() }, Modifier.fillMaxWidth()) {
                    Text("Demóadatok törlése")
                }
            } else {
                OutlinedButton(onClick = { vm.loadDemoData() }, Modifier.fillMaxWidth()) {
                    Text("Demóadatok betöltése")
                }
            }
        }
    }
    InfoCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Adatvédelem", style = MaterialTheme.typography.titleMedium)
            Text(
                "• Minden adat és fénykép a készülékeden marad.\n" +
                    "• A szövegfelismerés offline, beépített modellel fut.\n" +
                    "• Nincs regisztráció, reklám, követőkód vagy kötelező internet.\n" +
                    "• Kamera- és helyengedélyt csak használatkor kérünk.\n" +
                    "• Nincs folyamatos háttér-helymeghatározás.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
            )
            OutlinedButton(onClick = { confirmDeleteAll = true }, Modifier.fillMaxWidth()) {
                Text("Összes adat törlése", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Összes adat törlése") },
            text = { Text("Minden jármű, tankolás és szervizbejegyzés véglegesen törlődik erről a készülékről.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteAllData(); confirmDeleteAll = false }) { Text("Törlés") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAll = false }) { Text("Mégse") } }
        )
    }
}
