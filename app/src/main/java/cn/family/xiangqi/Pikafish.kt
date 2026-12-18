package cn.family.xiangqi

import android.content.Context
import android.os.SystemClock
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val searchLock = Mutex()
private val variation = Regex("""multipv (\d+) score (cp|mate) (-?\d+).*? pv ([a-i]\d[a-i]\d)""")
private data class Limit(val lines: Int, val nodes: Int, val ms: Int, val spread: Int)
private val limits = listOf(
    Limit(10, 312_500, 350, 250),
    Limit(7, 625_000, 600, 145),
    Limit(5, 1_250_000, 1000, 80),
    Limit(3, 2_500_000, 1600, 40),
    Limit(2, 5_000_000, 2800, 15),
    Limit(1, 10_000_000, 5000, 0)
)

suspend fun bestMove(context: Context, game: Game, level: Int): Move = withContext(Dispatchers.IO) {
    searchLock.withLock {
        val file = File(context.filesDir, "pikafish-20260906.nnue")
        val expected = context.assets.openFd("pikafish.nnue").use { it.length }
        if (file.length() != expected) {
            context.assets.open("pikafish.nnue").use { input ->
                file.outputStream().use { output -> input.copyTo(output, 256 * 1024) }
            }
            check(file.length() == expected)
        }
        ensureActive()
        val engine = File(context.applicationInfo.nativeLibraryDir, "libpikafish.so")
        val process = ProcessBuilder(engine.path).directory(context.filesDir)
            .redirectErrorStream(true).start()
        try {
            val reader = process.inputStream.bufferedReader()
            val writer = process.outputStream.bufferedWriter()
            fun send(command: String) {
                writer.write(command + "\n")
                writer.flush()
            }
            val deadline = SystemClock.elapsedRealtime() + 20000
            suspend fun line(): String {
                while (!reader.ready()) {
                    check(process.isAlive && SystemClock.elapsedRealtime() < deadline) { "引擎未响应" }
                    delay(10)
                }
                ensureActive()
                return checkNotNull(reader.readLine())
            }
            send("uci")
            while (line() != "uciok") { /* 等待引擎初始化 */ }
            val limit = limits[level]
            send("setoption name EvalFile value ${file.absolutePath}")
            send("setoption name MultiPV value ${limit.lines}")
            send("isready")
            while (line() != "readyok") { /* 等待模型载入 */ }
            send("position startpos" + if (game.moves.isEmpty()) "" else " moves " + game.moves.joinToString(" "))
            send("go nodes ${limit.nodes} movetime ${limit.ms}")
            val scores = mutableMapOf<Move,Int>()
            var answer: Move
            while (true) {
                val s = line()
                if (s.startsWith("bestmove ")) {
                    answer = Move.parse(s.split(' ')[1])
                    break
                }
                val match = variation.find(s) ?: continue
                val (_,kind,value,move) = match.destructured
                val score = if (kind == "cp") value.toInt() else if (value.startsWith("-")) -100000 else 100000
                scores[Move.parse(move)] = score
            }
            check(game.board.legal(answer))
            val best = scores[answer]
            if (best == null || limit.lines == 1) answer
            else scores.filter { (m,v) -> v >= best - limit.spread && game.board.legal(m) }.keys.random()
        } finally {
            process.destroyForcibly()
            process.inputStream.close()
            process.outputStream.close()
        }
    }
}
