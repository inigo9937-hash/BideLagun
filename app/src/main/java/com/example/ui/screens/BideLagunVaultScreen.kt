package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.BideLagunEvidenceEntity
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.SafetyHeroBanner
import com.example.ui.theme.BrandColors
import com.example.ui.viewmodel.BideLagunUiState

@Composable
fun BideLagunVaultScreen(
    state: BideLagunUiState,
    evidenceList: List<BideLagunEvidenceEntity>,
    onUpdateSettings: (String, String) -> Unit,
    onPurgeEvidence: () -> Unit,
    modifier: Modifier = Modifier
) {
    var safeWordInput by remember(state.safeWord) { mutableStateOf(state.safeWord) }
    var contactInput by remember(state.trustedContact) { mutableStateOf(state.trustedContact) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SafetyHeroBanner(
                badge = "BÓVEDA E2EE · CUSTODIA RGPD",
                title = "Cadena de Custodia SHA-256",
                subtitle = "Sellado criptográfico local de alertas SOS, Safe Word y PIN de Coacción 9999. Autodestrucción inmediata con PIN 1234.",
                gradientStart = BrandColors.Slate950,
                gradientEnd = BrandColors.Slate800,
                privacyPill = "LO 10/2022 · RGPD"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricTile(
                    label = "Sellos Forenses",
                    value = "${evidenceList.size}",
                    caption = "Hash SHA-256 activo",
                    accentColor = BrandColors.PurpleSafety,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricTile(
                    label = "Retención Legal",
                    value = "30-90d",
                    caption = "Purga auto sin denuncia",
                    accentColor = BrandColors.TealSafe,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BrandColors.BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Configuración de Palabra Clave y Contacto", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = safeWordInput,
                        onValueChange = { safeWordInput = it },
                        label = { Text("Safe Word de activación silenciosa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_safeword_input")
                    )
                    OutlinedTextField(
                        value = contactInput,
                        onValueChange = { contactInput = it },
                        label = { Text("Contacto de confianza / Red 112") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_contact_input")
                    )
                    Button(
                        onClick = { onUpdateSettings(safeWordInput, contactInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandColors.PurpleSafety),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_safety_settings_button")
                    ) {
                        Text("Guardar Preferencias")
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Paquetes E2EE Custodiados", style = MaterialTheme.typography.titleMedium)
                if (evidenceList.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onPurgeEvidence,
                        modifier = Modifier.height(48.dp).testTag("purge_evidence_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Purgar bóveda")
                        Spacer(Modifier.width(4.dp))
                        Text("Purgar RGPD")
                    }
                }
            }
        }

        if (evidenceList.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = "Bóveda limpia", tint = BrandColors.TealSafe)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Sin evidencias activas. Cuando actives un SOS o venza un Trayecto Seguro, se generará un paquete SHA-256 cifrado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandColors.Slate600
                        )
                    }
                }
            }
        } else {
            items(evidenceList, key = { it.id }) { ev ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BrandColors.PurpleSafetySoft)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(ev.triggerSource, style = MaterialTheme.typography.labelLarge, color = BrandColors.PurpleSafetyDark, modifier = Modifier.weight(1f))
                            Text(ev.timestampUtc, style = MaterialTheme.typography.labelSmall, color = BrandColors.Slate600)
                        }
                        Text("GPS: ${ev.coords} · ${ev.audioPeakDb} dB · ${ev.cipherAlg}", style = MaterialTheme.typography.bodyMedium)
                        Text("SHA-256: ${ev.sha256Hash.take(40)}...", style = MaterialTheme.typography.labelSmall, color = BrandColors.Slate600)
                    }
                }
            }
        }
    }
}
