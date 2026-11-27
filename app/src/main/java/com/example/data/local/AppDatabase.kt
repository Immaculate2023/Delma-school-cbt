package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        SchoolEntity::class,
        ClassRoomEntity::class,
        SubjectEntity::class,
        UserEntity::class,
        QuestionEntity::class,
        ExamEntity::class,
        ExamAttemptEntity::class,
        AttemptAnswerEntity::class,
        AuditLogEntity::class,
        SyncOutboxEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao
    abstract fun userDao(): UserDao
    abstract fun questionDao(): QuestionDao
    abstract fun examDao(): ExamDao
    abstract fun attemptDao(): AttemptDao
    abstract fun auditSyncDao(): AuditSyncDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "schola_cbt.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
