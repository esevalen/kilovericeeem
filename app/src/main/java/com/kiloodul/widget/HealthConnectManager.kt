package com.kiloodul.widget

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

class HealthConnectManager(private val context: Context) {

    val permissions = setOf(
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class)
    )

    fun isAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    private fun getClient(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun hasAllPermissions(): Boolean {
        if (!isAvailable()) return false
        val granted = getClient().permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    /**
     * Samsung Health'ten Health Connect'e aktarılan son kilo kaydını (kg) okur.
     */
    suspend fun readLatestWeightKg(): Double? {
        if (!hasAllPermissions()) return null
        val now = Instant.now()
        val oneYearAgo = now.minus(365, ChronoUnit.DAYS)

        val request = ReadRecordsRequest(
            recordType = WeightRecord::class,
            timeRangeFilter = TimeRangeFilter.between(oneYearAgo, now)
        )
        val response = getClient().readRecords(request)
        val latestRecord = response.records.maxByOrNull { it.time }
        return latestRecord?.weight?.inKilograms
    }

    /**
     * Uygulama içinden girilen kiloyu Health Connect'e yazar (Samsung Health ile eşitlenir).
     */
    suspend fun writeWeightKg(weightKg: Double): Boolean {
        if (!hasAllPermissions()) return false
        val now = Instant.now()
        val record = WeightRecord(
            time = now,
            zoneOffset = ZoneOffset.systemDefault().rules.getOffset(now),
            weight = Mass.kilograms(weightKg),
            metadata = Metadata.manualEntry()
        )
        getClient().insertRecords(listOf(record))
        return true
    }
}
