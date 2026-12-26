package com.hesamsharifi.think

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.datastore.ThinkPreferencesRepository
import com.hesamsharifi.think.data.words.PersianWordBank
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.FollowShape
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThinkRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun appName_isThink() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Think", context.getString(R.string.app_name))
    }

    @Test
    fun bundledPersianWordBank_hasAtLeast300UniqueSingleTokenWords() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val words = PersianWordBank.loadWords(context)
        assertTrue(
            "Expected >= 300 unique normalized Persian words, found ${words.size}",
            words.size >= 300
        )
        assertEquals(words.size, words.toSet().size)
        assertTrue(words.none { it.any { ch -> ch.isWhitespace() } })
    }

    @Test
    fun dataStoreRepository_persistsSettingsTutorialFlagsAndIndependentPairsRecords() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(testScheduler),
            produceFile = { tempFolder.newFile("think_test.preferences_pb") }
        )
        val repo = ThinkPreferencesRepository(dataStore)

        repo.setThemeMode(ThemeMode.DARK)
        repo.setSoundEnabled(false)
        repo.setVibrationEnabled(false)
        repo.markTutorialSeen(GameId.CUBE)
        repo.setLastFollowSelection(Difficulty.MEDIUM, FollowShape.PENTAGON)

        val settings = repo.settingsFlow.first()
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(false, settings.soundEnabled)
        assertEquals(false, settings.vibrationEnabled)
        assertTrue(settings.hasSeenTutorial(GameId.CUBE))
        assertEquals(Difficulty.MEDIUM, settings.difficultyFor(GameId.FOLLOW))
        assertEquals(FollowShape.PENTAGON, settings.lastFollowShape)

        // Pairs stores bestTime and bestMoves independently
        repo.recordPairsResult(Difficulty.EASY, timeMillis = 20_000L, moves = 18)
        repo.recordPairsResult(Difficulty.EASY, timeMillis = 12_000L, moves = 24)
        repo.recordPairsResult(Difficulty.EASY, timeMillis = 30_000L, moves = 14)

        val records = repo.allRecordsFlow.first()
        val pairsEasy = records[RecordKey(GameId.PAIRS, Difficulty.EASY)]!!
        assertEquals(12_000L, pairsEasy.bestTimeMillis)
        assertEquals(14, pairsEasy.bestMoves)
        assertEquals(3, pairsEasy.completedRounds)

        // Follow tracks total and per-difficulty completed rounds
        repo.recordFollowCompleted(Difficulty.EASY)
        repo.recordFollowCompleted(Difficulty.HARD)
        val afterFollow = repo.allRecordsFlow.first()
        assertEquals(2, afterFollow[RecordKey(GameId.FOLLOW, null)]?.completedRounds)
        assertEquals(1, afterFollow[RecordKey(GameId.FOLLOW, Difficulty.HARD)]?.completedRounds)
    }

    @Test
    fun brandedSplashAndIconResources_resolveCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val splashBg = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.bg_splash_gradient)
        val brandIcon = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_think_brand)
        val launcherIcon = androidx.core.content.ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
        val roundIcon = androidx.core.content.ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)
        assertTrue("Splash gradient background must resolve", splashBg != null)
        assertTrue("Brand icon drawable must resolve", brandIcon != null)
        assertTrue("Launcher icon mipmap must resolve", launcherIcon != null)
        assertTrue("Round launcher icon mipmap must resolve", roundIcon != null)
        assertTrue(
            "Splash duration should be around 1.1 seconds",
            com.hesamsharifi.think.core.ui.ThinkMotion.SPLASH_TOTAL_MS in 1000L..1250L
        )
    }
}
