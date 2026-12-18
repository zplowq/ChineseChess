package cn.family.xiangqi

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log

class MoveSounds(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()
    private val place = pool.load(context, R.raw.move_tap, 1)
    private val capture = pool.load(context, R.raw.move_capture, 1)
    private val check = pool.load(context, R.raw.move_check, 1)
    private val invalid = pool.load(context, R.raw.move_invalid, 1)
    private val victory = pool.load(context, R.raw.result_win, 1)
    private val defeat = pool.load(context, R.raw.result_loss, 1)
    private var resultStream = 0
    private var voiceStream = 0
    private var tapStream = 0

    fun play(effect: MoveEffect) {
        // 录屏中的将军声已经包含落子声，整段只播一次。
        val sample = when (effect) {
            MoveEffect.CHECK -> check
            MoveEffect.CAPTURE -> capture
            MoveEffect.PLACE -> place
            else -> invalid
        }
        val voice = sample == check || sample == capture
        val previous = if (voice) voiceStream else tapStream
        if (previous != 0) pool.stop(previous)
        val id = pool.play(sample, 1f, 1f, 1, 0, 1f)
        if (voice) voiceStream = id else tapStream = id
        if (id == 0) Log.w("Xiangqi", "音效播放失败 $effect")
    }

    fun playResult(outcome: Outcome) {
        val sample = when (outcome) {
            Outcome.WIN -> victory
            Outcome.LOSS -> defeat
            Outcome.DRAW -> return
        }
        silence()
        resultStream = pool.play(sample, 1f, 1f, 1, 0, 1f)
        if (resultStream == 0) Log.w("Xiangqi", "结算音效播放失败 $outcome")
    }

    fun silence() {
        if (resultStream != 0) pool.stop(resultStream)
        resultStream = 0
        if (voiceStream != 0) pool.stop(voiceStream)
        if (tapStream != 0) pool.stop(tapStream)
        voiceStream = 0
        tapStream = 0
    }
    fun release() = pool.release()
}
