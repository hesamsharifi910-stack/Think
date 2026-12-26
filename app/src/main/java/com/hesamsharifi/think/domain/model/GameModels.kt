package com.hesamsharifi.think.domain.model

enum class ThemeMode(val storageKey: String, val labelFa: String) {
    LIGHT("light", "روشن"),
    DARK("dark", "تاریک"),
    SYSTEM("system", "همراه با سیستم");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class Difficulty(val id: String, val labelFa: String) {
    EASY("easy", "آسان"),
    MEDIUM("medium", "متوسط"),
    HARD("hard", "سخت");

    companion object {
        fun fromId(id: String?): Difficulty = entries.firstOrNull { it.id == id } ?: EASY
    }
}

enum class GameCategory(val id: String, val titleFa: String, val subtitleFa: String) {
    MEMORY("memory", "حافظه", "تقویت یادآوری دیداری، شنیداری و کلامی"),
    FOCUS("focus", "تمرکز", "دقت، کنترل توجه و تشخیص جزئیات"),
    SPEED("speed", "سرعت", "واکنش سریع و محاسبات ذهنی"),
    LOGIC_AND_WORDS("logic_words", "منطق و واژگان", "الگویابی عددی و بازی با حروف فارسی")
}

enum class FollowShape(
    val id: String,
    val labelFa: String,
    val difficulty: Difficulty,
    val sides: Int,
    val isRectangle: Boolean = false,
    val isRhombus: Boolean = false
) {
    TRIANGLE("triangle", "مثلث", Difficulty.EASY, 3),
    SQUARE("square", "مربع", Difficulty.EASY, 4),
    RECTANGLE("rectangle", "مستطیل", Difficulty.EASY, 4, isRectangle = true),
    RHOMBUS("rhombus", "لوزی", Difficulty.MEDIUM, 4, isRhombus = true),
    PENTAGON("pentagon", "پنج‌ضلعی", Difficulty.MEDIUM, 5),
    HEXAGON("hexagon", "شش‌ضلعی", Difficulty.MEDIUM, 6),
    HEPTAGON("heptagon", "هفت‌ضلعی", Difficulty.HARD, 7),
    OCTAGON("octagon", "هشت‌ضلعی", Difficulty.HARD, 8),
    DECAGON("decagon", "ده‌ضلعی", Difficulty.HARD, 10);

    companion object {
        fun forDifficulty(difficulty: Difficulty): List<FollowShape> =
            entries.filter { it.difficulty == difficulty }

        fun fromId(id: String?, fallbackDifficulty: Difficulty = Difficulty.EASY): FollowShape {
            val found = entries.firstOrNull { it.id == id }
            return if (found != null && found.difficulty == fallbackDifficulty) {
                found
            } else {
                forDifficulty(fallbackDifficulty).first()
            }
        }
    }
}

enum class GameId(val id: String) {
    CUBE("cube"),
    NUMBER_SEE("number_see"),
    FOLLOW("follow"),
    COLOR_SEQUENCE("color_sequence"),
    PAIRS("pairs"),
    COLOR_OR_WORD("color_or_word"),
    NUMBER_MEMORY("number_memory"),
    WHATS_CHANGED("whats_changed"),
    WHERE_ARE_OBJECTS("where_are_objects"),
    HIDDEN_PATH("hidden_path"),
    BALL_AND_CUPS("ball_and_cups"),
    MIDDLE_ARROW("middle_arrow"),
    FIND_DIFFERENT("find_different"),
    QUICK_MATH("quick_math"),
    NEXT_NUMBER("next_number"),
    WORD_MEMORY("word_memory"),
    SCRAMBLED_WORD("scrambled_word");

