package com.example.data.model

data class DictionaryEntry(
    val term: String,
    val transliteration: String,
    val partOfSpeech: String,
    val gender: String, // Masculino (ο), Feminino (η), Neutro (το), Invariável
    val definitionPt: String,
    val greekExample: String,
    val portugueseExample: String,
    val etymology: String = "",
    val synonyms: List<String> = emptyList(),
    val grammarNotes: String = ""
)
