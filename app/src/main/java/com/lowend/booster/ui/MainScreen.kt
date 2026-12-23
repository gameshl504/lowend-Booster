package com.lowend.booster.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lowend.booster.core.AppInfo
import com.lowend.booster.core.Shortcuts
import com.lowend.booster.core.Snapshot
import com.lowend.booster.core.SystemInfo
import com.lowend.booster.core.Tip

@Composable
fun MainScreen(vm: BoosterViewModel) {
    val s by vm.ui.collectAsState()
    var picking by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("⚡ LowEnd Booster", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Accent)
            Text("Versión ${s.version} · sin root, sin ADB, sin Shizuku", color = Muted, fontSize = 12.sp)
        }

        if (s.updateInfo != null) {
            item { UpdateBanner(s, vm) }
        }

        item { MonitorCard(s.snap) }
        item { TipsCard(s.tips) }

        item { SectionTitle("Acciones rápidas") }
        item { ActionsCard(s, vm) }

        item { SectionTitle("Tu juego") }
        item { GameCard(s, vm, onPick = { picking = true }) }

        item { SectionTitle("Atajos del sistema") }
        item { ShortcutsCard(vm) }

        item { SectionTitle("Actualizaciones") }
        item { UpdatesCard(s, vm) }

        item { LogCard(s.log, s.busy) }
        item {
            Text(
                "Esta versión no cambia resolución ni animaciones (Android lo bloquea sin ADB). " +
                    "Más detalle en docs/HOW_IT_WORKS.md",
                color = Muted, fontSize = 11.sp
            )
        }
    }

    if (picking) {
        AppPicker(
            apps = s.apps,
            onDismiss = { picking = false },
            onPick = { app ->
                vm.pickGame(app)
                picking = false
            }
        )
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Card, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))

@Composable
private fun StatRow(label: String, value: String, color: Color = Color.Unspecified) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp)
        Text(value, color = color, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }
}