    companion object {
        fun fromId(id: String?): GameId? = entries.firstOrNull { it.id == id }
    }
}

data class GameDefinition(
    val id: GameId,
    val category: GameCategory,
    val titleFa: String,
    val shortDescriptionFa: String,
    val hasDifficulty: Boolean
)

object GameCatalog {
    val allGames: List<GameDefinition> = listOf(
        // Memory (7 games)
        GameDefinition(GameId.CUBE, GameCategory.MEMORY, "مکعب", "خانه‌های قرمزی را که آبی نشدند پیدا کنید", true),
        GameDefinition(GameId.NUMBER_SEE, GameCategory.MEMORY, "عددبینی", "اعداد ۱ تا ۲۰ را به ترتیب لمس کنید", false),
        GameDefinition(GameId.PAIRS, GameCategory.MEMORY, "جفت‌ها", "کارت‌های هم‌شکل را با کمترین حرکت پیدا کنید", true),
        GameDefinition(GameId.NUMBER_MEMORY, GameCategory.MEMORY, "حافظه اعداد", "اعداد را به خاطر بسپارید و وارد کنید", true),
        GameDefinition(GameId.WHERE_ARE_OBJECTS, GameCategory.MEMORY, "اشیا کجایند؟", "جای هر شکل را پس از پنهان شدن بیابید", true),
        GameDefinition(GameId.HIDDEN_PATH, GameCategory.MEMORY, "مسیر پنهان", "ترتیب خانه‌های روشن‌شده را تکرار کنید", true),
        GameDefinition(GameId.WORD_MEMORY, GameCategory.MEMORY, "حافظه واژگان", "واژه‌های نمایش‌داده‌شده را از فهرست بیابید", true),
        // Focus (5 games)
        GameDefinition(GameId.FOLLOW, GameCategory.FOCUS, "دنبال‌کردن", "نقطه قرمز متحرک را فقط با چشم دنبال کنید", true),
        GameDefinition(GameId.COLOR_OR_WORD, GameCategory.FOCUS, "رنگ یا کلمه؟", "رنگ حروف را انتخاب کنید نه معنی واژه", false),
        GameDefinition(GameId.WHATS_CHANGED, GameCategory.FOCUS, "چه چیز عوض شد؟", "تک شکل تغییرکرده در صفحه را شناسایی کنید", true),
        GameDefinition(GameId.MIDDLE_ARROW, GameCategory.FOCUS, "فلش میانی", "فقط جهت فلش وسط ردیف را انتخاب کنید", false),
        GameDefinition(GameId.FIND_DIFFERENT, GameCategory.FOCUS, "تفاوت را بیاب", "شکل متفاوت را پیش از پایان ۶۰ ثانیه لمس کنید", false),
        // Speed (3 games)
        GameDefinition(GameId.COLOR_SEQUENCE, GameCategory.SPEED, "توالی رنگ‌ها", "الگوی نوری و صوتی رنگ‌ها را تکرار کنید", false),
        GameDefinition(GameId.BALL_AND_CUPS, GameCategory.SPEED, "توپ و لیوان", "لیوان حاوی توپ را پس از جابه‌جایی بیابید", true),
        GameDefinition(GameId.QUICK_MATH, GameCategory.SPEED, "ریاضی سریع", "محاسبات سریع با امتیاز مثبت و منفی", true),
        // Logic and Words (2 games)
        GameDefinition(GameId.NEXT_NUMBER, GameCategory.LOGIC_AND_WORDS, "عدد بعدی", "الگوی عددی را کشف و گزینه درست را بزنید", false),
        GameDefinition(GameId.SCRAMBLED_WORD, GameCategory.LOGIC_AND_WORDS, "واژه به‌هم‌ریخته", "با مرتب‌سازی حروف واژه فارسی بسازید", false)
    )

    fun gamesIn(category: GameCategory): List<GameDefinition> =
        allGames.filter { it.category == category }

    fun definitionOf(id: GameId): GameDefinition =
        allGames.first { it.id == id }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val seenTutorials: Set<GameId> = emptySet(),
    val lastDifficulties: Map<GameId, Difficulty> = emptyMap(),
    val lastFollowShape: FollowShape = FollowShape.TRIANGLE
) {
    fun difficultyFor(gameId: GameId): Difficulty = lastDifficulties[gameId] ?: Difficulty.EASY
    fun hasSeenTutorial(gameId: GameId): Boolean = gameId in seenTutorials
}

data class GameRecord(
    val gameId: GameId,
    val difficulty: Difficulty? = null,
    val bestScore: Int? = null,
    val bestTimeMillis: Long? = null,
    val bestMoves: Int? = null,
    val bestAccuracy: Double? = null,
    val bestLevelOrLength: Int? = null,
    val bestStreak: Int? = null,
    val bestShuffleStage: Int? = null,
    val completedRounds: Int = 0,
    val lastPlayedAt: Long = 0L
)

enum class TutorialExampleType {
    CUBE_GRID,
    NUMBER_SEE_GRID,
    FOLLOW_PATH,
    COLOR_SEQUENCE_BARS,
    PAIRS_CARDS,
    COLOR_OR_WORD_SAMPLE,
    NUMBER_MEMORY_SAMPLE,
    WHATS_CHANGED_COMPARE,
    WHERE_OBJECTS_GRID,
    HIDDEN_PATH_GRID,
    BALL_AND_CUPS_ROW,
    MIDDLE_ARROW_ROW,
    FIND_DIFFERENT_GRID,
    QUICK_MATH_SAMPLE,
    NEXT_NUMBER_SAMPLE,
    WORD_MEMORY_CHIPS,
    SCRAMBLED_WORD_TILES
}

data class TutorialContent(
    val gameId: GameId,
    val titleFa: String,
    val objectiveFa: String,
    val stepsFa: List<String>,
    val difficultyNoteFa: String? = null,
    val winConditionFa: String,
    val endConditionFa: String,
    val inputNoteFa: String? = null,
    val exampleCaptionFa: String,
    val exampleType: TutorialExampleType
)
