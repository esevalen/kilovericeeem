package com.kiloodul.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.util.Locale

class WeightRewardWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val hcManager = HealthConnectManager(context)
        val latestFromHealthConnect = runCatching { hcManager.readLatestWeightKg() }.getOrNull()
        if (latestFromHealthConnect != null) {
            RewardPreferences.saveCurrentWeight(context, latestFromHealthConnect)
        }

        val state = RewardPreferences.load(context)

        provideContent {
            WidgetContent(state)
        }
    }
}

@Composable
private fun WidgetContent(state: WidgetStateData) {
    val bgColor = ColorProvider(Color(0xFF14181F))
    val cardColor = ColorProvider(Color(0xFF1E2530))
    val accentColor = ColorProvider(Color(0xFF34D399))
    val textPrimary = ColorProvider(Color(0xFFF8FAFC))
    val textSecondary = ColorProvider(Color(0xFF94A3B8))

    val currentText = String.format(Locale("tr", "TR"), "%.1f kg", state.currentWeightKg)
    val lostText = String.format(Locale("tr", "TR"), "-%.1f kg", state.lostKg)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Kilo & Ödüllerim",
                    style = TextStyle(color = textSecondary, fontSize = 11.sp)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = currentText,
                        style = TextStyle(
                            color = textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = lostText,
                        style = TextStyle(
                            color = accentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Text(
                text = "↻",
                style = TextStyle(color = textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier
                    .background(cardColor)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clickable(actionRunCallback<RefreshWeightAction>())
            )

            Spacer(modifier = GlanceModifier.width(6.dp))

            Text(
                text = "+ Gir",
                style = TextStyle(color = ColorProvider(Color(0xFF06281E)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier
                    .background(accentColor)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clickable(actionStartActivity<MainActivity>())
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        val unlockedCount = state.unlockedRewards.size
        val lastUnlocked = state.unlockedRewards.lastOrNull()
        val unlockedLabel = if (lastUnlocked != null) {
            "✓ Kazanılan ($unlockedCount): ${lastUnlocked.title}"
        } else {
            "Henüz ödül açılmadı — ilk hedefe odaklan!"
        }

        Text(
            text = unlockedLabel,
            style = TextStyle(color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        )

        Spacer(modifier = GlanceModifier.height(4.dp))

        val next = state.nextReward
        val nextLabel = if (next != null) {
            val remaining = (next.targetLostKg - state.lostKg).coerceAtLeast(0.0)
            String.format(
                Locale("tr", "TR"),
                "🎯 Sıradaki: %s (%.1f kg kaldı)",
                next.title,
                remaining
            )
        } else {
            "🏆 Tüm ödül hedeflerini tamamladın!"
        }

        Text(
            text = nextLabel,
            style = TextStyle(color = textPrimary, fontSize = 12.sp)
        )
    }
}

class RefreshWeightAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WeightRewardWidget().updateAll(context)
    }
}

class WeightRewardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeightRewardWidget()
}
