package com.hesamsharifi.think

import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.data.words.PersianWordBank
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.FollowShape
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.feature.games.ballandcups.BallAndCupsEngine
import com.hesamsharifi.think.feature.games.colororword.ColorOrWordEngine
import com.hesamsharifi.think.feature.games.colororword.StroopColor
import com.hesamsharifi.think.feature.games.colorsequence.ColorSequenceEngine
import com.hesamsharifi.think.feature.games.colorsequence.SequenceTapResult
import com.hesamsharifi.think.feature.games.cube.CubeEngine
import com.hesamsharifi.think.feature.games.cube.CubeRound
import com.hesamsharifi.think.feature.games.cube.CubeTapOutcome
import com.hesamsharifi.think.feature.games.finddifferent.FindDifferentEngine
import com.hesamsharifi.think.feature.games.follow.FollowGraph
import com.hesamsharifi.think.feature.games.follow.FollowWalker
import com.hesamsharifi.think.feature.games.hiddenpath.HiddenPathEngine
import com.hesamsharifi.think.feature.games.hiddenpath.HiddenPathState
import com.hesamsharifi.think.feature.games.hiddenpath.PathTapOutcome
import com.hesamsharifi.think.feature.games.middlearrow.ArrowDirection
import com.hesamsharifi.think.feature.games.middlearrow.MiddleArrowEngine
import com.hesamsharifi.think.feature.games.nextnumber.NextNumberEngine
import com.hesamsharifi.think.feature.games.nextnumber.NumberPatternRule
import com.hesamsharifi.think.feature.games.numbermemory.NumberMemoryEngine
import com.hesamsharifi.think.feature.games.numbersee.NumberSeeEngine
import com.hesamsharifi.think.feature.games.numbersee.NumberSeeTapResult
import com.hesamsharifi.think.feature.games.pairs.PairsEngine
import com.hesamsharifi.think.feature.games.pairs.PairsTapOutcome
import com.hesamsharifi.think.feature.games.quickmath.MathOp
import com.hesamsharifi.think.feature.games.quickmath.QuickMathEngine
import com.hesamsharifi.think.feature.games.scrambledword.ScrambledWordEngine
import com.hesamsharifi.think.feature.games.whatchanged.WhatsChangedEngine
import com.hesamsharifi.think.feature.games.whereobjects.WhereObjectsEngine
import com.hesamsharifi.think.feature.games.wordmemory.WordMemoryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllGameEnginesTest {

    @Test
    fun cubeEngine_generatesValidTargetsAndOutcomes() {
        assertEquals(7, CubeRound.GRID_SIZE)
        assertEquals(49, CubeRound.TOTAL_CELLS)
        for (diff in Difficulty.entries) {
            val round = CubeEngine.generateRound(diff, RandomSource.seeded(42))
            assertEquals(7, round.gridSize)
            assertEquals(CubeRound.targetCountFor(diff), round.targetCells.size)
            assertTrue(round.highlightedCells.containsAll(round.targetCells))
            assertEquals(CubeRound.highlightCount(), round.highlightedCells.size)

            var state = round
            val targets = round.targetCells.toList()
            for (i in 0 until targets.lastIndex) {
                val res = CubeEngine.onCellTap(state, targets[i])
                assertTrue(res is CubeTapOutcome.Correct)
                state = (res as CubeTapOutcome.Correct).updated
                assertFalse(res.won)
            }
            val finalRes = CubeEngine.onCellTap(state, targets.last())
            assertTrue(finalRes is CubeTapOutcome.Correct && finalRes.won)

            val nonTarget = (0 until CubeRound.TOTAL_CELLS).first { it !in round.targetCells }
            assertTrue(CubeEngine.onCellTap(round, nonTarget) is CubeTapOutcome.Wrong)
        }
    }

    @Test
    fun numberSeeEngine_enforcesAscendingOrder() {
        val board = NumberSeeEngine.generateBoard(RandomSource.seeded(7))
        assertEquals(20, board.numbers.size)
        assertEquals((1..20).toSet(), board.numbers.toSet())
        assertTrue(NumberSeeEngine.onTap(board, 2) is NumberSeeTapResult.Wrong)
        var s = board
        for (n in 1..19) {
            val r = NumberSeeEngine.onTap(s, n) as NumberSeeTapResult.Correct
            assertFalse(r.completed)
            s = r.updated
        }
        val last = NumberSeeEngine.onTap(s, 20) as NumberSeeTapResult.Correct
        assertTrue(last.completed)
    }

    @Test
    fun followGraph_allNineShapesConnectedAndNoDiagonalsOnTriangle() {
        assertEquals(320f, FollowGraph.speedDpPerSec(Difficulty.EASY))
        assertEquals(480f, FollowGraph.speedDpPerSec(Difficulty.MEDIUM))
        assertEquals(680f, FollowGraph.speedDpPerSec(Difficulty.HARD))
        val rng = RandomSource.seeded(11)
        for (shape in FollowShape.entries) {
            val graph = FollowGraph.buildNormalized(shape)
            assertEquals(shape.sides, graph.outerVertices.size)
            if (shape == FollowShape.TRIANGLE) {
                assertTrue(graph.diagonalSegments.isEmpty())
            } else {
                assertTrue(graph.diagonalSegments.isNotEmpty())
            }
            var walker = FollowWalker.initial(graph, rng)
            var prev = walker.position(graph)
            repeat(80) {
                walker = walker.advance(graph, 0.08f, rng)
                val next = walker.position(graph)
                assertTrue("Dot teleported on $shape", prev.distanceTo(next) <= 0.12f)
                prev = next
            }
            // Extreme speed single-frame step stays bounded on the graph
            val fastWalker = walker.advance(graph, 0.9f, rng)
            val fastPos = fastWalker.position(graph)
            assertTrue(fastPos.x in -1.01f..1.01f && fastPos.y in -1.01f..1.01f)
        }
    }

    @Test
    fun colorSequenceEngine_tracksCompletedLengthOnly() {
        var s = ColorSequenceEngine.startNew(RandomSource.seeded(3))
        val firstColor = s.sequence.first()
        val r1 = ColorSequenceEngine.onTap(s, firstColor) as SequenceTapResult.RoundComplete
        assertEquals(1, r1.updated.completedLength)
        s = ColorSequenceEngine.extend(r1.updated, RandomSource.seeded(4))
        assertEquals(2, s.sequence.size)
        val wrongColor = (0..3).first { it != s.sequence.first() }
        val fail = ColorSequenceEngine.onTap(s, wrongColor)
        assertTrue(fail is SequenceTapResult.Wrong)
        assertEquals(1, s.completedLength)
    }

    @Test
    fun pairsEngine_gridSizesAndMismatchLock() {
        assertEquals(12, PairsEngine.generateBoard(Difficulty.EASY).cards.size)
        assertEquals(16, PairsEngine.generateBoard(Difficulty.MEDIUM).cards.size)
        assertEquals(30, PairsEngine.generateBoard(Difficulty.HARD).cards.size)

        val s = PairsEngine.generateBoard(Difficulty.EASY, RandomSource.seeded(9))
        val c1 = s.cards[0]
        val diffCard = s.cards.first { it.symbolId != c1.symbolId }
        val o1 = PairsEngine.onCardTap(s, c1.id) as PairsTapOutcome.FirstRevealed
        val o2 = PairsEngine.onCardTap(o1.updated, diffCard.id) as PairsTapOutcome.Mismatched
        assertEquals(1, o2.updated.moves)
        val third = s.cards.first { it.id != c1.id && it.id != diffCard.id }
        assertTrue(PairsEngine.onCardTap(o2.updated, third.id) is PairsTapOutcome.Ignored)
        val cleared = PairsEngine.clearMismatch(o2.updated)
        assertFalse(cleared.isLockedForMismatch)
    }

    @Test
    fun colorOrWordEngine_scoresTextColorAndRandomizesFully() {
        val rng = RandomSource.seeded(12)
        val questions = List(60) { ColorOrWordEngine.nextQuestion(rng) }
        for (q in questions) {
            assertEquals(4, q.options.size)
            assertEquals(StroopColor.entries.toSet(), q.options.toSet())
            assertEquals(1, ColorOrWordEngine.scoreDelta(q, q.inkColor))
            val wrong = StroopColor.entries.first { it != q.inkColor }
            assertEquals(-1, ColorOrWordEngine.scoreDelta(q, wrong))
        }
        assertTrue(questions.map { it.options }.toSet().size > 1)
        assertTrue(questions.map { it.inkColor }.toSet().size == StroopColor.entries.size)
        assertTrue(questions.map { it.wordColor }.toSet().size == StroopColor.entries.size)
        assertTrue(questions.zipWithNext().any { (a, b) -> a.inkColor == b.inkColor })
    }

    @Test
    fun numberMemoryEngine_noLeadingZeroAndHardReverse() {
        val rng = RandomSource.seeded(15)
        repeat(30) {
            val n = NumberMemoryEngine.generateNumber(5, rng)
            assertEquals(5, n.length)
            assertNotEquals('0', n.first())
        }
        assertTrue(NumberMemoryEngine.isCorrect("472", "۴۷۲", Difficulty.EASY))
        assertTrue(NumberMemoryEngine.isCorrect("472", "۲۷۴", Difficulty.HARD))
        assertFalse(NumberMemoryEngine.isCorrect("472", "۴۷۲", Difficulty.HARD))
        assertFalse(NumberMemoryEngine.isCorrect("472", "47", Difficulty.EASY))
    }

    @Test
    fun whatsChangedEngine_changesStrictlyOneItemAndOneProperty() {
        val rng = RandomSource.seeded(33)
        for (diff in Difficulty.entries) {
            val q = WhatsChangedEngine.generateQuestion(diff, rng)
            assertEquals(WhatsChangedEngine.itemCountFor(diff), q.original.size)
            assertEquals(q.original.keys, q.altered.keys)
            val diffs = q.original.keys.filter { q.original[it] != q.altered[it] }
            assertEquals(1, diffs.size)
            assertEquals(q.changedCell, diffs.first())
            val o = q.original.getValue(q.changedCell)
            val a = q.altered.getValue(q.changedCell)
            val changedProps = listOf(o.shape != a.shape, o.color != a.color, o.orientation != a.orientation).count { it }
            assertEquals(1, changedProps)
        }
    }

    @Test
    fun whereObjectsEngine_queriesEveryPlacedObjectOnce() {
        val rng = RandomSource.seeded(44)
        for (diff in Difficulty.entries) {
            val r = WhereObjectsEngine.generateRound(diff, rng)
            val expectedCount = WhereObjectsEngine.objectCountFor(diff)
            assertEquals(expectedCount, r.placements.size)
            assertEquals(r.placements.values.toSet(), r.queryOrder.toSet())
            assertEquals(expectedCount, r.queryOrder.size)
        }
    }

    @Test
    fun hiddenPathEngine_pathsAreOrthogonalUniqueAndReachMaxGrid() {
        val rng = RandomSource.seeded(55)
        for (diff in Difficulty.entries) {
            val g = HiddenPathEngine.gridSizeFor(diff)
            val fullPath = HiddenPathEngine.generatePath(g, g * g, rng)
            assertEquals(g * g, fullPath.size)
            assertEquals(g * g, fullPath.toSet().size)
            for (i in 1 until fullPath.size) {
                assertTrue(HiddenPathEngine.isOrthogonallyAdjacent(fullPath[i - 1], fullPath[i], g))
            }
        }
        val state = HiddenPathState(gridSize = 4, path = listOf(0, 1))
        val s1 = HiddenPathEngine.onTap(state, 0) as PathTapOutcome.StepCorrect
        val s2 = HiddenPathEngine.onTap(s1.updated, 1) as PathTapOutcome.RoundComplete
        assertEquals(2, s2.updated.longestCompleted)
    }

    @Test
    fun ballAndCupsEngine_preservesBallIdentityThroughSwaps() {
        val rng = RandomSource.seeded(66)
        for (diff in Difficulty.entries) {
            val r = BallAndCupsEngine.generateRound(diff, BallAndCupsEngine.initialSwapsFor(diff), rng)
            assertEquals(BallAndCupsEngine.cupCountFor(diff), r.cupCount)
            val expectedFinal = r.slotOfBallAfterSwaps()
            var sim = r
            for (sw in r.swaps) sim = sim.applySwap(sw)
            assertEquals(expectedFinal, sim.currentBallSlot())
        }
        assertEquals(7, BallAndCupsEngine.nextSwapCount(5))
    }

    @Test
    fun middleArrowEngine_evaluatesExactMiddleArrow() {
        val q = MiddleArrowEngine.nextQuestion(RandomSource.seeded(77))
        assertEquals(5, q.arrows.size)
        assertEquals(1, MiddleArrowEngine.scoreDelta(q, q.arrows[2]))
        val other = ArrowDirection.entries.first { it != q.arrows[2] }
        assertEquals(-1, MiddleArrowEngine.scoreDelta(q, other))
    }

    @Test
    fun findDifferentEngine_singleTargetAndHarderLevels() {
        val q1 = FindDifferentEngine.generateQuestion(1, RandomSource.seeded(88))
        val q10 = FindDifferentEngine.generateQuestion(10, RandomSource.seeded(88))
        assertEquals(16, q1.totalCells)
        assertTrue(q1.targetIndex in 0 until 16)
        assertTrue(kotlin.math.abs(q10.targetRotationDeltaDeg) <= kotlin.math.abs(q1.targetRotationDeltaDeg))
    }

    @Test
    fun quickMathEngine_noNegativeSubtractionAndFourUniqueOptions() {
        val rng = RandomSource.seeded(99)
        for (diff in Difficulty.entries) {
            repeat(40) {
                val q = QuickMathEngine.generateQuestion(diff, rng)
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.toSet().size)
                assertTrue(q.correctAnswer in q.options)
                if (q.op == MathOp.SUB) assertTrue(q.correctAnswer >= 0)
            }
        }
    }

    @Test
    fun nextNumberEngine_allRulesProduceFourUniqueOptions() {
        val rng = RandomSource.seeded(101)
        for (rule in NumberPatternRule.entries) {
            val q = NextNumberEngine.generateForRule(rule, rng)
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.toSet().size)
            assertTrue(q.answer in q.options)
            assertTrue(q.sequence.size >= 4)
        }
        assertEquals(10, NextNumberEngine.generateSession(rng).size)
    }

    @Test
    fun wordMemoryEngine_exactDifficultyCountsAndScoring() {
        val bank = PersianWordBank.fallbackWords
        val rng = RandomSource.seeded(111)
        for (diff in Difficulty.entries) {
            val r = WordMemoryEngine.generateRound(diff, bank, rng)
            val expected = WordMemoryEngine.wordCountFor(diff)
            assertEquals(expected, r.memorizedWords.size)
            assertEquals(expected * 2, r.options.size)
            assertTrue(r.options.containsAll(r.memorizedWords))
            assertEquals(expected, r.scoreSelection(r.memorizedWords.toSet()))
        }
    }

    @Test
    fun scrambledWordEngine_acceptsValidAnagramsUsingFrequencyMultiset() {
        val words = listOf("رنگ", "گرن", "نرگ", "کتاب")
        val index = PersianWordBank.buildAnagramIndex(words)
        val puzzle = ScrambledWordEngine.buildPuzzle("رنگ", RandomSource.seeded(123))
        assertTrue(ScrambledWordEngine.isValidAnswer(puzzle, "رنگ", index))
        assertTrue(ScrambledWordEngine.isValidAnswer(puzzle, "گرن", index))
        assertTrue(ScrambledWordEngine.isValidAnswer(puzzle, "نرگ", index))
        // Arabic Kaf/Yeh normalization check
        val bookPuzzle = ScrambledWordEngine.buildPuzzle("کتاب", RandomSource.seeded(5))
        assertTrue(ScrambledWordEngine.isValidAnswer(bookPuzzle, "كتاب", index))
        assertFalse(ScrambledWordEngine.isValidAnswer(puzzle, "کتاب", index))
        assertEquals(17, GameId.entries.size)
        assertTrue(PersianUtils.isSameLetterMultiset("سیر", "ریس"))
    }
}
