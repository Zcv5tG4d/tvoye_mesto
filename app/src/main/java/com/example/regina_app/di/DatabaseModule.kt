package com.example.regina_app.di

import android.content.Context
import androidx.room.Room
import com.example.regina_app.data.local.dao.CollectionItemDao
import com.example.regina_app.data.local.dao.MoodDao
import com.example.regina_app.data.local.dao.ThoughtDao
import com.example.regina_app.data.local.dao.ChatMessageDao
import com.example.regina_app.data.local.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_thoughts_createdAt` ON `thoughts` (`createdAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_items_createdAt` ON `collection_items` (`createdAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_mood_table_date` ON `mood_table` (`date`)")
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Добавляем колонку description для заметок к музыке и другим элементам
            db.execSQL("ALTER TABLE `collection_items` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `mood_table` RENAME TO `mood_table_old`")
            db.execSQL("""
                CREATE TABLE `mood_table` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `emojiIndex` INTEGER NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `date` INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("""
                INSERT INTO `mood_table` (`id`, `emojiIndex`, `timestamp`, `date`)
                SELECT 
                    `id`,
                    CASE `mood`
                        WHEN 'тихо' THEN 6
                        WHEN 'темно' THEN 2
                        WHEN 'остро' THEN 9
                        WHEN 'тепло' THEN 7
                        ELSE 5
                    END,
                    `date`,
                    (`date` / 86400000) * 86400000
                FROM `mood_table_old`
            """.trimIndent())
            db.execSQL("DROP TABLE `mood_table_old`")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_items_tag` ON `collection_items` (`tag`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_mood_table_date` ON `mood_table` (`date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_mood_table_timestamp` ON `mood_table` (`timestamp`)")
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `chat_messages` (
                    `id` TEXT PRIMARY KEY NOT NULL,
                    `text` TEXT NOT NULL,
                    `isUser` INTEGER NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `suggestedActionType` TEXT,
                    `suggestedActionPayload` TEXT,
                    `isActionExecuted` INTEGER NOT NULL
                )
            """.trimIndent())
        }
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "regina_database"
        )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
        .fallbackToDestructiveMigration(true)
        .build()
    }

    @Provides
    fun provideThoughtDao(db: AppDatabase): ThoughtDao = db.thoughtDao()

    @Provides
    fun provideCollectionItemDao(db: AppDatabase): CollectionItemDao = db.collectionItemDao()

    @Provides
    fun provideMoodDao(db: AppDatabase): MoodDao = db.moodDao()

    @Provides
    fun provideChatMessageDao(db: AppDatabase): ChatMessageDao = db.chatMessageDao()
}
