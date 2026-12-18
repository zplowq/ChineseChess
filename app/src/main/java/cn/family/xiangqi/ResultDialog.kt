package cn.family.xiangqi

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun ResultDialog(match: Match, result: GameResult) {
    val outcome = result.outcome
    val next = outcome.nextLevel(match.level)
    val accent = when (outcome) {
        Outcome.WIN -> Red
        Outcome.LOSS -> Ink
        Outcome.DRAW -> Color(0xff226257)
    }
    Dialog(onDismissRequest = match::reviewBoard,
        properties = DialogProperties(dismissOnClickOutside = false)) {
        LaunchedEffect(match, result) { match.onResultShown() }
        Surface(shape = RoundedCornerShape(24.dp), color = Paper,
            border = BorderStroke(2.dp,Color(0xffbc9359))) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal=22.dp,vertical=26.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Canvas(Modifier.fillMaxWidth().height(80.dp)) {
                    val r = size.minDimension * .46f
                    val gold = Color(0xffefca83)
                    for (side in listOf(-1,1)) {
                        drawLine(Color(0xffbc9359), center + Offset(side*r*1.28f,0f),
                            center + Offset(side*size.width*.42f,0f),1.dp.toPx())
                        drawCircle(Color(0xffbc9359),r*.075f,center + Offset(side*r*1.28f,0f))
                    }
                    drawCircle(Color(0xff805127),r, center + Offset(0f,r*.07f))
                    drawCircle(Brush.verticalGradient(listOf(Color(0xffffedb9),gold)),r)
                    drawCircle(accent,r*.91f)
                    drawCircle(gold,r*.8f,style=Stroke(r*.025f))
                    label(outcome.seal,center,r*1.12f,Paper,true)
                }
                Spacer(Modifier.height(12.dp))
                Text(outcome.title, color=accent, fontSize=28.sp, fontWeight=FontWeight.Black,
                    textAlign=TextAlign.Center, modifier=Modifier.fillMaxWidth().semantics { heading() })
                Spacer(Modifier.height(8.dp))
                Text(result.reason, color=Ink, fontSize=19.sp, textAlign=TextAlign.Center)
                Text("${levels[match.level]}难度  ·  共 ${match.round} 回合",
                    color=Color(0xff765131), fontSize=16.sp, textAlign=TextAlign.Center,
                    modifier=Modifier.padding(top=6.dp,bottom=20.dp))
                val action = Modifier.fillMaxWidth().heightIn(min=52.dp)
                val shape = RoundedCornerShape(14.dp)
                Button(onClick={ match.rematch(advance = next != null) }, modifier=action, shape=shape) {
                    Text(if (next == null) "再来一局" else "挑战下一档 · ${levels[next]}",
                        color=Paper, fontSize=19.sp, fontWeight=FontWeight.Bold)
                }
                if (next != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick={ match.rematch(advance=false) }, modifier=action,
                        shape=shape,border=BorderStroke(1.dp,Red)) {
                        Text("再来一局",color=Red,fontSize=19.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
        }
    }
}
