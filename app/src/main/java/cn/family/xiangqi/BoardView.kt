package cn.family.xiangqi

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

val Red = Color(0xffa32c20)
val Ink = Color(0xff34231a)
val Paper = Color(0xfffff6e4)
private val line = Color(0xff73401f)
private val teal = Color(0xff00665b)
private val trail = Color(0xff174e80)
// 外沿保留抬起棋子所需的半径，棋子、动效和点击区共用同一个比例。
internal const val margin = 0.64f
internal const val boardWidth = 8 + 2 * margin
internal const val boardHeight = 9 + 2 * margin

internal fun DrawScope.label(text: String, center: Offset, height: Float, color: Color, bold: Boolean) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        textSize = height
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }
    drawContext.canvas.nativeCanvas.drawText(text, center.x, center.y - (paint.ascent()+paint.descent())/2, paint)
}

internal fun DrawScope.disk(p: Offset, d: Float, piece: Char) {
    val r = .462f*d
    val shade = if (piece.isUpperCase()) Color(0xffa31710) else Color(0xff221d18)
    val down = Offset(0f, .085f*r)
    drawCircle(Color(0x55331c0a), r*1.045f, p + down*1.6f)
    drawCircle(Color(0xff6f3916), r, p+down)
    drawCircle(Color(0xffc4833f), r*.98f, p+down*.75f)
    drawCircle(Brush.linearGradient(listOf(Color(0xfffff5c9),Color(0xffdca557)),p-Offset(r,r),p+Offset(r,r)),r,p)
    drawCircle(Color(0xff81481f), r, p, style=Stroke(r*.037f))
    drawCircle(Color(0xffffedb7),r*.905f,p,style=Stroke(r*.045f))
    drawCircle(Brush.radialGradient(listOf(Color(0xfffff0c6),Color(0xffffdc96)),p-Offset(0f,.27f*r),1.25f*r),.845f*r,p)
    drawCircle(shade,.846f*r,p,style=Stroke(.042f*r))
    label(names.getValue(piece),p+down*.4f,r*1.33f,Color(0xfffff7da),true)
    label(names.getValue(piece),p,r*1.33f,shade,true)
}

private fun DrawScope.wood(d: Float) {
    val w = size.width
    val h = size.height
    val radius = CornerRadius(d*.23f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xff8c4a24),Color(0xff4b2413))), cornerRadius=radius)
    fun inset(k: Float) = Offset(d*k,d*k)
    fun rect(k: Float) = Size(w-2*d*k,h-2*d*k)
    drawRoundRect(Color(0xffefbf78),inset(.055f),rect(.055f),CornerRadius(.17f*d),Stroke(.018f*d))
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xffe3a865),Color(0xfff5c988),Color(0xfff8d599),
        Color(0xfff3c484),Color(0xffe3a862))),inset(.12f),rect(.12f),CornerRadius(.11f*d))
    val rng = Random(103)
    clipRect(d*.14f,d*.18f,w-d*.14f,h-d*.18f) {
        repeat(280) {
            val y = rng.nextFloat()*h
            val x = rng.nextFloat()*w
            val path = Path().apply {
                moveTo(0f,y)
                cubicTo(x,y+rng.nextFloat()*d*.32f,x+d,y-rng.nextFloat()*d*.32f,w,y)
            }
            drawPath(path, if (it%2==0) Color(0x0e884309) else Color(0x1cfff6d3),
                style=Stroke(d*(.003f+.019f*rng.nextFloat())))
        }
    }
}

