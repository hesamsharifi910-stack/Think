package com.hesamsharifi.think

import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.GameCatalog
import com.hesamsharifi.think.domain.model.GameCategory
import com.hesamsharifi.think.domain.model.GameId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianAndCatalogTest {

    @Test
    fun persianDigits_convertsWithoutCorruptingOperatorsOrDecimals() {
        assertEquals("۱۲ + ۳۴.۵ = ۴۶.۵", PersianUtils.toPersianDigits("12 + 34.5 = 46.5"))
        assertEquals("1234567890", PersianUtils.toAsciiDigits("۱۲۳۴۵۶۷۸۹۰"))
        assertEquals("45", PersianUtils.parseUnsignedDigits("۴۵"))
    }

    @Test
    fun persianNormalization_unifiesArabicYehKafAndStripsDiacritics() {
        val arabic = "كِتَابِ\u200Cي"
        val persian = PersianUtils.normalizePersianWord(arabic)
        assertEquals("کتابی", persian)
    }

    @Test
    fun catalog_hasAll17GamesExactlyOnceInFourCategories() {
        assertEquals(4, GameCategory.entries.size)
        assertEquals(17, GameCatalog.allGames.size)
        assertEquals(GameId.entries.toSet(), GameCatalog.allGames.map { it.id }.toSet())
        assertEquals(7, GameCatalog.gamesIn(GameCategory.MEMORY).size)
        assertEquals(5, GameCatalog.gamesIn(GameCategory.FOCUS).size)
        assertEquals(3, GameCatalog.gamesIn(GameCategory.SPEED).size)
        assertEquals(2, GameCatalog.gamesIn(GameCategory.LOGIC_AND_WORDS).size)
    }

    @Test
    fun tutorials_existForAll17GamesWithCompleteContent() {
        val all = GameTutorialRepository.allTutorials()
        assertEquals(17, all.size)
        for (t in all) {
            assertTrue(t.titleFa.isNotBlank())
            assertTrue(t.objectiveFa.isNotBlank())
            assertTrue(t.stepsFa.isNotEmpty())
            assertTrue(t.winConditionFa.isNotBlank())
            assertTrue(t.endConditionFa.isNotBlank())
            assertTrue(t.exampleCaptionFa.isNotBlank())
        }
    }
}
