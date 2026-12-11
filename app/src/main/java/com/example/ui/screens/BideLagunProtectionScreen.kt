package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.audio.AcousticTelemetryState
import com.example.core.audio.AudioInputMode
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.SafetyHeroBanner
import com.example.ui.theme.BrandColors
import com.example.ui.viewmodel.BideLagunStatus
import com.example.ui.viewmodel.BideLagunUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BideLagunProtectionScreen(
    state: BideLagunUiState,
    acoustic: AcousticTelemetryState,
    evidenceCount: Int,
    onTriggerSos: (String, Boolean) -> Unit,
    onToggleStealth: () -> Unit,
    onStartFakeCall: () -> Unit,
    onStopFakeCall: () -> Unit,
    onSubmitPin: (String) -> String,
    onDispatchTeam: (String) -> Unit,
    onSwitchAcousticMode: (AudioInputMode, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSwitchAcousticMode(AudioInputMode.LOCAL_MIC, granted)
    }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinFeedback by remember { mutableStateOf<String?>(null) }

    if (state.stealthMode) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(BrandColors.Slate950)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Notas Rápidas · Modo Oscuro",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandColors.Slate400
                    )
                    Text(
                        text = "Lista de compra y recordatorios:\n• Revisar horario metro\n• Llamar mañana 09:30\n• Comprar pilas",
                        style = MaterialTheme.typography.bodyLarge,
                        color = BrandColors.Slate600
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Canal E2EE activo en segundo plano ($evidenceCount sellos SHA-256)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4C1D95)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onToggleStealth,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exit_stealth_button")
                        ) {
                            Text("Salir de Sigilo", color = BrandColors.Slate400)
                        }
                        Button(
                            onClick = { showPinDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.Slate800),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stealth_pin_button")
                        ) {
                            Text("Introducir PIN")
                        }
                    }
                }
            }
        }
    } else {
        val isEmergency = state.status != BideLagunStatus.IDLE
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SafetyHeroBanner(
                    badge = "BIDELAGUN® · PUNTOS MORADOS",
                    title = "Protección Nocturna y Respuesta 112",
                    subtitle = "SOS en 1 toque, Modo Sigilo, Safe Word, Llamada Falsa y custodia forense SHA-256 sin grabación de voz.",
                    gradientStart = BrandColors.PurpleSafetyDark,
                    gradientEnd = BrandColors.PurpleSafety,
                    privacyPill = "E2EE AES-256-GCM"
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isEmergency) Color(0xFF2E1065) else Color.White
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        if (isEmergency) BrandColors.PurpleSafety else BrandColors.BorderLight
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (state.status) {
                                    BideLagunStatus.IDLE -> "Estado: Vigilancia Preventiva Lista"
                                    BideLagunStatus.ALERT_ACTIVE -> "EMERGENCIA ACTIVA · PUNTO MORADO"
                                    BideLagunStatus.COERCION_SILENT -> "COACCIÓN SILENCIOSA (PIN 9999)"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isEmergency) Color(0xFFE9D5FF) else BrandColors.Slate900,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = if (isEmergency) BrandColors.SemRojoBd else BrandColors.SemVerdeBg,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = if (isEmergency) "EN VIVO" else "SEGURO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEmergency) Color.White else BrandColors.SemVerdeTx,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (isEmergency) {
                            Text(
                                text = "Motivo: ${state.triggerReason}\nUbicación: ${state.headingLabel} (${state.lat}, ${state.lng})\nContacto notificado: ${state.trustedContact}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFDDD6FE)
                            )
                            if (state.teamDispatched) {
                                Surface(
                                    color = BrandColors.TealSafeDark,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Unidad despachada: ${state.dispatchedUnit} · ETA ${state.etaSeconds}s",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onTriggerSos("SOS 1 Toque · Punto Morado", false) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.SemRojoBd),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("bidelagun_sos_button")
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = "Activar SOS")
                                Spacer(Modifier.width(6.dp))
                                Text("SOS 1 Toque", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    if (isEmergency) onToggleStealth()
                                    else onTriggerSos("SOS Silencioso Modo Sigilo", true)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.PurpleSafety),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("bidelagun_stealth_button")
                            ) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = "Modo Sigilo")
                                Spacer(Modifier.width(6.dp))
                                Text("Modo Sigilo")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onTriggerSos("Safe Word Detectada: \"${state.safeWord}\"", false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bidelagun_safeword_button")
                            ) {
                                Icon(
                                    Icons.Default.RecordVoiceOver,
                                    contentDescription = "Palabra clave segura",
                                    tint = if (isEmergency) Color.White else BrandColors.PurpleSafety
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Safe Word",
                                    color = if (isEmergency) Color.White else BrandColors.PurpleSafety
                                )
                            }
                            OutlinedButton(
                                onClick = onStartFakeCall,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("bidelagun_fakecall_button")
                            ) {
                                Icon(
                                    Icons.Default.Call,
                                    contentDescription = "Llamada falsa",
                                    tint = if (isEmergency) Color.White else BrandColors.TealSafe
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Llamada Falsa",
                                    color = if (isEmergency) Color.White else BrandColors.TealSafe
                                )
                            }
                        }

                        if (isEmergency) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onDispatchTeam("Equipo Punto Morado + Patrulla Municipal") },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.TealSafe),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dispatch_purple_team_button")
                                ) {
                                    Text("Despachar Equipo")
                                }
                                OutlinedButton(
                                    onClick = { showPinDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_pin_dialog_button")
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = "PIN Seguridad", tint = Color.White)
                                    Spacer(Modifier.width(4.dp))
                                    Text("PIN (1234 / 9999)", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricTile(
                        label = "Audio Ambiente",
                        value = "${acoustic.currentDb.toInt()} dB",
                        caption = if (acoustic.screamSurgeDetected) "Pico de estrés detectado" else "0% grabado (solo RAM)",
                        accentColor = if (acoustic.screamSurgeDetected) BrandColors.SemRojoBd else BrandColors.Slate900,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricTile(
                        label = "Paquetes SHA-256",
                        value = "$evidenceCount",
                        caption = "Custodia forense E2EE",
                        accentColor = BrandColors.PurpleSafety,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Detector Acústico Ambiental (RAM Local · 0 Bytes)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = acoustic.micStatusNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandColors.Slate600
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                AudioInputMode.SIMULATOR_CALM,
                                AudioInputMode.SIMULATOR_HOSTILE,
                                AudioInputMode.LOCAL_MIC
                            ).forEach { mode ->
                                FilterChip(
                                    selected = acoustic.inputMode == mode,
                                    onClick = {
                                        if (mode == AudioInputMode.LOCAL_MIC) {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) onSwitchAcousticMode(mode, true)
                                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            onSwitchAcousticMode(mode, false)
                                        }
                                    },
                                    leadingIcon = if (mode == AudioInputMode.LOCAL_MIC) {
                                        { Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.fakeCallActive) {
        AlertDialog(
            onDismissRequest = onStopFakeCall,
            containerColor = BrandColors.Slate900,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(BrandColors.SemVerdeBd)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "Llamada entrante", tint = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Llamada Entrante · Casa", color = Color.White, textAlign = TextAlign.Center)
                }
            },
            text = {
                Text(
                    "\"Hola, ya estoy bajando al portal a buscarte, no cuelgues que llego en 1 minuto...\" (${state.fakeCallSeconds}s)\n\nSirve para disuadir situaciones de acoso en calle o transporte.",
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = onStopFakeCall,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandColors.SemRojoBd),
                    modifier = Modifier.testTag("end_fakecall_button")
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "Colgar")
                    Spacer(Modifier.width(6.dp))
                    Text("Colgar")
                }
            }
        )
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showPinDialog = false
                pinFeedback = null
            },
            title = { Text("Verificar PIN BideLagun") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "PIN 1234: Cancela falsa alarma y purga metadatos RGPD.\nPIN 9999 (Coacción): Simula cierre pero escala alerta silenciosa.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("Código PIN (1234 o 9999)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pin_input_field")
                    )
                    if (pinFeedback != null) {
                        Text(pinFeedback!!, style = MaterialTheme.typography.labelLarge, color = BrandColors.PurpleSafety)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pinFeedback = onSubmitPin(pinInput)
                        pinInput = ""
                        if (pinFeedback?.contains("destruida") == true || pinFeedback?.contains("Coacción") == true) {
                            showPinDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_pin_button")
                ) {
                    Text("Confirmar PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}
