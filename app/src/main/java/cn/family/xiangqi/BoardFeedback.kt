package cn.family.xiangqi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import kotlin.math.*

// 同一条违规提示可以连续触发，每次从头计时。
class BoardNotice(val effect: MoveEffect)

@Composable
fun BoardFeedback(notice: BoardNotice, onFinish: (BoardNotice) -> Unit) {
    val message = notice.effect.message
    val clock = remember(notice) { Animatable(0f) }
    val duration = if (message != null) 1500 else 1520
    LaunchedEffect(notice) {
        clock.animateTo(duration.toFloat(), tween(duration, easing = LinearEasing))
        onFinish(notice)
    }
    Canvas(Modifier.fillMaxSize().graphicsLayer {
        alpha = ((duration-clock.value) / if (message == null) 330f else 150f).coerceIn(0f,1f)
    }.semantics {
        contentDescription = message ?: if (notice.effect == MoveEffect.CHECK) "将军" else "吃"
        liveRegion = LiveRegionMode.Polite
    }) {
        val d = size.width / boardWidth
        if (message != null) {
            val box = Size(size.width*.94f, d*1.38f)
            val top = center-Offset(box.width,box.height)*.5f
            drawRoundRect(Color(0xe539332d),top,box,CornerRadius(.18f*d))
            drawRoundRect(Color(0x80876343),top,box,CornerRadius(.18f*d),Stroke(.026f*d))
            label(message,center,.44f*d,Paper,false)
        } else {
            val ms = clock.value-105f
            if (ms < 0f) return@Canvas
            val enter = (ms/165f).coerceIn(0f,1f)
            val rush = (1f-enter)*(1f-enter)
            val flash = (1f-abs(ms-145f)/155f).coerceAtLeast(0f)
            translate(center.x,center.y) {
                scale(d/100f,d/100f,Offset.Zero) {
                    inkRing(enter)
                    val check = notice.effect == MoveEffect.CHECK
                    val zoom = 1f+.68f*rush
                    scale(zoom,zoom,Offset.Zero) {
                        if (check) {
                            brushWord(jiang,-161f,-95f,1.76f,rush)
                            brushWord(jun,-5f,-68f,1.68f,rush)
                        } else brushWord(chi,-104f,-102f,2.08f,rush)
                    }
                    if (flash > 0f) glint(Offset(if (check) 115f else 74f,72f),flash)
                }
            }
        }
    }
}

private fun path(data: String) = PathParser().parsePathString(data).toPath()

// 手写笔画以 100 × 100 为字框，粗细和收锋直接由轮廓控制。
private val chi = path("""
    M3 35 Q8 34 14 37 L29 30 Q34 27 41 34 L32 56 Q38 59 33 62 L17 66
    Q14 74 10 67 L7 46 Z M15 43 L17 59 L25 55 L29 38 Z
    M50 4 Q56 3 64 11 L53 24 Q75 17 81 13 Q94 14 90 21
    Q78 26 52 31 L48 30 Q41 38 32 42 Q48 19 50 4 Z
    M42 44 Q52 45 71 36 Q78 32 85 41 Q53 71 55 79
    Q58 86 84 76 Q90 72 94 57 L96 75 Q102 83 91 87
    Q64 98 48 90 Q33 82 65 48 L50 54 Q44 53 42 44 Z
""").apply { fillType = PathFillType.EvenOdd }

private val jiang = path("""
    M19 11 Q23 6 33 13 L30 78 Q29 95 23 97 Q19 91 20 79 L23 22 Z
    M3 22 Q20 25 20 38 Q15 42 10 34 Z
    M1 66 Q8 64 24 45 L23 54 L9 76 Q3 75 1 66 Z
    M57 3 Q65 4 68 10 L61 17 L82 10 Q89 8 94 17 L84 24
    Q64 45 33 49 Q47 42 57 34 L47 31 L34 36 Q53 17 57 3 Z
    M51 28 L62 30 L74 19 L56 24 Z
    M32 58 Q53 57 88 45 Q97 43 99 51 Q68 56 41 65 Q36 65 32 58 Z
    M63 42 Q72 39 77 44 L78 84 Q78 94 70 98 L53 82 L66 84
    Q69 84 68 76 L67 53 Z
    M41 67 Q57 66 57 78 Q54 83 49 77 Z
""")

