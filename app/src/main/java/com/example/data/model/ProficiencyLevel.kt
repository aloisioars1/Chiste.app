package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "proficiency_levels")
data class ProficiencyLevel(
    @PrimaryKey
    val code: String, // "A1", "A2", "B1", "B2", "C1", "C2"
    val title: String,
    val description: String,
    val isRecommended: Boolean = false,
    val minWordsCount: Int = 0
)
