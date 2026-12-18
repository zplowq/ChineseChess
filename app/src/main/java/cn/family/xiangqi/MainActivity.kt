package cn.family.xiangqi

import android.app.Application
import android.os.Bundle
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

private val android.content.Context.store by preferencesDataStore("xiangqi")
private val recordKey = stringPreferencesKey("moves")
private val levelKey = intPreferencesKey("difficulty")
private val soundKey = booleanPreferencesKey("move_sounds")
private val vibrationKey = booleanPreferencesKey("check_vibration")

private data class SavedMatch(val game: Game, val level: Int)

class Match(app: Application) : AndroidViewModel(app) {
    private val sounds = MoveSounds(app)
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        app.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Vibrator::class.java)
    }
    var notice by mutableStateOf<BoardNotice?>(null)
        private set
    var vibrationEnabled by mutableStateOf(true)
        private set
    var soundEnabled by mutableStateOf(true)
        private set
    var travel by mutableStateOf<Travel?>(null)
        private set
    var game by mutableStateOf(Game())
        private set
    var level by mutableIntStateOf(2)
        private set
    var selected by mutableStateOf<Int?>(null)
        private set
    var hint by mutableStateOf<Move?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    // 在首页误选难度后直接返回，仍能继续原来的这盘棋。
    private var previous: SavedMatch? = null
    var thinking by mutableStateOf(false)
        private set
    var problem by mutableStateOf(false)
        private set
    var saveFailed by mutableStateOf(false)
        private set
    var result by mutableStateOf<GameResult?>(null)
        private set
    var showResult by mutableStateOf(false)
        private set
    private var pendingResultSound: Outcome? = null
    private var job: Job? = null
    private var visible = false
    val aiTurn get() = playing && !game.board.red && result == null
    val round get() = game.roundNumber(finished = result != null)
    val canReplay get() = playing && game.moves.isNotEmpty() && travel == null && !aiTurn && !thinking

    init {
        viewModelScope.launch {
            try {
                val data = app.store.data.first()
                level = (data[levelKey] ?: 2).coerceIn(levels.indices)
                soundEnabled = data[soundKey] ?: true
                vibrationEnabled = data[vibrationKey] ?: true
                val restored = withContext(Dispatchers.Default) { Game.restore(data[recordKey].orEmpty()) }
                game = restored
                result = game.result()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                saveFailed = true
            }
            loaded = true
        }
    }
    fun startGame(difficulty: Int) {
        if (!loaded || playing) return
        beginGame(difficulty)
    }
    private fun beginGame(difficulty: Int) {
        if (game.moves.isNotEmpty()) previous = SavedMatch(game, level)
        level = difficulty
        playing = true
        restart()
    }
    fun rematch(advance: Boolean) {
        val finished = result ?: return
        val difficulty = if (advance) (finished.outcome.nextLevel(level) ?: return) else level
        beginGame(difficulty)
    }
    // 只在本局结束后首次展示弹窗时播放，查看旧终局或再次打开结果时保持安静。
    fun onResultShown() {
        val outcome = pendingResultSound ?: return
        pendingResultSound = null
        if (visible && soundEnabled && showResult) sounds.playResult(outcome)
    }
    fun reviewBoard() {
        showResult = false
        pendingResultSound = null
        sounds.silence()
    }
    fun viewResult() { if (result != null) showResult = true }
    fun continueGame() {
        if (!loaded || playing || game.moves.isEmpty()) return
        playing = true
        resumePlay()
    }
    fun goHome() {
        playing = false
        showResult = false
        stop()
        travel = null
        selected = null
        hint = null
        previous?.let {
            game = it.game
            level = it.level
            result = game.result()
            previous = null
        }
    }
    private fun save() {
        val snapshot = previous ?: SavedMatch(game, level)
        val record = snapshot.game.moves.joinToString(" ")
        val sound = soundEnabled
        val vibration = vibrationEnabled
        viewModelScope.launch {
            try {
                getApplication<Application>().store.edit {
                    it[recordKey] = record
                    it[levelKey] = snapshot.level
                    it[soundKey] = sound
                    it[vibrationKey] = vibration
                }
                saveFailed = false
            } catch (_: java.io.IOException) { saveFailed = true }
        }
    }
    fun visibility(active: Boolean) {
        visible = active
        if (!active) {
            stop()
            travel = null
        } else resumePlay()
    }
    override fun onCleared() {
        sounds.release()
        super.onCleared()
    }
    fun toggleSounds() {
        soundEnabled = !soundEnabled
        if (!soundEnabled) sounds.silence()
        save()
    }
    fun toggleVibration() {
        vibrationEnabled = !vibrationEnabled
        save()
    }
    fun previewCheck() {
        if (visible && travel == null && !thinking && notice == null) feedback(MoveEffect.CHECK)
    }
    fun finishNotice(completed: BoardNotice) {
        if (notice === completed) notice = null
    }
    private fun feedback(effect: MoveEffect) {
        if (!visible) return
        if (soundEnabled) sounds.play(effect)
        notice = when (effect) {
            MoveEffect.PLACE, MoveEffect.BOUNCE -> null
            else -> BoardNotice(effect)
        }
        if (effect == MoveEffect.CHECK && vibrationEnabled && vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createOneShot(135L, 210))
        }
    }
    fun replay() {
        if (!canReplay) return
        selected = null
        hint = null
        notice = null
        travel = game.lastTravel(slow = true)
    }
    fun landed(step: Travel) {
        if (travel !== step) return
        travel = null
        // 慢放在落定时播报，正常对弈在起步时已播报。
        if (step.slow) feedback(step.effect)
        resumePlay()
    }
    private fun resumePlay() {
        if (loaded && visible && aiTurn && !thinking && travel == null) search()
    }
    private fun stop() {
        job?.cancel()
        pendingResultSound = null
        notice = null
        sounds.silence()
        thinking = false
        problem = false
    }
    private fun update(next: Game, animate: Boolean = false) {
        notice = null
        selected = null
        hint = null
        game = next
        if (next.moves.isNotEmpty()) previous = null
        travel = if (animate) next.lastTravel(slow = false) else null
        travel?.let { feedback(it.effect) }
        result = next.result()
        showResult = result != null && animate
        pendingResultSound = if (showResult) result?.outcome else null
        save()
        resumePlay()
    }
    fun restart() {
        stop()
        update(Game())
    }
    fun undo() {
        stop()
        update(game.undo())
    }
    fun tap(i: Int) {
        if (!loaded || !playing || aiTurn || result != null || travel != null) return
        if (thinking || problem) stop()
        hint = null
        val from = selected
        if (game.board.owns(i)) {
            selected = if (from == i) null else i
            if (notice?.effect?.message != null) notice = null
            return
        }
        if (from == null) return
        val move = Move(from, i)
        val rejection = game.board.rejection(move)
        if (rejection == null) {
            update(game.play(move), animate = true)
        } else {
            if (rejection == MoveEffect.BOUNCE) {
                travel = Travel(move, '.', check = false, slow = false, returning = true)
            }
            feedback(rejection)
        }
    }
    fun search() {
        if (!playing || thinking || !loaded || result != null || travel != null) return
        val play = aiTurn
        val before = game
        val strength = if (play) level else 5
        problem = false
        hint = null
        selected = null
        thinking = true
        job = viewModelScope.launch {
            try {
                val start = android.os.SystemClock.elapsedRealtime()
                val choice = bestMove(getApplication(), before, strength)
                if (play) {
                    val pause = if (notice != null) 1300L else 650L
                    delay((pause - (android.os.SystemClock.elapsedRealtime() - start)).coerceAtLeast(0))
                }
                ensureActive()
                thinking = false
                if (play) update(before.play(choice), animate = true)
                else {
                    hint = choice
                    selected = choice.from
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e("Xiangqi", "引擎运行失败", e)
                thinking = false
                problem = true
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    private val match: Match by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Red, surface = Paper, onSurface = Ink)) {
                ChessScreen(match)
            }
        }
    }
    override fun onStart() { super.onStart(); match.visibility(true) }
    override fun onStop() { match.visibility(false); super.onStop() }
}
