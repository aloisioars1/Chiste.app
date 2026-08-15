package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DefaultDeck
import com.example.data.model.ChatMessage
import com.example.data.model.Flashcard
import com.example.data.remote.GeminiService
import com.example.util.TextToSpeechHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChisteViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val flashcardDao = database.flashcardDao()
    private val chatMessageDao = database.chatMessageDao()
    private val proficiencyLevelDao = database.proficiencyLevelDao()
    private val geminiService = GeminiService()

    val proficiencyLevels: StateFlow<List<com.example.data.model.ProficiencyLevel>> = proficiencyLevelDao.getAllLevels().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun applyRecommendedLevel(levelCode: String) {
        viewModelScope.launch {
            proficiencyLevelDao.setRecommendedLevel(levelCode.uppercase())
            setFilterLevel(levelCode.uppercase())
            setGeneratorLevel(levelCode.uppercase())
            showToast("🎯 Nível ${levelCode.uppercase()} definido como seu nível recomendado!")
        }
    }

    private val prefs = application.getSharedPreferences("chiste_prefs", Context.MODE_PRIVATE)

    var ttsHelper: TextToSpeechHelper? = null
        private set

    // Dark Mode Theme State
    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode_enabled", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleDarkMode() {
        val newMode = !_isDarkMode.value
        _isDarkMode.value = newMode
        prefs.edit().putBoolean("dark_mode_enabled", newMode).apply()
    }

    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        prefs.edit().putBoolean("dark_mode_enabled", enabled).apply()
    }

    // Daily Tip State
    private val _dailyTip = MutableStateFlow<com.example.data.model.DailyTip?>(null)
    val dailyTip: StateFlow<com.example.data.model.DailyTip?> = _dailyTip.asStateFlow()

    private val _isLoadingDailyTip = MutableStateFlow(false)
    val isLoadingDailyTip: StateFlow<Boolean> = _isLoadingDailyTip.asStateFlow()

    // Level Stats Screen Navigation
    private val _showLevelStatsScreen = MutableStateFlow(false)
    val showLevelStatsScreen: StateFlow<Boolean> = _showLevelStatsScreen.asStateFlow()

    fun setShowLevelStatsScreen(show: Boolean) {
        _showLevelStatsScreen.value = show
    }

    // Flashcard Deck State
    val allCards: StateFlow<List<Flashcard>> = flashcardDao.getAllCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _filterLevel = MutableStateFlow("TODOS")
    val filterLevel: StateFlow<String> = _filterLevel.asStateFlow()

    private val _selectedCategory = MutableStateFlow("TODOS")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
        _currentIndex.value = 0
        _isFlipped.value = false
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _currentIndex.value = 0
        _isFlipped.value = false
    }

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isFlipped = MutableStateFlow(false)
    val isFlipped: StateFlow<Boolean> = _isFlipped.asStateFlow()

    private val _streakCount = MutableStateFlow(1)
    val streakCount: StateFlow<Int> = _streakCount.asStateFlow()

    // Filtered Cards according to filterLevel, selectedCategory and searchQuery
    val filteredCards: StateFlow<List<Flashcard>> = combine(
        allCards,
        _filterLevel,
        _selectedCategory,
        _searchQuery
    ) { cards, level, cat, query ->
        var list = if (level == "TODOS") cards else cards.filter { it.level.equals(level, ignoreCase = true) }

        if (cat != "TODOS") {
            list = list.filter { card ->
                when (cat) {
                    "Verbos" -> card.type.contains("verbo", ignoreCase = true) || card.type.contains("verb", ignoreCase = true)
                    "Substantivos" -> card.type.contains("substantivo", ignoreCase = true) || card.type.contains("noun", ignoreCase = true) || card.el.trim().startsWith("ο ") || card.el.trim().startsWith("η ") || card.el.trim().startsWith("το ")
                    "Expressões" -> card.type.contains("express", ignoreCase = true) || card.type.contains("frase", ignoreCase = true) || card.type.contains("sauda", ignoreCase = true)
                    else -> !card.type.contains("verbo", ignoreCase = true) && !card.type.contains("substantivo", ignoreCase = true) && !card.type.contains("express", ignoreCase = true)
                }
            }
        }

        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            list = list.filter { it.pt.lowercase().contains(q) || it.el.lowercase().contains(q) || it.type.lowercase().contains(q) }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    data class LevelThemeStats(val count: Int, val themes: List<String>)

    fun getLevelThemeBreakdown(cards: List<Flashcard>): Map<String, LevelThemeStats> {
        val levels = listOf("A1", "A2", "B1", "B2", "C1", "C2")
        val result = mutableMapOf<String, LevelThemeStats>()
        for (lvl in levels) {
            val lvlCards = cards.filter { it.level.equals(lvl, ignoreCase = true) }
            val count = lvlCards.size
            val themes = lvlCards.map { it.type.ifBlank { "geral" }.lowercase() }.distinct()
            result[lvl] = LevelThemeStats(count = count, themes = themes)
        }
        return result
    }

    // Active Card
    val currentCard: StateFlow<Flashcard?> = combine(filteredCards, _currentIndex) { cards, idx ->
        if (cards.isEmpty()) null
        else cards[idx.coerceIn(0, cards.size - 1).coerceAtLeast(0)]
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Generator State
    private val _generatorLevel = MutableStateFlow("A1")
    val generatorLevel: StateFlow<String> = _generatorLevel.asStateFlow()

    private val _topicInput = MutableStateFlow("")
    val topicInput: StateFlow<String> = _topicInput.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    // Notification / Toast Message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // API Key State
    private val _customApiKey = MutableStateFlow(prefs.getString("gemini_key", "") ?: "")
    val customApiKey: StateFlow<String> = _customApiKey.asStateFlow()

    private val _showApiKeyDialog = MutableStateFlow(false)
    val showApiKeyDialog: StateFlow<Boolean> = _showApiKeyDialog.asStateFlow()

    private val _apiTestStatus = MutableStateFlow<String?>(null)
    val apiTestStatus: StateFlow<String?> = _apiTestStatus.asStateFlow()

    private val _isTestingApi = MutableStateFlow(false)
    val isTestingApi: StateFlow<Boolean> = _isTestingApi.asStateFlow()

    // Lina Chat State
    val chatMessages: StateFlow<List<ChatMessage>> = chatMessageDao.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _showAssistant = MutableStateFlow(false)
    val showAssistant: StateFlow<Boolean> = _showAssistant.asStateFlow()

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Deck List Sheet
    private val _showDeckSheet = MutableStateFlow(false)
    val showDeckSheet: StateFlow<Boolean> = _showDeckSheet.asStateFlow()

    private val _showStatsDialog = MutableStateFlow(false)
    val showStatsDialog: StateFlow<Boolean> = _showStatsDialog.asStateFlow()

    private val _showQuizDialog = MutableStateFlow(false)
    val showQuizDialog: StateFlow<Boolean> = _showQuizDialog.asStateFlow()

    private val _showSpeechDialog = MutableStateFlow(false)
    val showSpeechDialog: StateFlow<Boolean> = _showSpeechDialog.asStateFlow()

    // TTS Voice & Language Selector State
    private val _showTtsDialog = MutableStateFlow(false)
    val showTtsDialog: StateFlow<Boolean> = _showTtsDialog.asStateFlow()

    private val _ttsLanguageCode = MutableStateFlow(prefs.getString("tts_lang", "el-GR") ?: "el-GR")
    val ttsLanguageCode: StateFlow<String> = _ttsLanguageCode.asStateFlow()

    private val _ttsSpeed = MutableStateFlow(prefs.getFloat("tts_speed", 0.88f))
    val ttsSpeed: StateFlow<Float> = _ttsSpeed.asStateFlow()

    private val _ttsPitch = MutableStateFlow(prefs.getFloat("tts_pitch", 1.0f))
    val ttsPitch: StateFlow<Float> = _ttsPitch.asStateFlow()

    private val _ttsVoiceName = MutableStateFlow<String?>(prefs.getString("tts_voice", null))
    val ttsVoiceName: StateFlow<String?> = _ttsVoiceName.asStateFlow()

    // Google Dictionary State
    private val _showDictionaryDialog = MutableStateFlow(false)
    val showDictionaryDialog: StateFlow<Boolean> = _showDictionaryDialog.asStateFlow()

    private val _dictionaryQuery = MutableStateFlow("")
    val dictionaryQuery: StateFlow<String> = _dictionaryQuery.asStateFlow()

    private val _dictionaryEntry = MutableStateFlow<com.example.data.model.DictionaryEntry?>(null)
    val dictionaryEntry: StateFlow<com.example.data.model.DictionaryEntry?> = _dictionaryEntry.asStateFlow()

    private val _isDictionaryLoading = MutableStateFlow(false)
    val isDictionaryLoading: StateFlow<Boolean> = _isDictionaryLoading.asStateFlow()

    // Import Anki / TXT State
    private val _showImportDialog = MutableStateFlow(false)
    val showImportDialog: StateFlow<Boolean> = _showImportDialog.asStateFlow()

    fun setShowStatsDialog(show: Boolean) { _showStatsDialog.value = show }
    fun setShowQuizDialog(show: Boolean) { _showQuizDialog.value = show }
    fun setShowSpeechDialog(show: Boolean) { _showSpeechDialog.value = show }
    fun setShowTtsDialog(show: Boolean) { _showTtsDialog.value = show }
    fun setShowDictionaryDialog(show: Boolean) { _showDictionaryDialog.value = show }
    fun setShowImportDialog(show: Boolean) { _showImportDialog.value = show }

    init {
        ttsHelper = TextToSpeechHelper(application) { isReady ->
            if (isReady) {
                ttsHelper?.setLanguage(_ttsLanguageCode.value)
                ttsHelper?.setSpeed(_ttsSpeed.value)
                ttsHelper?.setPitch(_ttsPitch.value)
                _ttsVoiceName.value?.let { ttsHelper?.setVoice(it) }
            }
        }
        checkAndIncrementStreak()
        ensureDefaultDeckIfEmpty()
        loadDailyTip(forceRefresh = false)
    }

    private fun checkAndIncrementStreak() {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val lastDate = prefs.getString("last_streak_date", "")
        val currentStreak = prefs.getInt("streak_count", 1)

        if (lastDate.isNullOrBlank()) {
            _streakCount.value = 1
            prefs.edit().putString("last_streak_date", today).putInt("streak_count", 1).apply()
        } else if (lastDate == today) {
            _streakCount.value = currentStreak
        } else {
            try {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                val lastTime = sdf.parse(lastDate)?.time ?: 0L
                val todayTime = sdf.parse(today)?.time ?: 0L
                val diffDays = (todayTime - lastTime) / (1000 * 60 * 60 * 24)

                val newStreak = if (diffDays == 1L) currentStreak + 1 else 1
                _streakCount.value = newStreak
                prefs.edit().putString("last_streak_date", today).putInt("streak_count", newStreak).apply()
            } catch (e: Exception) {
                _streakCount.value = 1
                prefs.edit().putString("last_streak_date", today).putInt("streak_count", 1).apply()
            }
        }
    }

    fun loadDailyTip(forceRefresh: Boolean = false) {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val cachedDate = prefs.getString("daily_tip_date", "")
        val cachedPhrase = prefs.getString("daily_tip_phrase", "")
        val cachedTranslit = prefs.getString("daily_tip_translit", "")
        val cachedTrans = prefs.getString("daily_tip_translation", "")
        val cachedExpl = prefs.getString("daily_tip_explanation", "")
        val cachedCat = prefs.getString("daily_tip_category", "Gramática & Expressão")

        if (!forceRefresh && cachedDate == today && !cachedPhrase.isNullOrBlank()) {
            _dailyTip.value = com.example.data.model.DailyTip(
                date = cachedDate,
                greekPhrase = cachedPhrase,
                transliteration = cachedTranslit ?: "",
                translation = cachedTrans ?: "",
                explanation = cachedExpl ?: "",
                category = cachedCat ?: "Gramática & Expressão"
            )
            return
        }

        _isLoadingDailyTip.value = true
        viewModelScope.launch {
            val result = geminiService.fetchDailyTip(_customApiKey.value)
            result.onSuccess { tip ->
                _dailyTip.value = tip
                prefs.edit()
                    .putString("daily_tip_date", today)
                    .putString("daily_tip_phrase", tip.greekPhrase)
                    .putString("daily_tip_translit", tip.transliteration)
                    .putString("daily_tip_translation", tip.translation)
                    .putString("daily_tip_explanation", tip.explanation)
                    .putString("daily_tip_category", tip.category)
                    .apply()
                if (forceRefresh) {
                    showToast("✨ Nova Dica Diária Carregada!")
                }
            }.onFailure { err ->
                if (_dailyTip.value == null) {
                    _dailyTip.value = com.example.data.model.DailyTip(
                        date = today,
                        greekPhrase = "Σιγά σιγά",
                        transliteration = "sigá sigá",
                        translation = "Devagar, passo a passo",
                        explanation = "Expressão grega clássica: tenha calma e pratique todos os dias!",
                        category = "Expressão Popular"
                    )
                }
            }
            _isLoadingDailyTip.value = false
        }
    }

    private fun ensureDefaultDeckIfEmpty() {
        viewModelScope.launch {
            val count = flashcardDao.getCount()
            if (count == 0) {
                flashcardDao.insertCards(DefaultDeck.initialCards)
                chatMessageDao.insertMessage(
                    ChatMessage(
                        role = "ai",
                        text = "Γειά σου! Sou Lina 🧠 Só Flash 3.5\n\nMe diz nível A1-C2 ou escolha uma ação:\n📍 Frases\n💬 Diálogos\n📖 História\n🧠 Quiz\n🗓️ Plano 7 dias"
                    )
                )
            }
        }
    }

    // Card Navigation & Interaction
    fun flipCard() {
        _isFlipped.value = !_isFlipped.value
    }

    fun setFlipped(flipped: Boolean) {
        _isFlipped.value = flipped
    }

    fun nextCard() {
        _isFlipped.value = false
        val total = filteredCards.value.size
        if (total > 0) {
            _currentIndex.value = (_currentIndex.value + 1) % total
        }
    }

    fun prevCard() {
        _isFlipped.value = false
        val total = filteredCards.value.size
        if (total > 0) {
            _currentIndex.value = if (_currentIndex.value - 1 < 0) total - 1 else _currentIndex.value - 1
        }
    }

    fun shuffleCards() {
        _isFlipped.value = false
        val total = filteredCards.value.size
        if (total > 1) {
            _currentIndex.value = (0 until total).random()
        }
        showToast("🔀 Cartões misturados!")
    }

    fun selectCardIndex(index: Int) {
        _isFlipped.value = false
        val total = filteredCards.value.size
        if (index in 0 until total) {
            _currentIndex.value = index
        }
    }

    fun toggleMastered(card: Flashcard) {
        viewModelScope.launch {
            val updated = card.copy(isMastered = !card.isMastered)
            flashcardDao.updateCard(updated)
            showToast(if (updated.isMastered) "⭐ Marcado como aprendido!" else "Marcado para revisar")
        }
    }

    fun toggleFavorite(card: Flashcard) {
        viewModelScope.launch {
            val updated = card.copy(isFavorite = !card.isFavorite)
            flashcardDao.updateCard(updated)
        }
    }

    fun deleteCard(card: Flashcard) {
        viewModelScope.launch {
            flashcardDao.deleteCard(card)
            showToast("🗑️ Cartão excluído")
        }
    }

    fun addCustomCard(
        pt: String,
        el: String,
        level: String,
        type: String,
        emoji: String,
        frasePt: String,
        fraseEl: String
    ) {
        viewModelScope.launch {
            val newCard = Flashcard(
                pt = pt.trim(),
                el = el.trim(),
                level = level,
                type = type.ifBlank { "geral" },
                emoji = emoji.ifBlank { "⚡" },
                frasePt = frasePt.trim(),
                fraseEl = fraseEl.trim()
            )
            flashcardDao.insertCard(newCard)
            showToast("✅ Cartão adicionado!")
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            flashcardDao.insertCards(DefaultDeck.initialCards)
            showToast("🔄 Cartões padrão restaurados!")
        }
    }

    // Generator Controls
    fun setGeneratorLevel(level: String) {
        _generatorLevel.value = level
    }

    fun setTopicInput(topic: String) {
        _topicInput.value = topic
    }

    fun setFilterLevel(level: String) {
        _filterLevel.value = level
        _currentIndex.value = 0
        _isFlipped.value = false
    }

    fun generateCards() {
        if (_isGenerating.value) return
        val level = _generatorLevel.value
        val topic = _topicInput.value
        val key = _customApiKey.value

        _isGenerating.value = true
        showToast("⚡ Gerando 12 cards $level com Flash 3.5...")

        viewModelScope.launch {
            val result = geminiService.generateFlashcards(level, topic, key)
            result.onSuccess { newCards ->
                if (newCards.isNotEmpty()) {
                    flashcardDao.insertCards(newCards)
                    _currentIndex.value = 0
                    _isFlipped.value = false
                    showToast("✅ ${newCards.size} cards $level criados com sucesso!")
                } else {
                    showToast("Nenhum card foi gerado. Tente outro tema.")
                }
            }.onFailure { err ->
                showToast("❌ Erro: ${err.localizedMessage ?: err.message}")
            }
            _isGenerating.value = false
        }
    }

    // Audio Playback
    fun speak(text: String, stripArticle: Boolean = false) {
        ttsHelper?.speak(text, stripArticle)
    }

    // Lina Chat Actions
    fun setShowAssistant(show: Boolean) {
        _showAssistant.value = show
    }

    fun setChatInput(text: String) {
        _chatInput.value = text
    }

    fun sendChat(presetAction: String? = null) {
        val userText = presetAction ?: _chatInput.value.trim()
        if (userText.isBlank() || _isChatLoading.value) return

        _chatInput.value = ""
        val currentLvl = _generatorLevel.value
        val currentTopic = _topicInput.value

        viewModelScope.launch {
            val userMsg = ChatMessage(role = "user", text = userText)
            chatMessageDao.insertMessage(userMsg)

            _isChatLoading.value = true

            // Sample vocabulary for context
            val vocabSample = allCards.value.take(15).joinToString(", ") { "${it.el} (${it.pt})" }

            val taskDescription = when {
                userText.contains("Teste CEFR", ignoreCase = true) || (userText.contains("Teste", ignoreCase = true) && userText.contains("Nível", ignoreCase = true)) ->
                    "Ação: TESTE DE NIVELAMENTO CEFR DE VOCABULÁRIO GREGO.\n" +
                    "Apresente um mini-teste interativo com 5 palavras/expressões em grego de níveis variados (A1, A2, B1, B2, C1, C2) solicitando a tradução ou múltipla escolha ao aluno. " +
                    "Se o aluno já estiver respondendo ao teste, avalie o desempenho dele com incentivo. " +
                    "IMPORTANTE: Quando recomendar um nível final (A1, A2, B1, B2, C1 ou C2), inclua obrigatoriamente no final da sua resposta a tag exata '[NÍVEL_CEFR: X]' (onde X é o código A1, A2, B1, B2, C1 ou C2)."
                userText.contains("Frases", ignoreCase = true) ->
                    "5 FRASES práticas em grego moderno nível $currentLvl com o vocabulário: $vocabSample. Inclua tradução em português e dica de pronúncia (Shadowing)."
                userText.contains("Diálogo", ignoreCase = true) || userText.contains("Dialogo", ignoreCase = true) ->
                    "DIÁLOGO natural de 6 falas em grego moderno nível $currentLvl sobre o tema '${currentTopic.ifBlank { "café / dia a dia" }}' com o vocabulário: $vocabSample. Inclua tradução PT logo abaixo de cada fala."
                userText.contains("História", ignoreCase = true) || userText.contains("Historia", ignoreCase = true) ->
                    "MICRO-HISTÓRIA em grego moderno de 5 frases nível $currentLvl utilizando as palavras: $vocabSample. Tradução PT parágrafo a parágrafo."
                userText.contains("Quiz", ignoreCase = true) ->
                    "QUIZ interativo de 3 perguntas em grego nível $currentLvl usando o vocabulário $vocabSample. Apresente múltipla escolha (A, B, C) e gabarito com explicação ao final."
                userText.contains("Plano", ignoreCase = true) ->
                    "PLANO DE ESTUDO DE 7 DIAS autodidata para nível $currentLvl focado em repetição espaçada, chunks e shadowing de 15 minutos por dia."
                else -> userText
            }

            val systemInstruction = """
                Você é Lina, uma poliglota autodidata e tutora experiente de Grego Moderno.
                Sua metodologia é baseada em:
                1. Input Compreensível (Input+1)
                2. Shadowing (repetição de áudio e ritmo)
                3. Chunks de linguagem (frases prontas do cotidiano)
                4. Princípio 80/20 (as palavras e estruturas mais úteis primeiro).
                Sempre que realizar testes de nivelamento, indique ao final o nível sugerido com a tag exata '[NÍVEL_CEFR: X]' (ex: [NÍVEL_CEFR: B1]).
                Responda com entusiasmo, clareza e objetividade, combinando Grego (EL) e Português (PT).
            """.trimIndent()

            val fullPrompt = """
                Nível Atual do Aluno: $currentLvl
                Vocabulário recente: $vocabSample
                Solicitação do Aluno: $taskDescription
            """.trimIndent()

            val result = geminiService.generateContent(fullPrompt, _customApiKey.value, systemInstruction)
            result.onSuccess { responseText ->
                val aiMsg = ChatMessage(role = "ai", text = responseText)
                chatMessageDao.insertMessage(aiMsg)

                // Detect [NÍVEL_CEFR: X] tag in response
                val regex = Regex("\\[NÍVEL_CEFR:\\s*(A1|A2|B1|B2|C1|C2)\\]", RegexOption.IGNORE_CASE)
                val match = regex.find(responseText)
                if (match != null) {
                    val levelCode = match.groupValues[1].uppercase()
                    applyRecommendedLevel(levelCode)
                }
            }.onFailure { err ->
                val errorMsg = ChatMessage(role = "ai", text = "❌ Erro ao consultar Lina: ${err.localizedMessage ?: err.message}")
                chatMessageDao.insertMessage(errorMsg)
            }

            _isChatLoading.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            chatMessageDao.clearHistory()
            chatMessageDao.insertMessage(
                ChatMessage(
                    role = "ai",
                    text = "Γειά σου! Chat limpo. Escolha uma ação rápida acima ou faça sua pergunta sobre grego!"
                )
            )
        }
    }

    // API Key Dialog & Testing
    fun setShowApiKeyDialog(show: Boolean) {
        _showApiKeyDialog.value = show
        _apiTestStatus.value = null
    }

    fun setCustomApiKey(key: String) {
        val cleanKey = key.trim()
        _customApiKey.value = cleanKey
        prefs.edit().putString("gemini_key", cleanKey).apply()
    }

    fun testApiKey() {
        if (_isTestingApi.value) return
        _isTestingApi.value = true
        _apiTestStatus.value = "Testando conexão com Flash 3.5..."

        viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val result = geminiService.generateContent(
                "Diga apenas '⚡ Flash 3.5 Conectado com Sucesso!' em português e grego.",
                _customApiKey.value
            )
            val elapsed = System.currentTimeMillis() - startTime
            result.onSuccess { text ->
                _apiTestStatus.value = "✅ OK (${elapsed}ms): $text"
                showToast("✅ Conexão Flash 3.5 confirmada!")
            }.onFailure { err ->
                _apiTestStatus.value = "❌ Falha: ${err.localizedMessage ?: err.message}"
            }
            _isTestingApi.value = false
        }
    }

    fun setShowDeckSheet(show: Boolean) {
        _showDeckSheet.value = show
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // TTS Voice Configuration
    fun getSupportedTtsLanguages(): List<com.example.util.TtsLanguageOption> {
        return ttsHelper?.supportedLanguages ?: emptyList()
    }

    fun getAvailableTtsVoices(): List<String> {
        return ttsHelper?.getAvailableVoices()?.map { it.name } ?: emptyList()
    }

    fun setTtsLanguage(code: String) {
        _ttsLanguageCode.value = code
        prefs.edit().putString("tts_lang", code).apply()
        ttsHelper?.setLanguage(code)
    }

    fun setTtsSpeed(speed: Float) {
        _ttsSpeed.value = speed
        prefs.edit().putFloat("tts_speed", speed).apply()
        ttsHelper?.setSpeed(speed)
    }

    fun setTtsPitch(pitch: Float) {
        _ttsPitch.value = pitch
        prefs.edit().putFloat("tts_pitch", pitch).apply()
        ttsHelper?.setPitch(pitch)
    }

    fun setTtsVoice(voiceName: String) {
        _ttsVoiceName.value = voiceName
        prefs.edit().putString("tts_voice", voiceName).apply()
        ttsHelper?.setVoice(voiceName)
    }

    fun testTtsVoice(phrase: String, langCode: String) {
        ttsHelper?.setLanguage(langCode)
        ttsHelper?.speak(phrase, stripArticle = false)
    }

    // Google Dictionary
    fun openDictionaryFor(term: String) {
        _dictionaryQuery.value = term
        _showDictionaryDialog.value = true
        searchDictionary(term)
    }

    fun searchDictionary(query: String) {
        if (query.isBlank()) return
        _dictionaryQuery.value = query
        _isDictionaryLoading.value = true
        viewModelScope.launch {
            val result = geminiService.lookupDictionary(query, _customApiKey.value)
            result.onSuccess { entry ->
                _dictionaryEntry.value = entry
            }.onFailure { err ->
                showToast("Erro ao buscar no dicionário: ${err.message}")
            }
            _isDictionaryLoading.value = false
        }
    }

    fun addDictionaryEntryAsCard(entry: com.example.data.model.DictionaryEntry) {
        viewModelScope.launch {
            val isGreek = com.example.util.AnkiImportHelper.containsGreekCharacters(entry.term)
            val greekWord = if (isGreek) entry.term else entry.greekExample.ifBlank { entry.term }
            val ptWord = if (isGreek) entry.definitionPt else entry.term

            val card = Flashcard(
                el = greekWord,
                pt = ptWord,
                level = "A2",
                type = entry.partOfSpeech,
                emoji = "📖",
                fraseEl = entry.greekExample,
                frasePt = entry.portugueseExample
            )
            flashcardDao.insertCard(card)
            showToast("✅ Carta '${card.el}' salva no seu baralho!")
        }
    }

    // Import Cards from Anki or TXT
    fun importCards(cards: List<Flashcard>) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            flashcardDao.insertCards(cards)
            _showImportDialog.value = false
            showToast("🎉 ${cards.size} cartas importadas com sucesso para o baralho!")
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsHelper?.shutdown()
    }
}
