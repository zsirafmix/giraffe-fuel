package hu.giraffe.fuel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.giraffe.fuel.data.FuelEntry
import kotlinx.coroutines.delay

enum class Tab(val label: String) {
    DASHBOARD("Áttekintés"), HISTORY("Tankolások"), NEW("Új tankolás"),
    STATS("Statisztika"), MENU("Menü")
}

@Composable
fun GiraffeFuelApp(vm: FuelViewModel = viewModel()) {
    val themeMode by vm.themeMode.collectAsState()
    GiraffeFuelTheme(themeMode) {
        var splash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            delay(900)
            splash = false
        }
        if (splash) {
            SplashScreen()
            return@GiraffeFuelTheme
        }

        val vehicles by vm.vehicles.collectAsState()
        val selectedId by vm.selectedVehicleId.collectAsState()
        val entries by vm.entries.collectAsState()
        val serviceEntries by vm.serviceEntries.collectAsState()
        val selected = vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()

        var tab by remember { mutableStateOf(Tab.DASHBOARD) }
        var editing by remember { mutableStateOf<FuelEntry?>(null) }
        var menuSection by remember { mutableStateOf(MenuSection.ROOT) }
        var showVehicleForm by remember { mutableStateOf(false) }

        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = tab == Tab.DASHBOARD, onClick = { tab = Tab.DASHBOARD },
                        icon = { Icon(Icons.Filled.Dashboard, contentDescription = null) },
                        label = { Text(Tab.DASHBOARD.label) }
                    )
                    NavigationBarItem(
                        selected = tab == Tab.HISTORY, onClick = { tab = Tab.HISTORY },
                        icon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null) },
                        label = { Text(Tab.HISTORY.label) }
                    )
                    NavigationBarItem(
                        selected = tab == Tab.NEW,
                        onClick = { editing = null; tab = Tab.NEW },
                        icon = { Icon(Icons.Filled.LocalGasStation, contentDescription = null, tint = Energy) },
                        label = { Text(Tab.NEW.label, color = Energy, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = tab == Tab.STATS, onClick = { tab = Tab.STATS },
                        icon = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                        label = { Text(Tab.STATS.label) }
                    )
                    NavigationBarItem(
                        selected = tab == Tab.MENU, onClick = { tab = Tab.MENU },
                        icon = { Icon(Icons.Filled.Menu, contentDescription = null) },
                        label = { Text(Tab.MENU.label) }
                    )
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.DASHBOARD -> DashboardScreen(
                        vehicles = vehicles, selected = selected, entries = entries,
                        onSelectVehicle = { vm.selectVehicle(it) },
                        onNewFuel = { editing = null; tab = Tab.NEW },
                        onAddVehicle = { showVehicleForm = true },
                        onLoadDemo = { vm.loadDemoData() }
                    )
                    Tab.HISTORY -> HistoryScreen(
                        vehicle = selected, entries = entries,
                        onEdit = { editing = it; tab = Tab.NEW },
                        onDelete = { vm.deleteEntry(it) }
                    )
                    Tab.NEW -> {
                        if (selected == null) {
                            Column(
                                Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Előbb adj hozzá egy járművet.", style = MaterialTheme.typography.titleLarge)
                                androidx.compose.material3.Button(
                                    onClick = { showVehicleForm = true }
                                ) { Text("Jármű hozzáadása") }
                            }
                        } else {
                            NewFuelScreen(
                                vehicle = selected, entries = entries, editing = editing,
                                onSave = { entry ->
                                    vm.saveEntry(entry) {
                                        editing = null
                                        tab = Tab.HISTORY
                                    }
                                },
                                onCancel = { editing = null; tab = Tab.DASHBOARD }
                            )
                        }
                    }
                    Tab.STATS -> StatsScreen(vehicle = selected, entries = entries)
                    Tab.MENU -> MenuScreen(
                        section = menuSection, onSection = { menuSection = it },
                        vehicles = vehicles, selected = selected, entries = entries,
                        serviceEntries = serviceEntries, themeMode = themeMode, vm = vm
                    )
                }
            }
        }

        if (showVehicleForm) {
            VehicleFormDialog(
                initial = null,
                onDismiss = { showVehicleForm = false },
                onSave = { vehicle ->
                    vm.saveVehicle(vehicle)
                    showVehicleForm = false
                }
            )
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        Modifier.fillMaxSize().background(Graphite),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🦒", fontSize = 64.sp)
            Text("GIRAFFE / FUEL", color = Energy, fontWeight = FontWeight.Bold, fontSize = 28.sp)
            Text("Két fotó. Egy tankolás. Minden adat.", color = Steel, fontSize = 15.sp)
        }
    }
}