@Composable
private fun UpdateBanner(s: UiState, vm: BoosterViewModel) = Panel {
    val info = s.updateInfo
    if (info != null) {
        Text("⬆ Versión ${info.version} disponible", color = Accent, fontWeight = FontWeight.Bold)
        if (info.notes.isNotBlank()) {
            Text(
                info.notes.take(400), color = Muted, fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Button(
            onClick = vm::installUpdate, enabled = s.busy == null,
            modifier = Modifier.padding(top = 10.dp)
        ) { Text("Descargar e instalar") }
        val pct = s.downloadPct
        if (pct != null) {
            LinearProgressIndicator(
                progress = { pct / 100f }, color = Accent, trackColor = Bg,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(8.dp)
            )
            Text("$pct %", fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun MonitorCard(n: Snapshot) = Panel {
    val pct = if (n.ramTotalMb > 0) n.ramUsedMb.toFloat() / n.ramTotalMb else 0f
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("RAM", fontWeight = FontWeight.SemiBold)
        Text("${n.ramUsedMb} / ${n.ramTotalMb} MB", fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }
    LinearProgressIndicator(
        progress = { pct },
        color = if (pct > 0.85f) Bad else if (pct > 0.7f) Warn else Accent,
        trackColor = Bg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(8.dp)
    )
    StatRow(
        "Almacenamiento libre", "%.1f GB".format(n.storageFreeGb),
        if (n.storageFreeGb < 8f) Warn else Color.Unspecified
    )
    StatRow(
        "Temperatura (batería)", "%.1f °C".format(n.tempC),
        if (n.tempC >= 42f) Bad else if (n.tempC >= 38f) Warn else Color.Unspecified
    )
    StatRow(
        "Estado térmico", SystemInfo.thermalName(n.thermalStatus),
        if (n.thermalStatus >= 3) Bad else if (n.thermalStatus >= 2) Warn else Color.Unspecified
    )
    val head = n.thermalHeadroom
    if (head != null) {
        StatRow(
            "Cercanía al límite de calor", "%.0f %%".format(head * 100f),
            if (head >= 0.95f) Bad else if (head >= 0.8f) Warn else Color.Unspecified
        )
    }
    StatRow(
        "Ahorro de batería", if (n.powerSave) "Activado" else "Apagado",
        if (n.powerSave) Warn else Color.Unspecified
    )
}

@Composable
private fun TipsCard(tips: List<Tip>) = Panel {
    Text("Consejos para ahora", fontWeight = FontWeight.SemiBold)
    for (t in tips) {
        Text(
            "• ${t.text}", fontSize = 13.sp,
            color = if (t.important) Warn else Color.Unspecified,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun ActionsCard(s: UiState, vm: BoosterViewModel) = Panel {
    Button(
        onClick = vm::freeRam, enabled = s.busy == null,
        modifier = Modifier.fillMaxWidth()
    ) { Text("🧹 Liberar RAM") }
    Text(
        "Cierra apps que están en segundo plano. Nunca la que estás usando ni música o llamadas.",
        color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
    )

    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("No molestar mientras juegas", fontWeight = FontWeight.SemiBold)
            Text(
                if (s.dndGranted) "Solo suenan las alarmas. Evita avisos que interrumpen la partida."
                else "Necesita un permiso especial: al activarlo te llevo a Ajustes.",
                color = Muted, fontSize = 12.sp
            )
        }
        Switch(
            checked = s.dnd, onCheckedChange = { vm.setDnd(it) },
            modifier = Modifier.padding(start = 12.dp)
        )
    }

    OutlinedButton(onClick = vm::openCacheDialog, modifier = Modifier.padding(top = 16.dp)) {
        Text("Limpiar caché (ventana del sistema)")
    }
    Text(
        "Hazlo de vez en cuando, no justo antes de jugar: los juegos tienen que volver a preparar sus shaders y la primera partida da más tirones.",
        color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun GameCard(s: UiState, vm: BoosterViewModel, onPick: () -> Unit) = Panel {
    val g = s.game
    if (g == null) {
        Text("Elige el juego que quieres optimizar.", color = Muted, fontSize = 13.sp)
        OutlinedButton(onClick = onPick, modifier = Modifier.padding(top = 8.dp)) { Text("Elegir juego") }
    } else {
        Text(g.label, fontWeight = FontWeight.Bold)
        Text(g.pkg, color = Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        Button(
            onClick = vm::launchGame, enabled = s.busy == null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        ) { Text("▶ Liberar RAM y abrir") }
        OutlinedButton(
            onClick = { vm.open(Shortcuts.appDetails(g.pkg)) },
            modifier = Modifier.padding(top = 8.dp)
        ) { Text("Ajustes de esta app (batería, fondo, permisos)") }
        TextButton(onClick = onPick) { Text("Cambiar juego") }
    }
}

@Composable
private fun ShortcutsCard(vm: BoosterViewModel) = Panel {
    Text(
        "Lo que Android no deja cambiar a una app, se hace en 2 toques desde estas pantallas:",
        color = Muted, fontSize = 12.sp
    )
    OutlinedButton(
        onClick = { vm.open(Shortcuts.developerOptions()) },
        modifier = Modifier.padding(top = 8.dp)
    ) { Text("Animaciones (Opciones de desarrollador)") }
    Text(
        "Pon las 3 escalas de animación en 0,5x o desactivadas. Solo hace falta tener activas las Opciones de desarrollador; no la depuración.",
        color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
    )
    OutlinedButton(
        onClick = { vm.open(Shortcuts.batteryOptimization()) },
        modifier = Modifier.padding(top = 8.dp)
    ) { Text("Optimización de batería") }
    OutlinedButton(
        onClick = { vm.open(Shortcuts.storage()) },
        modifier = Modifier.padding(top = 8.dp)
    ) { Text("Almacenamiento") }
}

@Composable
private fun UpdatesCard(s: UiState, vm: BoosterViewModel) = Panel {
    Text("Versión instalada: ${s.version}", fontSize = 13.sp)
    val text = s.updateText
    if (text != null) {
        Text(text, color = Warn, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { vm.checkUpdate() },
            enabled = !s.checking && s.busy == null
        ) { Text(if (s.checking) "Buscando…" else "Buscar actualización") }
        val info = s.updateInfo
        if (info != null) {
            Button(onClick = vm::installUpdate, enabled = s.busy == null) { Text("Instalar ${info.version}") }
        }
    }
}

@Composable
private fun LogCard(log: List<String>, busy: String?) = Panel {
    Text(if (busy != null) "Trabajando: $busy…" else "Registro", fontWeight = FontWeight.SemiBold)
    if (busy != null) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            color = Accent, trackColor = Bg
        )
    }
    if (log.isEmpty()) Text("Sin actividad todavía.", color = Muted, fontSize = 12.sp)
    for (line in log.take(8)) {
        Text(
            line, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
            color = if (line.startsWith("✘")) Bad else Color.Unspecified
        )
    }
}

@Composable
private fun AppPicker(apps: List<AppInfo>, onDismiss: () -> Unit, onPick: (AppInfo) -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = apps.filter { it.label.contains(query, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        title = { Text("Elegir juego") },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    singleLine = true, placeholder = { Text("Buscar…") },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(Modifier.height(320.dp)) {
                    items(shown) { app ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(app) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(app.label)
                            Text(
                                app.pkg + if (app.system) "  · sistema" else "",
                                color = Muted, fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    )
}
