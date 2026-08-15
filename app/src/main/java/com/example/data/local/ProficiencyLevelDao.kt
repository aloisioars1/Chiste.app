package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ProficiencyLevel
import kotlinx.coroutines.flow.Flow

@Dao
interface ProficiencyLevelDao {
    @Query("SELECT * FROM proficiency_levels ORDER BY code ASC")
    fun getAllLevels(): Flow<List<ProficiencyLevel>>

    @Query("SELECT * FROM proficiency_levels WHERE code = :code LIMIT 1")
    suspend fun getLevelByCode(code: String): ProficiencyLevel?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLevels(levels: List<ProficiencyLevel>)

    @Query("UPDATE proficiency_levels SET isRecommended = (code = :recommendedCode)")
    suspend fun setRecommendedLevel(recommendedCode: String)
}