@Composable
fun ChessBoard(match: Match, modifier: Modifier) {
    val board = match.game.board
    val checkedKing = remember(board) {
        if (board.inCheck()) board.cells.indexOf(if (board.red) 'K' else 'k') else -1
    }
    val selected = match.selected
    val targets = remember(board,selected) { selected?.let { board.targets(it) }.orEmpty() }
    val last = match.game.moves.lastOrNull()
    val hint = match.hint
    val travel = match.travel
    val phase = remember(travel) { mutableFloatStateOf(0f) }
    LaunchedEffect(travel) {
        val step = travel ?: return@LaunchedEffect
        val start = withFrameNanos { it }
        val duration = step.durationMs * 1_000_000f
        do {
            val elapsed = withFrameNanos { it - start }
            phase.floatValue = (elapsed / duration).coerceIn(0f,1f)
        } while (phase.floatValue < 1f)
        match.landed(step)
    }
    Box(modifier.aspectRatio(boardWidth/boardHeight).shadow(7.dp,RoundedCornerShape(10.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val d = size.width / boardWidth
            fun pt(x: Float,y: Float) = Offset((x+margin)*d,(y+margin)*d)
            fun pos(i: Int) = pt((i%9).toFloat(),(i/9).toFloat())
            fun rule(a: Offset,b: Offset) = drawLine(line,a,b,.026f*d)
            wood(d)
            drawRect(line,pt(-.085f,-.085f),Size(d*8.17f,d*9.17f),style=Stroke(.048f*d))
            for (y in 0..9) rule(pos(9*y),pos(9*y+8))
            for (x in 0..8) {
                rule(pos(x),pos(x+36))
                rule(pos(x+45),pos(x+81))
                if (x==0 || x==8) rule(pos(x+36),pos(x+45))
            }
            for (offset in listOf(0,63)) {
                rule(pos(offset+3),pos(offset+23))
                rule(pos(offset+5),pos(offset+21))
            }
            for (i in listOf(19,25,27,29,31,33,35,54,56,58,60,62,64,70)) {
                for (a in listOf(-1,1)) for (b in listOf(-1,1)) {
                    if (i%9+a !in 0..8) continue
                    val p = pos(i)+Offset(a*.077f*d,b*.077f*d)
                    rule(p,p+Offset(.15f*d*a,0f))
                    rule(p,p+Offset(0f,.15f*d*b))
                }
            }
            val mid = pt(4f,4.5f)
            listOf("楚","河","汉","界").forEachIndexed { i,t ->
                label(t,pt(listOf(1.45f,2.55f,5.45f,6.55f)[i],4.47f),.63f*d,line,true)
            }
            for (k in listOf(-1,1)) {
                drawLine(line,mid+Offset(k*d*.16f,0f),mid+Offset(k*d*.62f,0f),d*.018f)
            }
            rotate(45f,mid) { drawRect(line,mid-Offset(.075f*d,.075f*d),Size(.15f*d,.15f*d)) }
            last?.let {
                val origin = pos(it.from)
                drawCircle(Color(0x40331c0a),.21f*d,origin)
                drawCircle(Color.White,.18f*d,origin,style=Stroke(.024f*d))
                drawCircle(Color.White,.108f*d,origin)
            }
            for ((i,c) in board.cells.withIndex()) {
                val p = pos(i)
                // 被吃的棋子一直留在原处，直到对方棋子落定。
                val shown = when {
                    travel == null -> c
                    travel.returning -> if (i == travel.move.from) '.' else c
                    i == travel.move.to -> travel.captured
                    else -> c
                }
                if (i == checkedKing && (travel == null || travel.returning)) {
                    drawCircle(Color(0xffffe399),.56f*d,p)
                    drawCircle(Color(0xffcd190a),.51f*d,p,style=Stroke(.085f*d))
                }
                if (shown != '.') disk(p,d,shown)
                if (travel == null && (i==selected || i==last?.to || i in targets)) {
                    if (i in targets && c=='.') {
                        drawCircle(Color(0xbffff5d0),.18f*d,p)
                        drawCircle(teal,.14f*d,p)
                    } else {
                        val color = if (i==selected) teal else if (i in targets) Red else trail
                        for (angle in 0..270 step 90) rotate(angle.toFloat(),p) {
                            val corner = p-Offset(.47f*d,.47f*d)
                            for (v in listOf(Offset(.23f*d,0f),Offset(0f,.23f*d))) {
                                drawLine(color,corner,corner+v,.075f*d,StrokeCap.Round)
                            }
                        }
                    }
                }
            }
            travel?.let {
                val a = pos(it.move.from)
                val b = pos(it.move.to)
                val t = phase.floatValue
                val progress = if (it.returning) 1f-abs(2f*t-1f) else (t/.72f).coerceAtMost(1f)
                val eased = progress*progress*(3f-2f*progress)
                val height = if (it.returning) sin(PI.toFloat()*t)
                    else minOf(t/.23f,1f,(1f-t)/.34f)
                val ground = a+(b-a)*eased
                val center = ground-Offset(0f,.07f*d*height)
                val shadow = ground+Offset(.09f,.17f)*d*height
                val radius = d*(.5f+.16f*height)
                drawCircle(Brush.radialGradient(listOf(Color(0x80331c0a),Color.Transparent),
                    shadow,radius),radius,shadow)
                val moving = board.cells[if (it.returning) it.move.from else it.move.to]
                disk(center,d*(1f+.18f*height),moving)
            }
            hint?.let {
                val a = pos(it.from)
                val b = pos(it.to)
                val dir = (b-a)/(b-a).getDistance()
                val end = b-dir*d*.12f
                val cross = Offset(-dir.y,dir.x)*(.15f*d)
                drawLine(teal,a+dir*d*.35f,end,.09f*d)
                for (side in listOf(cross,-cross)) drawLine(teal,end,end-dir*d*.29f+side,.09f*d,StrokeCap.Round)
            }
        }
        match.notice?.let { BoardFeedback(it, match::finishNotice) }
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(margin-.5f))
            repeat(10) { y ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Spacer(Modifier.weight(margin-.5f))
                    repeat(9) { x ->
                        val i = y*9+x
                        val c = board.cells[i]
                        val name = if (c=='.') "空位" else (if (c.isUpperCase()) "红" else "黑") + names[c]
                        Box(Modifier.weight(1f).fillMaxHeight().semantics {
                            contentDescription = "第${y+1}行第${x+1}列$name" + if(i in targets) "，可走" else ""
                            this.selected = i == selected
                        }.clickable(enabled = travel==null && !match.aiTurn && match.result==null) { match.tap(i) })
                    }
                    Spacer(Modifier.weight(margin-.5f))
                }
            }
            Spacer(Modifier.weight(margin-.5f))
        }
    }
}
