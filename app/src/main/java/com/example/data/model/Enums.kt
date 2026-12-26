package com.example.data.model

enum class CardState(val code: String) {
    NEW("NEW"),
    LEARNING("LEARNING"),
    REVIEW("REVIEW"),
    RELEARNING("RELEARNING");

    companion object {
        fun fromCode(raw: String?): CardState =
            entries.firstOrNull { it.code == raw } ?: NEW
    }
}

enum class Rating(val value: Int) {
    AGAIN(1),
    HARD(2),
    GOOD(3),
    EASY(4);

    companion object {
        fun fromValue(raw: Int): Rating =
            entries.firstOrNull { it.value == raw } ?: GOOD
    }
}

enum class SchedulerType(val code: String) {
    FSRS_V5("FSRS_V5"),
    SM2("SM2");

    companion object {
        fun fromCode(raw: String?): SchedulerType =
            entries.firstOrNull { it.code == raw } ?: FSRS_V5
    }
}

enum class ThemeMode(val code: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromCode(raw: String?): ThemeMode =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String) {
    SYSTEM("SYSTEM"),
    RU("RU"),
    EN("EN"),
    JA("JA");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

enum class FuriganaMode(val code: String) {
    ALWAYS("ALWAYS"),
    BACK_ONLY("BACK_ONLY"),
    HIDDEN("HIDDEN");

    companion object {
        fun fromCode(raw: String?): FuriganaMode =
            entries.firstOrNull { it.code == raw } ?: BACK_ONLY
    }
}

enum class DeckAccent(val code: String) {
    INDIGO("INDIGO"),
    VERMILION("VERMILION"),
    MOSS("MOSS"),
    OCHRE("OCHRE");

    companion object {
        fun fromCode(raw: String?): DeckAccent =
            entries.firstOrNull { it.code == raw } ?: INDIGO
    }
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val schedulerType: SchedulerType = SchedulerType.FSRS_V5,
    val desiredRetention: Float = 0.90f,
    val learningStepsMinutes: String = "1 10",
    val furiganaMode: FuriganaMode = FuriganaMode.BACK_ONLY,
    val showRomaji: Boolean = true,
    val autoPlayAudio: Boolean = false,
    val dailyNewLimit: Int = 20,
    val dailyReviewLimit: Int = 200,
    val lastCloudSyncAtMillis: Long = 0L
)
