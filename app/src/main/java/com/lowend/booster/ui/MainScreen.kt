package com.lowend.booster.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import kotlin.math.roundToInt
import com.lowend.booster.core.AppInfo
import com.lowend.booster.core.PerApp
import com.lowend.booster.core.Tweak
import com.lowend.booster.core.Tweaks
import com.lowend.booster.shell.ShizukuShell

private enum class Picker { NONE, GAME, FREEZE, RESTRICT }

@Composable
fun MainScreen(vm: BoosterViewModel) {
    val s by vm.ui.collectAsState()
    var picker by remember { mutableStateOf(Picker.NONE) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("⚡ LowEnd Booster", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Accent)
            Text("Más rendimiento para móviles de gama baja", color = Muted, fontSize = 13.sp)
        }

        item { StatusCard(s, onRequest = vm::requestPermission, onRefresh = vm::refresh) }
        item { MonitorCard(s) }

        if (s.ready) {
            item { ProfilesCard(s, vm) }
            item { SectionTitle("Ajustes del sistema") }
            items(Tweaks.all.filter { it.supported(s.caps!!) }) { t ->
                TweakRow(t, s.active, s.busy != null, s.resScale, vm)
            }
            item { SectionTitle("Un juego en concreto") }
            item { GameCard(s, vm, onPick = { picker = Picker.GAME }) }
            item { SectionTitle("Restringir en segundo plano (recomendado)") }
            item { RestrictCard(s, vm, onPick = { picker = Picker.RESTRICT }) }
            item { SectionTitle("Congelar bloatware (más agresivo)") }
            item { FreezeCard(s, vm, onPick = { picker = Picker.FREEZE }) }
        }

        item { LogCard(s.log, s.busy) }
        item { Text("Los cambios son reversibles. Más info en docs/SAFETY.md", color = Muted, fontSize = 11.sp) }
    }

    s.guardSeconds?.let { sec ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("¿Se ve bien la pantalla?") },
            text = { Text("Si no confirmas, la resolución original vuelve sola en $sec s.") },
            confirmButton = { Button(onClick = vm::confirmResolution) { Text("Mantener") } },
            dismissButton = { TextButton(onClick = vm::cancelResolution) { Text("Revertir") } }
        )
    }

    if (picker != Picker.NONE) {
        val list = when (picker) {
            Picker.FREEZE -> s.apps.filter { PerApp.canFreeze(it) && it.pkg !in s.frozen }
            Picker.RESTRICT -> s.apps.filter { PerApp.canFreeze(it) && it.pkg !in s.restricted }
            else -> s.apps
        }
        AppPicker(
            apps = list,
            onDismiss = { picker = Picker.NONE },
            onPick = { app ->
                when (picker) {
                    Picker.GAME -> vm.pickGame(app)
                    Picker.FREEZE -> vm.freeze(app.pkg)
                    Picker.RESTRICT -> vm.restrict(app.pkg)
                    Picker.NONE -> Unit
                }
                picker = Picker.NONE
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
private fun StatusCard(s: UiState, onRequest: () -> Unit, onRefresh: () -> Unit) = Panel {
    when (s.shizuku) {
        ShizukuShell.State.NOT_RUNNING -> {
            Text("Shizuku no está activo", color = Bad, fontWeight = FontWeight.Bold)
            Text(
                "Instala Shizuku y arráncalo (depuración inalámbrica o ADB). Guía en docs/SHIZUKU.md.",
                color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)
            )
            OutlinedButton(onClick = onRefresh) { Text("Reintentar") }
        }
        ShizukuShell.State.NO_PERMISSION -> {
            Text("Falta el permiso de Shizuku", color = Warn, fontWeight = FontWeight.Bold)
            Button(
                onClick = onRequest,
                modifier = Modifier.padding(top = 8.dp)
            ) { Text("Conceder permiso") }
        }
        ShizukuShell.State.READY -> {
            Text("Shizuku listo ✔", color = Accent, fontWeight = FontWeight.Bold)
            val c = s.caps
            if (c != null) {
                Text(
                    "Android ${androidName(c.sdk)} · Game Manager: ${if (c.gameManager) "sí" else "no (se omite)"}" +
                        " · Resolución: ${if (c.windowSize) "sí" else "no"}",
                    color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

private fun androidName(sdk: Int) = when {
    sdk >= 35 -> "15"
    sdk == 34 -> "14"
    sdk == 33 -> "13"
    sdk == 32 -> "12L"
    sdk == 31 -> "12"
    sdk == 30 -> "11"
    sdk == 29 -> "10"
    sdk == 28 -> "9"
    sdk == 27 -> "8.1"
    sdk == 26 -> "8.0"
    else -> "(API $sdk)"
}

@Composable
private fun MonitorCard(s: UiState) = Panel {
    val pct = if (s.ramTotalMb > 0) s.ramUsedMb.toFloat() / s.ramTotalMb else 0f
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("RAM", fontWeight = FontWeight.SemiBold)
        Text("${s.ramUsedMb} / ${s.ramTotalMb} MB", fontFamily = FontFamily.Monospace, fontSize = 13.sp)
    }
    LinearProgressIndicator(
        progress = { pct },
        color = if (pct > 0.85f) Bad else if (pct > 0.7f) Warn else Accent,
        trackColor = Bg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(8.dp)
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Temperatura (batería)", fontWeight = FontWeight.SemiBold)
        Text(
            "%.1f °C".format(s.tempC),
            fontFamily = FontFamily.Monospace, fontSize = 13.sp,
            color = if (s.tempC >= 42f) Bad else if (s.tempC >= 38f) Warn else Color.Unspecified
        )
    }
}

@Composable
private fun ProfilesCard(s: UiState, vm: BoosterViewModel) = Panel {
    Text("Perfiles", fontWeight = FontWeight.SemiBold)
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = vm::playProfile, enabled = s.busy == null,
            modifier = Modifier.weight(1f)
        ) { Text("🎮 Jugar") }
        OutlinedButton(
            onClick = vm::normalProfile, enabled = s.busy == null,
            modifier = Modifier.weight(1f)
        ) { Text("Normal") }
    }
    Text(
        "Jugar aplica todo lo compatible con tu teléfono. Normal lo deshace.",
        color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
    )
    TextButton(onClick = vm::restoreAll, enabled = s.busy == null) {
        Text("↩ Restaurar todo (deshace absolutamente todo)")
    }
}

@Composable
private fun TweakRow(
    t: Tweak, active: Set<String>, busy: Boolean, resScale: Float, vm: BoosterViewModel
) = Panel {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(t.title, fontWeight = FontWeight.SemiBold)
            Text(t.description, color = Muted, fontSize = 12.sp)
        }
        if (t.oneShot) {
            Button(
                onClick = { vm.runOnce(t) }, enabled = !busy,
                modifier = Modifier.padding(start = 12.dp)
            ) { Text("Ejecutar") }
        } else {
            Switch(
                checked = t.id in active,
                onCheckedChange = { vm.setTweak(t, it) },
                enabled = !busy,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
    if (t.id == "resolution") {
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (v in listOf(0.85f, 0.75f, 0.6f)) {
                val label = "${(v * 100).roundToInt()} %"
                if (kotlin.math.abs(resScale - v) < 0.01f) {
                    Button(onClick = {}, enabled = !busy) { Text(label) }
                } else {
                    OutlinedButton(onClick = { vm.setResScale(v) }, enabled = !busy) { Text(label) }
                }
            }
        }
        Text(
            "85 % suave · 75 % equilibrado · 60 % fuerte. Se pide confirmar y se revierte solo si no respondes.",
            color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun GameCard(s: UiState, vm: BoosterViewModel, onPick: () -> Unit) = Panel {
    val g = s.game
    if (g == null) {
        Text("Elige el juego que quieres optimizar y medir.", color = Muted, fontSize = 13.sp)
        OutlinedButton(onClick = onPick, modifier = Modifier.padding(top = 8.dp)) { Text("Elegir app") }
    } else {
        Text(g.label, fontWeight = FontWeight.Bold)
        Text(g.pkg, color = Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)

        Button(
            onClick = { vm.launchGame(g.pkg) }, enabled = s.busy == null,
            modifier = Modifier.padding(top = 10.dp)
        ) { Text("▶ Liberar RAM y abrir") }

        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.caps?.packageCompile == true) {
                OutlinedButton(onClick = { vm.compile(g.pkg) }, enabled = s.busy == null) { Text("Compilar") }
            }
            if (s.caps?.gameManager == true) {
                OutlinedButton(onClick = { vm.gameMode(g.pkg) }, enabled = s.busy == null) { Text("Modo rend.") }
                if (g.pkg in s.tuned) {
                    OutlinedButton(onClick = { vm.gameReset(g.pkg) }, enabled = s.busy == null) { Text("Restaurar") }
                }
            }
        }
        if (s.caps?.gameManager != true) {
            Text(
                "Tu teléfono no tiene Game Manager: solo se ofrece la compilación.",
                color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
            )
        }

        Text("Medidor de fps", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
        Text(
            "Pulsa Medir, abre el juego y juega 60 s. Repite con y sin ajustes para comparar.",
            color = Muted, fontSize = 12.sp
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.startMeasure(g.pkg) }, enabled = s.busy == null) { Text("Medir 60 s") }
            OutlinedButton(onClick = vm::showMeasure, enabled = s.busy == null) { Text("Ver resultado") }
        }
        s.perfNote?.let {
            Text(it, color = Warn, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
        for (line in s.perfResults.take(4)) {
            Text(
                line, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        TextButton(onClick = onPick) { Text("Cambiar app") }
    }
}

@Composable
private fun RestrictCard(s: UiState, vm: BoosterViewModel, onPick: () -> Unit) = Panel {
    Text(
        "La app sigue instalada y se abre normal, pero deja de correr y despertarse en segundo plano. Es la forma más segura de ahorrar RAM.",
        color = Muted, fontSize = 12.sp
    )
    OutlinedButton(onClick = onPick, enabled = s.busy == null, modifier = Modifier.padding(top = 8.dp)) {
        Text("Restringir una app")
    }
    for (pkg in s.restricted.sorted()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(pkg, Modifier.weight(1f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            TextButton(onClick = { vm.allow(pkg) }, enabled = s.busy == null) { Text("Permitir") }
        }
    }
}

@Composable
private fun FreezeCard(s: UiState, vm: BoosterViewModel, onPick: () -> Unit) = Panel {
    Text(
        "Congelar desactiva una app sin desinstalarla: no gasta RAM ni batería. Se puede reactivar.",
        color = Muted, fontSize = 12.sp
    )
    OutlinedButton(onClick = onPick, enabled = s.busy == null, modifier = Modifier.padding(top = 8.dp)) {
        Text("Congelar una app")
    }
    for (pkg in s.frozen.sorted()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(pkg, Modifier.weight(1f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            TextButton(onClick = { vm.unfreeze(pkg) }, enabled = s.busy == null) { Text("Reactivar") }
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
        title = { Text("Elegir app") },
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
