package com.example.data.repository

import com.example.core.security.SecurityEngine
import com.example.data.db.BideLagunDao
import com.example.data.db.BideLagunEvidenceEntity
import com.example.data.db.DatabaseSeed
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class BideLagunRepository(private val dao: BideLagunDao) {
    val purplePoints = dao.observePurplePoints()
    val evidencePackets = dao.observeEvidence()

    suspend fun initSeed() {
        DatabaseSeed.ensureSeeded(dao)
    }

    private fun nowUtcStamp(): String =
        LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("HH:mm:ss 'UTC'"))

    suspend fun addEvidencePacket(lat: Double, lng: Double, reason: String, audioDb: Int) {
        val utc = nowUtcStamp()
        val coords = String.format(Locale.US, "%.5f, %.5f", lat, lng)
        val seal = SecurityEngine.custodySeal(utc, coords, reason, audioDb)
        val hash = SecurityEngine.sha256Hex("$utc|$coords|$reason|$audioDb|${UUID.randomUUID()}")
        dao.insertEvidence(
            BideLagunEvidenceEntity(
                id = "ev-${UUID.randomUUID().toString().take(8)}",
                timestampUtc = utc,
                coords = coords,
                triggerSource = reason.take(110),
                audioPeakDb = audioDb,
                sha256Hash = hash,
                cipherAlg = "AES-256-GCM · $seal"
            )
        )
    }

    suspend fun clearEvidence() {
        dao.clearEvidence()
    }
}
