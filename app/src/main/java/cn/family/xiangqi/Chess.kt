package cn.family.xiangqi

import kotlin.math.abs

const val START = "rnbakabnr........." +
    ".c.....c.p.p.p.p.p.................." +
    "P.P.P.P.P.C.....C..........RNBAKABNR"
val names = mapOf('K' to "帅",'A' to "仕",'B' to "相",'N' to "马",'R' to "车",'C' to "炮",'P' to "兵",
    'k' to "将",'a' to "士",'b' to "象",'n' to "马",'r' to "车",'c' to "炮",'p' to "卒")
val levels = listOf("初级","简单","普通","困难","高手","大师")
val levelNotes = listOf("熟悉走法", "轻松练习", "日常对弈", "攻防进阶", "挑战强手", "全力对决")

// 始终从执红玩家的角度报告结果。长将判负不能根据最后一步的行棋方推断。
enum class Outcome(val title: String, val status: String, val seal: String) {
    WIN("恭喜你赢了", "红方胜", "胜"),
    LOSS("这局你输了", "黑方胜", "负"),
    DRAW("本局和棋", "和棋", "和");

    fun nextLevel(current: Int): Int? =
        if (this == WIN && current < levels.lastIndex) current + 1 else null
}

data class GameResult(val outcome: Outcome, val reason: String)

enum class MoveEffect(val message: String? = null) {
    PLACE, CAPTURE, CHECK, BOUNCE,
    SELF_CHECK("不能送将，请变招"),
    MUST_RESPOND("正在被将军，请应将")
}

// 回弹只借用走子动画，棋局和轮次保持原样。
data class Travel(val move: Move, val captured: Char, val check: Boolean, val slow: Boolean,
                  val returning: Boolean = false) {
    val effect get() = when {
        returning -> MoveEffect.BOUNCE
        check -> MoveEffect.CHECK
        captured != '.' -> MoveEffect.CAPTURE
        else -> MoveEffect.PLACE
    }
    val durationMs: Int get() {
        if (returning) return 230
        val dx = abs(move.from % 9 - move.to % 9)
        val dy = abs(move.from / 9 - move.to / 9)
        val distance = maxOf(dx, dy)
        return if (slow) 700 + distance * 46 else 210 + distance * 10
    }
}

data class Move(val from: Int, val to: Int) {
    private fun square(i: Int) = "${'a' + i % 9}${9 - i / 9}"
    override fun toString() = square(from) + square(to)
    companion object {
        fun parse(s: String): Move {
            require(s.matches(Regex("[a-i][0-9][a-i][0-9]")))
            fun index(i: Int) = ('9' - s[i+1]) * 9 + (s[i] - 'a')
            return Move(index(0), index(2))
        }
    }
}

data class Board(val cells: String = START, val red: Boolean = true) {
    fun owns(i: Int) = cells[i] != '.' && cells[i].isUpperCase() == red
    fun after(m: Move): Board {
        val next = cells.toCharArray()
        next[m.to] = cells[m.from]
        next[m.from] = '.'
        return Board(next.concatToString(), !red)
    }

    private fun attacks(i: Int, j: Int): Boolean {
        if (i == j) return false
        val a = i % 9
        val b = i / 9
        val x = j % 9
        val y = j / 9
        val dx = abs(x - a)
        val dy = abs(y - b)
        val south = cells[i].isUpperCase()
        val palace = x in 3..5 && (if (south) y >= 7 else y <= 2)
        val piece = cells[i].uppercaseChar()
        return when (piece) {
            'P' -> (dx == 0 && y - b == (if (south) -1 else 1)) ||
                (dy == 0 && dx == 1 && (if (south) b <= 4 else b >= 5))
            'N' -> dx * dy == 2 && cells[i + (x-a)/2 + 9*((y-b)/2)] == '.'
            'B' -> dx == 2 && dy == 2 && (y >= 5) == south && cells[(i+j)/2] == '.'
            'A' -> palace && dx == 1 && dy == 1
            'K','R','C' -> {
                if (piece == 'K' && cells[j].uppercaseChar() != 'K')
                    return palace && dx + dy == 1
                if (dx * dy != 0 || (piece == 'K' && dx != 0)) return false
                val step = if (dx == 0) 9 else 1
                val screens = ((minOf(i,j)+step) until maxOf(i,j) step step).count { cells[it] != '.' }
                screens == (if (piece == 'C' && cells[j] != '.') 1 else 0)
            }
            else -> false
        }
    }

    fun inCheck(side: Boolean = red): Boolean {
        val k = cells.indexOf(if (side) 'K' else 'k')
        return k < 0 || cells.indices.any { cells[it] != '.' && cells[it].isUpperCase() != side && attacks(it,k) }
    }
    private fun canReach(m: Move) = owns(m.from) && !owns(m.to) &&
        cells[m.to].uppercaseChar() != 'K' && attacks(m.from,m.to)
    fun legal(m: Move) = canReach(m) && !after(m).inCheck(red)

    // 只在玩家点选落点时区分错误原因，枚举合法着法时不额外检查当前局面。
    fun rejection(m: Move): MoveEffect? = when {
        !canReach(m) -> MoveEffect.BOUNCE
        !after(m).inCheck(red) -> null
        inCheck() -> MoveEffect.MUST_RESPOND
        else -> MoveEffect.SELF_CHECK
    }
    fun targets(i: Int) = cells.indices.filter { legal(Move(i,it)) }
    fun hasMove() = cells.indices.any { i -> owns(i) && cells.indices.any { legal(Move(i,it)) } }
}

data class Game(val moves: List<Move> = emptyList(), val positions: List<Board> = listOf(Board())) {
    val board get() = positions.last()
    fun roundNumber(finished: Boolean): Int =
        if (finished) (moves.size + 1) / 2 else moves.size / 2 + 1
    fun lastTravel(slow: Boolean): Travel {
        val move = moves.last()
        return Travel(move, positions[positions.lastIndex-1].cells[move.to], board.inCheck(), slow)
    }
    fun play(m: Move): Game {
        require(board.legal(m))
        return Game(moves + m, positions + board.after(m))
    }
    fun undo(): Game {
        // 电脑已应手时一起撤回，否则只撤回玩家刚走的一步。
        val count = if (board.red) 2 else 1
        return if (moves.size < count) this else Game(moves.dropLast(count), positions.dropLast(count))
    }
    fun result(): GameResult? {
        if (!board.hasMove()) {
            val loser = if (board.red) "红方" else "黑方"
            val reason = if (board.inCheck()) "被将死" else "无棋可走"
            return GameResult(if (board.red) Outcome.LOSS else Outcome.WIN, loser + reason)
        }
        val repeats = positions.indices.filter { positions[it] == board }.takeLast(3)
        if (repeats.size < 3) return null
        fun checks(side: Boolean) = ((repeats.first()+1)..repeats.last()).all {
            positions[it].red == side || positions[it].inCheck()
        }
        return when {
            checks(true) && !checks(false) -> GameResult(Outcome.LOSS, "红方长将判负")
            checks(false) && !checks(true) -> GameResult(Outcome.WIN, "黑方长将判负")
            else -> GameResult(Outcome.DRAW, "同一局面出现三次")
        }
    }
    companion object {
        fun restore(record: String): Game = record.split(' ').filter { it.isNotBlank() }
            .fold(Game()) { game, s -> game.play(Move.parse(s)) }
    }
}
