package com.kiloodul.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                KiloOdulScreen()
            }
        }
    }
}

@Composable
fun KiloOdulScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hcManager = remember { HealthConnectManager(context) }

    var state by remember { mutableStateOf(RewardPreferences.load(context)) }
    var startInput by remember { mutableStateOf(state.startWeightKg.toString()) }
    var newWeightInput by remember { mutableStateOf(state.currentWeightKg.toString()) }
    var rewardKgInput by remember { mutableStateOf("") }
    var rewardTitleInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        statusMessage = if (granted.containsAll(hcManager.permissions)) {
            "Health Connect izni verildi! Samsung Health verileri eşitlenebilir."
        } else {
            "Health Connect izni eksik."
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Kilo & Ödül Widget Ayarları", style = MaterialTheme.typography.headlineSmall)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { permissionLauncher.launch(hcManager.permissions) }) {
                    Text("Health Connect İzni")
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        val latest = hcManager.readLatestWeightKg()
                        if (latest != null) {
                            RewardPreferences.saveCurrentWeight(context, latest)
                            state = RewardPreferences.load(context)
                            newWeightInput = latest.toString()
                            WeightRewardWidget().updateAll(context)
                            statusMessage = "Samsung Health'ten çekildi: $latest kg"
                        } else {
                            statusMessage = "Health Connect'te kilo kaydı bulunamadı veya izin yok."
                        }
                    }
                }) {
                    Text("Samsung Health'ten Çek")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = startInput,
                    onValueChange = { startInput = it },
                    label = { Text("Başlangıç (kg)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newWeightInput,
                    onValueChange = { newWeightInput = it },
                    label = { Text("Güncel Kilo (kg)") },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val startVal = startInput.replace(",", ".").toDoubleOrNull()
                    val currentVal = newWeightInput.replace(",", ".").toDoubleOrNull()
                    if (startVal != null && currentVal != null) {
                        RewardPreferences.saveStartWeight(context, startVal)
                        RewardPreferences.saveCurrentWeight(context, currentVal)
                        state = RewardPreferences.load(context)
                        scope.launch {
                            runCatching { hcManager.writeWeightKg(currentVal) }
                            WeightRewardWidget().updateAll(context)
                            statusMessage = "Kaydedildi ($currentVal kg) ve widget güncellendi!"
                        }
                    } else {
                        statusMessage = "Lütfen geçerli kilo değerleri girin."
                    }
                }
            ) {
                Text("Kiloyu Kaydet & Widget'ı Güncelle")
            }

            if (statusMessage.isNotBlank()) {
                Text(statusMessage, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Ödül Hedeflerim", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = rewardKgInput,
                    onValueChange = { rewardKgInput = it },
                    label = { Text("Verilecek kg") },
                    modifier = Modifier.weight(0.35f)
                )
                OutlinedTextField(
                    value = rewardTitleInput,
                    onValueChange = { rewardTitleInput = it },
                    label = { Text("Ödül adı") },
                    modifier = Modifier.weight(0.65f)
                )
            }

            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val kg = rewardKgInput.replace(",", ".").toDoubleOrNull()
                    if (kg != null && rewardTitleInput.isNotBlank()) {
                        val updated = state.rewards + RewardMilestone(kg, rewardTitleInput.trim())
                        RewardPreferences.saveRewards(context, updated)
                        state = RewardPreferences.load(context)
                        rewardKgInput = ""
                        rewardTitleInput = ""
                        scope.launch { WeightRewardWidget().updateAll(context) }
                    }
                }
            ) {
                Text("+ Yeni Ödül Ekle")
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.rewards) { reward ->
                    val unlocked = state.lostKg >= reward.targetLostKg
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (unlocked) "✓" else "🔒"} ${reward.targetLostKg} kg — ${reward.title}"
                            )
                            TextButton(onClick = {
                                val updated = state.rewards.filterNot { it == reward }
                                RewardPreferences.saveRewards(context, updated)
                                state = RewardPreferences.load(context)
                                scope.launch { WeightRewardWidget().updateAll(context) }
                            }) {
                                Text("Sil")
                            }
                        }
                    }
                }
            }
        }
    }
}
