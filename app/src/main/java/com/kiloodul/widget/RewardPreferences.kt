package com.kiloodul.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RewardMilestone(
    val targetLostKg: Double,
    val title: String
)

data class WidgetStateData(
    val startWeightKg: Double,
    val currentWeightKg: Double,
    val rewards: List<RewardMilestone>
) {
    val lostKg: Double
        get() = (startWeightKg - currentWeightKg).coerceAtLeast(0.0)

    val unlockedRewards: List<RewardMilestone>
        get() = rewards.filter { lostKg >= it.targetLostKg }.sortedBy { it.targetLostKg }

    val nextReward: RewardMilestone?
        get() = rewards.filter { lostKg < it.targetLostKg }.minByOrNull { it.targetLostKg }
}

object RewardPreferences {
    private const val PREF_NAME = "kilo_odul_prefs"
    private const val KEY_START_WEIGHT = "start_weight_kg"
    private const val KEY_CURRENT_WEIGHT = "current_weight_kg"
    private const val KEY_REWARDS_JSON = "rewards_json"

    private val defaultRewards = listOf(
        RewardMilestone(2.0, "Favori kahve"),
        RewardMilestone(5.0, "Yeni spor ayakkabı"),
        RewardMilestone(10.0, "Hafta sonu kaçamağı")
    )

    fun load(context: Context): WidgetStateData {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val start = prefs.getFloat(KEY_START_WEIGHT, 85.0f).toDouble()
        val current = prefs.getFloat(KEY_CURRENT_WEIGHT, start.toFloat()).toDouble()
        val rewardsJson = prefs.getString(KEY_REWARDS_JSON, null)

        val rewards = if (rewardsJson.isNullOrBlank()) {
            defaultRewards
        } else {
            parseRewards(rewardsJson)
        }
        return WidgetStateData(start, current, rewards)
    }

    fun saveStartWeight(context: Context, startKg: Double) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_START_WEIGHT, startKg.toFloat())
            .apply()
    }

    fun saveCurrentWeight(context: Context, currentKg: Double) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_CURRENT_WEIGHT, currentKg.toFloat())
            .apply()
    }

    fun saveRewards(context: Context, rewards: List<RewardMilestone>) {
        val array = JSONArray()
        rewards.sortedBy { it.targetLostKg }.forEach { reward ->
            val obj = JSONObject()
            obj.put("targetLostKg", reward.targetLostKg)
            obj.put("title", reward.title)
            array.put(obj)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REWARDS_JSON, array.toString())
            .apply()
    }

    private fun parseRewards(json: String): List<RewardMilestone> {
        val list = mutableListOf<RewardMilestone>()
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                RewardMilestone(
                    targetLostKg = obj.getDouble("targetLostKg"),
                    title = obj.getString("title")
                )
            )
        }
        return list.sortedBy { it.targetLostKg }
    }
}
