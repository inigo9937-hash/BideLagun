package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.PurplePointEntity
import com.example.ui.components.SafetyHeroBanner
import com.example.ui.theme.BrandColors
import com.example.ui.viewmodel.SafeRouteState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafeRouteScreen(
    safeRoute: SafeRouteState,
    purplePoints: List<PurplePointEntity>,
    onStartRoute: (String, Int) -> Unit,
    onConfirmArrivedHome: () -> Unit,
    onSimulateRouteExpired: () -> Unit,
    onRequestPointEscort: (PurplePointEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var destinationInput by remember { mutableStateOf(safeRoute.destination) }
    var selectedMinutes by remember { mutableIntStateOf(15) }

    val minsLeft = safeRoute.secondsRemaining / 60
    val secsLeft = safeRoute.secondsRemaining % 60
    val formattedCountdown = String.format(java.util.Locale.US, "%02d:%02d", minsLeft, secsLeft)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SafetyHeroBanner(
                badge = "RUTA SEGURA · LLEGO A CASA",
                title = "Acompañamiento y Puntos Morados",
                subtitle = "Activa una cuenta atrás para tu trayecto nocturno. Si vence sin confirmar llegada, se dispara SOS automático.",
                gradientStart = BrandColors.Slate900,
                gradientEnd = BrandColors.PurpleSafetyDark,
                privacyPill = "GPS Bajo Demanda"
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (safeRoute.active) BrandColors.PurpleSafetySoft else Color.White
                ),
                border = BorderStroke(
                    1.dp,
                    if (safeRoute.active) BrandColors.PurpleSafety else BrandColors.BorderLight
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = BrandColors.PurpleSafety)
                        Spacer(Modifier.width(8.dp))
                        Text("Temporizador \"Llego a Casa\"", style = MaterialTheme.typography.titleMedium)
                    }

                    if (safeRoute.active) {
                        Text(
                            text = "Trayecto activo: ${safeRoute.destination}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.PurpleSafetyDark
                        )
                        Text(
                            text = formattedCountdown,
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrandColors.PurpleSafetyDark
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onConfirmArrivedHome,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.TealSafe),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("confirm_arrived_home_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Confirmar llegada")
                                Spacer(Modifier.width(6.dp))
                                Text("Ya estoy en casa")
                            }
                            OutlinedButton(
                                onClick = onSimulateRouteExpired,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("simulate_route_expired_button")
                            ) {
                                Text("Simular Vencimiento")
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = destinationInput,
                            onValueChange = { destinationInput = it },
                            label = { Text("Destino o tramo nocturno") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("route_destination_input")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 15, 30, 45).forEach { mins ->
                                FilterChip(
                                    selected = selectedMinutes == mins,
                                    onClick = { selectedMinutes = mins },
                                    label = { Text("$mins min") }
                                )
                            }
                        }
                        Button(
                            onClick = { onStartRoute(destinationInput, selectedMinutes) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.PurpleSafety),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_safe_route_button")
                        ) {
                            Text("Iniciar Trayecto Seguro ($selectedMinutes min)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Puntos Morados y Comercios Seguros Cercanos",
                style = MaterialTheme.typography.titleMedium,
                color = BrandColors.Slate900
            )
        }

        items(purplePoints, key = { it.code }) { point ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandColors.BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = BrandColors.PurpleSafety)
                            Spacer(Modifier.width(6.dp))
                            Text(point.name, style = MaterialTheme.typography.titleMedium)
                        }
                        Surface(color = BrandColors.PurpleSafetySoft, shape = RoundedCornerShape(99.dp)) {
                            Text(
                                text = "${point.distanceMeters} m",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandColors.PurpleSafetyDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text("${point.location} · ${point.statusLabel}", style = MaterialTheme.typography.bodyMedium, color = BrandColors.Slate600)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (point.is24h) "Disponible 24h · ${point.ambientDb} dB" else "Turno nocturno · ${point.ambientDb} dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandColors.TealSafeDark
                        )
                        OutlinedButton(
                            onClick = { onRequestPointEscort(point) },
                            modifier = Modifier.height(48.dp).testTag("escort_${point.code}")
                        ) {
                            Text("Pedir Acompañamiento")
                        }
                    }
                }
            }
        }
    }
}
