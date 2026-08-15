package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.Flashcard
import com.example.data.model.ProficiencyLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Flashcard::class, ChatMessage::class, ProficiencyLevel::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun flashcardDao(): FlashcardDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun proficiencyLevelDao(): ProficiencyLevelDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "chiste_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(AppDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class AppDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateDatabase(
                            database.flashcardDao(),
                            database.chatMessageDao(),
                            database.proficiencyLevelDao()
                        )
                    }
                }
            }
        }

        suspend fun populateDatabase(
            flashcardDao: FlashcardDao,
            chatMessageDao: ChatMessageDao,
            proficiencyLevelDao: ProficiencyLevelDao
        ) {
            flashcardDao.insertCards(DefaultDeck.initialCards)
            
            val defaultLevels = listOf(
                ProficiencyLevel("A1", "A1 • Iniciante", "Palavras cotidianas, saudações e frases essenciais para sobrevivência em grego.", isRecommended = true, minWordsCount = 100),
                ProficiencyLevel("A2", "A2 • Básico", "Vocabulário sobre compras, rotina diária, viagens e direções.", minWordsCount = 250),
                ProficiencyLevel("B1", "B1 • Intermediário", "Compreensão de conversas sobre trabalho, hobbies e experiências pessoais.", minWordsCount = 500),
                ProficiencyLevel("B2", "B2 • Independente", "Argumentação, opiniões complexas e leitura fluida de artigos.", minWordsCount = 1000),
                ProficiencyLevel("C1", "C1 • Avançado", "Conceitos abstratos, textos acadêmicos e expressões idiomáticas refinadas.", minWordsCount = 2000),
                ProficiencyLevel("C2", "C2 • Domínio", "Nível nativo, filosofia grega, literatura clássica e precisão estilística.", minWordsCount = 4000)
            )
            proficiencyLevelDao.insertLevels(defaultLevels)

            chatMessageDao.insertMessage(
                ChatMessage(
                    role = "ai",
                    text = "Γειά σου! Sou Lina 🧠 Sua Tutora de Grego (Flash 3.5)\n\nQuer descobrir seu nível de proficiência inicial? Toque em '🎯 Teste CEFR' acima para fazer um teste de vocabulário ou escolha uma ação rápida!"
                )
            )
        }
    }
}
