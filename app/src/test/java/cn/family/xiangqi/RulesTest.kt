package cn.family.xiangqi

import org.junit.Assert.*
import org.junit.Test

class RulesTest {
    @Test fun blackHorseCheckEndsOnResponse() {
        val start = board(46 to 'n').copy(red=false)
        val checked = Game(positions=listOf(start)).play(Move(46,65))
        assertTrue(checked.lastTravel(slow = true).check)
        assertFalse(checked.play(Move(84,75)).lastTravel(slow = false).check)
    }
    @Test fun landingAndSlowReplay() {
        val game = Game.restore("e3e4 h9g7")
        val normal = game.lastTravel(false)
        val replay = game.lastTravel(true)
        assertEquals(Move.parse("h9g7"), replay.move)
        assertEquals('.', normal.captured)
        assertFalse(normal.check)
        assertEquals(MoveEffect.PLACE, normal.effect)
        assertTrue(normal.durationMs in 200..300)
        assertTrue(replay.durationMs > normal.durationMs)
        assertEquals(2,game.moves.size)
    }
    @Test fun captureAndCheckCanCoincide() {
        val capture = Game.restore("h2h9").lastTravel(false)
        assertEquals('n', capture.captured)
        assertFalse(capture.check)
        assertEquals(MoveEffect.CAPTURE, capture.effect)
        for (target in listOf('.', 'p')) {
            val start = board(9 to 'R',13 to target)
            val travel = Game(positions=listOf(start)).play(Move(9,13)).lastTravel(false)
            assertTrue(travel.check)
            assertEquals(MoveEffect.CHECK, travel.effect)
            assertEquals(target, travel.captured)
        }
    }
    @Test fun illegalMovesHaveDistinctFeedback() {
        val sideways = Move(57,58)
        assertEquals(MoveEffect.SELF_CHECK, board(3 to 'r',57 to 'R').rejection(sideways))
        val inCheck = board(3 to 'r',56 to 'R')
        assertEquals(MoveEffect.MUST_RESPOND, inCheck.rejection(Move(56,55)))
        assertNull(inCheck.rejection(Move(56,57)))
        assertEquals(MoveEffect.BOUNCE, inCheck.rejection(Move(56,66)))
        val bounce = Travel(Move(56,66), '.', check=false, slow=false, returning=true)
        assertEquals(MoveEffect.BOUNCE, bounce.effect)
        assertTrue(bounce.durationMs in 200..250)
    }
    @Test fun feedbackAgreesWithLegalMoves() {
        for (position in Game.restore("h2e2 h9g7").positions) {
            for (i in position.cells.indices.filter(position::owns)) {
                for (j in position.cells.indices) {
                    val move = Move(i,j)
                    assertEquals(position.legal(move),position.rejection(move) == null)
                }
            }
        }
    }
    private fun board(vararg pieces: Pair<Int, Char>): Board {
        val cells = CharArray(90) { '.' }
        cells[4] = 'k'
        cells[84] = 'K'
        for ((i,c) in pieces) cells[i] = c
        return Board(cells.concatToString())
    }
    @Test fun startPositionAndPerft() {
        fun count(b: Board, depth: Int): Int = if (depth==0) 1 else
            b.cells.indices.filter { b.owns(it) }.sumOf { i ->
                b.targets(i).sumOf { j -> count(b.after(Move(i,j)),depth-1) }
            }
        assertEquals(90,START.length)
        assertEquals(44,count(Board(),1))
        assertEquals(1920,count(Board(),2))
    }
    @Test fun horseLegAndElephantEye() {
        assertTrue(board(60 to 'N').legal(Move(60,43)))
        assertFalse(board(60 to 'N',51 to 'P').legal(Move(60,43)))
        assertTrue(board(65 to 'B').legal(Move(65,45)))
        assertFalse(board(65 to 'B',55 to 'P').legal(Move(65,45)))
        assertFalse(board(45 to 'B').legal(Move(45,29)))
    }
    @Test fun cannonNeedsOneScreen() {
        assertFalse(board(63 to 'C',9 to 'r').legal(Move(63,9)))
        assertTrue(board(63 to 'C',9 to 'r',45 to 'P').legal(Move(63,9)))
        assertFalse(board(63 to 'C',9 to 'r',45 to 'P',18 to 'p').legal(Move(63,9)))
    }
    @Test fun facingKingsAndSelfCheck() {
        assertFalse(board(85 to 'K',84 to '.',40 to 'R').legal(Move(40,41)))
        assertFalse(board(3 to 'r',57 to 'R').legal(Move(57,58)))
        assertTrue(board(3 to 'r').inCheck())
    }
    @Test fun palaceAndRiver() {
        assertFalse(board().legal(Move(84,83)))
        assertTrue(board(39 to 'P').legal(Move(39,38)))
        assertFalse(board(48 to 'P').legal(Move(48,47)))
    }
    @Test fun historyAndUndo() {
        val g = Game.restore("h2e2 h9g7")
        assertEquals("h2e2 h9g7",g.moves.joinToString(" "))
        assertEquals(Game(),g.undo())
        assertEquals(Game(),Game.restore("h2e2").undo())
        assertEquals(g,g.play(Move.parse("a3a4")).undo())
        assertEquals(Game(),Game().undo())
    }
    @Test fun repetition() {
        val game = Game.restore("b0c2 b9c7 c2b0 c7b9 b0c2 b9c7 c2b0 c7b9")
        assertEquals(Outcome.DRAW, game.result()?.outcome)
        assertEquals(4, game.roundNumber(finished=true))
        assertNull(game.undo().result())
    }
    @Test fun bothSidesCanBeCheckmated() {
        val win = Game(positions=listOf(board(0 to 'R',9 to 'R').copy(red=false)))
        val loss = Game(positions=listOf(board(81 to 'r',72 to 'r')))
        assertEquals(GameResult(Outcome.WIN,"黑方被将死"),win.result())
        assertEquals(GameResult(Outcome.LOSS,"红方被将死"),loss.result())
        assertNull(Game().result())
    }
    @Test fun perpetualCheckLosesForTheCheckingSide() {
        fun repeatTwice(start: Board, cycle: List<Move>) =
            (cycle + cycle).fold(Game(positions=listOf(start))) { game, move -> game.play(move) }
        val redChecks = repeatTwice(board(23 to 'R'),
            listOf(Move(23,22),Move(4,5),Move(22,23),Move(5,4)))
        val blackChecks = repeatTwice(board(73 to 'r').copy(red=false),
            listOf(Move(73,82),Move(84,75),Move(82,73),Move(75,84)))
        assertEquals(Outcome.LOSS,redChecks.result()?.outcome)
        assertEquals(Outcome.WIN,blackChecks.result()?.outcome)
    }
    @Test fun onlyWinsBelowMasterOfferTheNextDifficulty() {
        for (i in levels.indices) {
            assertNull(Outcome.DRAW.nextLevel(i))
            assertNull(Outcome.LOSS.nextLevel(i))
            if (i < levels.lastIndex) assertEquals(i+1,Outcome.WIN.nextLevel(i))
            else assertNull(Outcome.WIN.nextLevel(i))
        }
    }
    @Test fun lastMoveDoesNotAddAnExtraRound() {
        val g = Game.restore("h2e2 h9g7")
        assertEquals(1,g.roundNumber(finished=true))
        assertEquals(2,g.roundNumber(finished=false))
        assertEquals(2,g.play(Move.parse("a3a4")).roundNumber(finished=true))
    }
    @Test fun stalemate() {
        val b = board(12 to 'R',14 to 'R').copy(red=false)
        assertFalse(b.inCheck())
        assertFalse(b.hasMove())
        assertEquals(GameResult(Outcome.WIN,"黑方无棋可走"),Game(positions=listOf(b)).result())
    }
}