private val jun = path("""
    M12 13 Q19 15 19 21 Q51 11 82 6 Q89 4 98 15 L75 29
    L81 15 Q44 20 19 29 Q16 41 8 42 Q5 38 9 29 Z
    M20 37 Q41 35 71 25 Q82 24 82 31 L29 44 Q23 44 20 37 Z
    M41 24 Q44 21 53 27 Q50 35 34 54 Q60 49 70 45 Q78 46 78 52
    Q47 58 26 66 Q21 66 19 58 Q35 42 41 24 Z
    M3 73 Q32 71 82 58 Q94 55 99 65 Q74 64 15 81 Q7 81 3 73 Z
    M49 40 Q55 38 61 43 L57 87 Q54 99 49 99 Q45 96 47 84 L51 49 Z
""")

private val ring = path("""
    M-99 58 C-151 -30 -76 -126 13 -116 C96 -111 137 -30 104 47
    Q116 -20 75 -48 C138 48 42 139 -42 106 Q-105 86 -115 10
    Q-86 88 -21 84 Q-100 54 -85 -24 Q-102 6 -99 58 Z
""")

private fun DrawScope.inkRing(enter: Float) {
    val black = Color(0xff100b09)
    rotate(-32f*(1f-enter),Offset.Zero) {
        drawPath(ring,black,alpha=.96f*enter)
        for (i in 0..8) {
            val r = 100f+i*2.5f
            drawArc(black,100f+i*4f,225f-i*13f,false,Offset(-r,-r),
                Size(2*r,2*r),alpha=enter*(.8f-i*.08f),style=Stroke(if (i%3==0) 3f else 1f))
        }
    }
    for (i in 0..16) {
        val a = i*2.4f
        val reach = (112f+(i*13%41))*(.7f+.3f*enter)
        drawCircle(black,when(i) { 1,9 -> 7f; 4,6 -> 4f; else -> 1.6f },
            Offset(cos(a),sin(a))*reach,alpha=enter)
    }
}

private val gold = Brush.linearGradient(listOf(Color.White,Color(0xffffedac),
    Color(0xffe0b360),Color(0xfffff5d9)),Offset(20f,18f),Offset(63f,94f))

private fun DrawScope.brushWord(glyph: Path, x: Float, y: Float, factor: Float, rush: Float) {
    translate(x,y) {
        scale(factor,factor,Offset.Zero) {
            val opacity = 1f-.72f*rush
            translate(2f,3f) {
                drawPath(glyph,Color(0xff341504),alpha=.85f*opacity,style=Stroke(3f,join=StrokeJoin.Round))
                drawPath(glyph,Color(0xff341504),alpha=.9f*opacity)
            }
            drawPath(glyph,Color(0xfffff5de),alpha=opacity,style=Stroke(1.1f,join=StrokeJoin.Round))
            drawPath(glyph,gold,alpha=opacity)
            if (rush > .01f) for (i in 1..4) {
                val s = 1f+i*.09f*rush
                scale(s,s,Offset(50f,50f)) { drawPath(glyph,gold,alpha=.16f*rush) }
            }
        }
    }
}

private fun DrawScope.glint(p: Offset, strength: Float) {
    drawCircle(Brush.radialGradient(listOf(Color.White,Color(0x66ffe5a5),
        Color.Transparent),p,64f),64f,p,alpha=strength)
    rotate(-18f,p) {
        for (axis in listOf(Offset(42f,0f),Offset(0f,30f))) {
            drawLine(Color.White,p-axis*strength,p+axis*strength,2.8f,alpha=strength)
        }
    }
}
