package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BideLagunDao {
    @Query("SELECT * FROM purple_points ORDER BY distanceMeters ASC")
    fun observePurplePoints(): Flow<List<PurplePointEntity>>

    @Query("SELECT * FROM bidelagun_evidence ORDER BY timestampUtc DESC LIMIT 40")
    fun observeEvidence(): Flow<List<BideLagunEvidenceEntity>>

    @Query("SELECT COUNT(*) FROM purple_points")
    suspend fun getPurplePointCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurplePoints(items: List<PurplePointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvidence(item: BideLagunEvidenceEntity)

    @Query("DELETE FROM bidelagun_evidence")
    suspend fun clearEvidence()
}
