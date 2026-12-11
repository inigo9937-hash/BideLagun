package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "purple_points")
data class PurplePointEntity(
    @PrimaryKey val code: String,
    val name: String,
    val zoneType: String, // "punto_morado" | "comercio_seguro" | "ruta_iluminada"
    val location: String,
    val distanceMeters: Int,
    val is24h: Boolean,
    val statusLabel: String,
    val ambientDb: Int
)

@Entity(tableName = "bidelagun_evidence")
data class BideLagunEvidenceEntity(
    @PrimaryKey val id: String,
    val timestampUtc: String,
    val coords: String,
    val triggerSource: String,
    val audioPeakDb: Int,
    val sha256Hash: String,
    val cipherAlg: String
)
