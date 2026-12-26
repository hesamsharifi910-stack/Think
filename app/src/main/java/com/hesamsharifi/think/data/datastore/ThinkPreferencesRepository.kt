package com.hesamsharifi.think.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.FollowShape
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.thinkDataStore: DataStore<Preferences> by preferencesDataStore(name = "think_preferences")

/**
 * Single DataStore-backed repository for settings, tutorial flags, last selections, and
 * independent per-game / per-difficulty records with corruption recovery.
 */
class ThinkPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.thinkDataStore)

    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SEEN_TUTORIALS = stringSetPreferencesKey("seen_tutorials")
        val LAST_FOLLOW_SHAPE = stringPreferencesKey("last_follow_shape")

        fun lastDifficulty(gameId: GameId) = stringPreferencesKey("last_diff_${gameId.id}")

        private fun prefix(gameId: GameId, difficulty: Difficulty?) =
            if (difficulty == null) "rec_${gameId.id}" else "rec_${gameId.id}_${difficulty.id}"

        fun bestScore(gameId: GameId, difficulty: Difficulty?) = intPreferencesKey("${prefix(gameId, difficulty)}_best_score")
        fun bestTime(gameId: GameId, difficulty: Difficulty?) = longPreferencesKey("${prefix(gameId, difficulty)}_best_time")
        fun bestMoves(gameId: GameId, difficulty: Difficulty?) = intPreferencesKey("${prefix(gameId, difficulty)}_best_moves")
        fun bestAccuracy(gameId: GameId, difficulty: Difficulty?) = doublePreferencesKey("${prefix(gameId, difficulty)}_best_acc")
        fun bestLength(gameId: GameId, difficulty: Difficulty?) = intPreferencesKey("${prefix(gameId, difficulty)}_best_len")
        fun bestStreak(gameId: GameId, difficulty: Difficulty?) = intPreferencesKey("${prefix(gameId, difficulty)}_best_streak")
        fun bestShuffle(gameId: GameId, difficulty: Difficulty?) = intPreferencesKey("${prefix(gameId, difficulty)}_best_shuffle")
        fun completedRounds(gameId: GameId, difficulty: Difficulty?) = intPreferencesKey("${prefix(gameId, difficulty)}_rounds")
        fun lastPlayedAt(gameId: GameId, difficulty: Difficulty?) = longPreferencesKey("${prefix(gameId, difficulty)}_last_played")
    }

    private val safeData: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) {
            emit(emptyPreferences())
        } else {
            emit(emptyPreferences())
        }
    }

    val settingsFlow: Flow<AppSettings> = safeData.map { prefs ->
        val theme = ThemeMode.fromKey(prefs[Keys.THEME_MODE])
        val sound = prefs[Keys.SOUND_ENABLED] ?: true
        val vibration = prefs[Keys.VIBRATION_ENABLED] ?: true
        val seenIds = prefs[Keys.SEEN_TUTORIALS] ?: emptySet()
        val seenGames = seenIds.mapNotNull { GameId.fromId(it) }.toSet()
        val lastDiffs = buildMap {
            for (gameId in GameId.entries) {
                val raw = prefs[Keys.lastDifficulty(gameId)]
                if (raw != null) put(gameId, Difficulty.fromId(raw))
            }
        }
        val followDiff = lastDiffs[GameId.FOLLOW] ?: Difficulty.EASY
        val followShape = FollowShape.fromId(prefs[Keys.LAST_FOLLOW_SHAPE], followDiff)
        AppSettings(
            themeMode = theme,
            soundEnabled = sound,
            vibrationEnabled = vibration,
            seenTutorials = seenGames,
            lastDifficulties = lastDiffs,
            lastFollowShape = followShape
        )
    }

    val allRecordsFlow: Flow<Map<RecordKey, GameRecord>> = safeData.map { prefs ->
        val result = HashMap<RecordKey, GameRecord>()
        for (gameId in GameId.entries) {
            val single = readRecord(prefs, gameId, null)
            if (single != null) result[RecordKey(gameId, null)] = single
            for (diff in Difficulty.entries) {
                val diffRec = readRecord(prefs, gameId, diff)
                if (diffRec != null) result[RecordKey(gameId, diff)] = diffRec
            }
        }
        result
    }

    private fun readRecord(prefs: Preferences, gameId: GameId, difficulty: Difficulty?): GameRecord? {
        val score = prefs[Keys.bestScore(gameId, difficulty)]
        val time = prefs[Keys.bestTime(gameId, difficulty)]
        val moves = prefs[Keys.bestMoves(gameId, difficulty)]
        val acc = prefs[Keys.bestAccuracy(gameId, difficulty)]
        val len = prefs[Keys.bestLength(gameId, difficulty)]
        val streak = prefs[Keys.bestStreak(gameId, difficulty)]
        val shuffle = prefs[Keys.bestShuffle(gameId, difficulty)]
        val rounds = prefs[Keys.completedRounds(gameId, difficulty)] ?: 0
        val lastPlayed = prefs[Keys.lastPlayedAt(gameId, difficulty)] ?: 0L
        if (score == null && time == null && moves == null && acc == null && len == null &&
            streak == null && shuffle == null && rounds == 0
        ) {
            return null
        }
        return GameRecord(
            gameId = gameId,
            difficulty = difficulty,
            bestScore = score,
            bestTimeMillis = time,
            bestMoves = moves,
            bestAccuracy = acc,
            bestLevelOrLength = len,
            bestStreak = streak,
            bestShuffleStage = shuffle,
            completedRounds = rounds,
            lastPlayedAt = lastPlayed
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun markTutorialSeen(gameId: GameId) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_TUTORIALS] ?: emptySet()
            prefs[Keys.SEEN_TUTORIALS] = current + gameId.id
        }
    }

    suspend fun setLastDifficulty(gameId: GameId, difficulty: Difficulty) {
        dataStore.edit { prefs ->
            prefs[Keys.lastDifficulty(gameId)] = difficulty.id
        }
    }

    suspend fun setLastFollowSelection(difficulty: Difficulty, shape: FollowShape) {
        dataStore.edit { prefs ->
            prefs[Keys.lastDifficulty(GameId.FOLLOW)] = difficulty.id
            prefs[Keys.LAST_FOLLOW_SHAPE] = shape.id
        }
    }

    /**
     * Transactionally updates a game record using explicit comparison rules so independent metrics
     * (e.g., Pairs bestTime vs bestMoves) never overwrite each other.
     */
    suspend fun recordBestScore(
        gameId: GameId,
        difficulty: Difficulty? = null,
        score: Int,
        accuracy: Double? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            val scoreKey = Keys.bestScore(gameId, difficulty)
            val prev = prefs[scoreKey]
            val shouldUpdate = prev == null || score > prev
            if (shouldUpdate) {
                prefs[scoreKey] = score
                if (accuracy != null) {
                    prefs[Keys.bestAccuracy(gameId, difficulty)] = accuracy
                }
            } else if (accuracy != null && score == prev) {
                val prevAcc = prefs[Keys.bestAccuracy(gameId, difficulty)]
                if (prevAcc == null || accuracy > prevAcc) {
                    prefs[Keys.bestAccuracy(gameId, difficulty)] = accuracy
                }
            }
            prefs[Keys.completedRounds(gameId, difficulty)] =
                (prefs[Keys.completedRounds(gameId, difficulty)] ?: 0) + 1
            prefs[Keys.lastPlayedAt(gameId, difficulty)] = nowMs
        }
    }

    suspend fun recordBestTime(
        gameId: GameId,
        difficulty: Difficulty? = null,
        timeMillis: Long,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (timeMillis <= 0L) return
        dataStore.edit { prefs ->
            val key = Keys.bestTime(gameId, difficulty)
            val prev = prefs[key]
            if (prev == null || timeMillis < prev) {
                prefs[key] = timeMillis
            }
            prefs[Keys.completedRounds(gameId, difficulty)] =
                (prefs[Keys.completedRounds(gameId, difficulty)] ?: 0) + 1
            prefs[Keys.lastPlayedAt(gameId, difficulty)] = nowMs
        }
    }

    suspend fun recordPairsResult(
        difficulty: Difficulty,
        timeMillis: Long,
        moves: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            val timeKey = Keys.bestTime(GameId.PAIRS, difficulty)
            val prevTime = prefs[timeKey]
            if (timeMillis > 0L && (prevTime == null || timeMillis < prevTime)) {
                prefs[timeKey] = timeMillis
            }
            val movesKey = Keys.bestMoves(GameId.PAIRS, difficulty)
            val prevMoves = prefs[movesKey]
            if (moves > 0 && (prevMoves == null || moves < prevMoves)) {
                prefs[movesKey] = moves
            }
            prefs[Keys.completedRounds(GameId.PAIRS, difficulty)] =
                (prefs[Keys.completedRounds(GameId.PAIRS, difficulty)] ?: 0) + 1
            prefs[Keys.lastPlayedAt(GameId.PAIRS, difficulty)] = nowMs
        }
    }

    suspend fun recordBestLength(
        gameId: GameId,
        difficulty: Difficulty? = null,
        length: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            val key = Keys.bestLength(gameId, difficulty)
            val prev = prefs[key]
            if (prev == null || length > prev) {
                prefs[key] = length
            }
            prefs[Keys.completedRounds(gameId, difficulty)] =
                (prefs[Keys.completedRounds(gameId, difficulty)] ?: 0) + 1
            prefs[Keys.lastPlayedAt(gameId, difficulty)] = nowMs
        }
    }

    suspend fun recordFollowCompleted(
        difficulty: Difficulty,
        nowMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            val diffRoundsKey = Keys.completedRounds(GameId.FOLLOW, difficulty)
            val totalRoundsKey = Keys.completedRounds(GameId.FOLLOW, null)
            prefs[diffRoundsKey] = (prefs[diffRoundsKey] ?: 0) + 1
            prefs[totalRoundsKey] = (prefs[totalRoundsKey] ?: 0) + 1
            prefs[Keys.lastPlayedAt(GameId.FOLLOW, difficulty)] = nowMs
            prefs[Keys.lastPlayedAt(GameId.FOLLOW, null)] = nowMs
        }
    }

    suspend fun recordBallAndCups(
        difficulty: Difficulty,
        consecutiveWins: Int,
        maxSwapStage: Int,
        nowMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            val streakKey = Keys.bestStreak(GameId.BALL_AND_CUPS, difficulty)
            val prevStreak = prefs[streakKey]
            if (prevStreak == null || consecutiveWins > prevStreak) {
                prefs[streakKey] = consecutiveWins
            }
            val shuffleKey = Keys.bestShuffle(GameId.BALL_AND_CUPS, difficulty)
            val prevShuffle = prefs[shuffleKey]
            if (prevShuffle == null || maxSwapStage > prevShuffle) {
                prefs[shuffleKey] = maxSwapStage
            }
            prefs[Keys.completedRounds(GameId.BALL_AND_CUPS, difficulty)] =
                (prefs[Keys.completedRounds(GameId.BALL_AND_CUPS, difficulty)] ?: 0) + 1
            prefs[Keys.lastPlayedAt(GameId.BALL_AND_CUPS, difficulty)] = nowMs
        }
    }

    suspend fun recordScrambledWord(
        solvedCount: Int,
        durationMillis: Long,
        nowMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            val scoreKey = Keys.bestScore(GameId.SCRAMBLED_WORD, null)
            val timeKey = Keys.bestTime(GameId.SCRAMBLED_WORD, null)
            val prevScore = prefs[scoreKey]
            val prevTime = prefs[timeKey]
            if (prevScore == null || solvedCount > prevScore ||
                (solvedCount == prevScore && solvedCount > 0 && (prevTime == null || durationMillis < prevTime))
            ) {
                prefs[scoreKey] = solvedCount
                if (solvedCount > 0) prefs[timeKey] = durationMillis
            }
            prefs[Keys.completedRounds(GameId.SCRAMBLED_WORD, null)] =
                (prefs[Keys.completedRounds(GameId.SCRAMBLED_WORD, null)] ?: 0) + 1
            prefs[Keys.lastPlayedAt(GameId.SCRAMBLED_WORD, null)] = nowMs
        }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class RecordKey(val gameId: GameId, val difficulty: Difficulty?)
