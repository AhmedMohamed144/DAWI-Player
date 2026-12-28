package com.dawi.player.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "eq_profiles")
data class EqProfileEntity(
    @PrimaryKey val deviceKey: String,
    val label: String,
    val bandsCsv: String,
    val bassBoost: Int,
    val virtualizer: Int,
    val reverbPreset: Int,
    val volumeBoostPct: Int,
    val updatedAt: Long,
)
