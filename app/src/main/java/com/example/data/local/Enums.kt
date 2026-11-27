package com.example.data.local

enum class UserRole {
    ADMIN,
    TEACHER,
    STUDENT
}

enum class QuestionType(val label: String) {
    MCQ("Multiple Choice"),
    TRUE_FALSE("True / False"),
    FILL_BLANK("Fill in the Blank")
}

enum class ExamSelectionMode(val label: String) {
    RANDOM_FROM_BANK("Random from Bank"),
    MANUAL("Manual Selection")
}

enum class AttemptStatus {
    IN_PROGRESS,
    SUBMITTED,
    TIMED_OUT
}

enum class SyncStatus {
    PENDING_SYNC,
    SYNCED
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class FontScaleMode(val label: String) {
    NORMAL("Standard"),
    LARGE("Large"),
    EXTRA_LARGE("Extra Large")
}
