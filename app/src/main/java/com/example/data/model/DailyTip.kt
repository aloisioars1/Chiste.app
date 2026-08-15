package com.example.data.model

data class DailyTip(
    val date: String,
    val greekPhrase: String,
    val transliteration: String,
    val translation: String,
    val explanation: String,
    val category: String = "Gramática & Expressão"
)
