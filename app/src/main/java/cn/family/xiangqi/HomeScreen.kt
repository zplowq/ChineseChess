package cn.family.xiangqi

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

private val bronze = Color(0xff95663a)
private val rim = Color(0xffc5a579)

@Composable
internal fun GameTitle(large: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.app_name), color = Ink, fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Black, fontSize = if (large) 42.sp else 23.sp,
            letterSpacing = if (large) 5.sp else 1.sp, maxLines = 1)
        Spacer(Modifier.width(if (large) 6.dp else 4.dp))
        Text("弈", color = Paper, fontSize = if (large) 17.sp else 13.sp,
            modifier = Modifier.background(Red, RoundedCornerShape(4.dp)).padding(3.dp, 1.dp))
    }
}

@Composable
private fun DifficultyHeading() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        @Composable fun rule() {
            Canvas(Modifier.width(52.dp).height(8.dp)) {
                drawLine(rim, Offset(0f,center.y), Offset(size.width,center.y), 1.dp.toPx())
                rotate(45f) { drawRect(bronze,center-Offset(2.dp.toPx(),2.dp.toPx()),
                    Size(4.dp.toPx(),4.dp.toPx())) }
            }
        }
        rule()
        Text("选择难度", Modifier.padding(horizontal = 14.dp), color = Ink, fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp)
        rule()
    }
}

@Composable
private fun DifficultyRow(index: Int, height: Dp, choose: () -> Unit) {
    Surface(onClick = choose, modifier = Modifier.fillMaxWidth().heightIn(min = height),
        shape = RoundedCornerShape(13.dp), color = Color(0xfffff8e9),
        border = BorderStroke(1.dp, rim), shadowElevation = 2.dp) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(42.dp)) {
                disk(center, size.width*.95f, "PBNCRK"[index])
            }
            Text(levels[index], Modifier.padding(start = 16.dp), color = Ink,
                fontSize = 22.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(levelNotes[index], color = Color(0xff785432), fontSize = 16.sp)
            Spacer(Modifier.width(12.dp))
            Canvas(Modifier.size(16.dp)) {
                val tip = Offset(size.width*.72f, center.y)
                for (y in listOf(.16f,.84f)) {
                    drawLine(bronze, Offset(size.width*.36f,size.height*y), tip,
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
internal fun HomeScreen(match: Match) {
    Box(Modifier.fillMaxSize()) {
        Landscape(home = true)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center) {
            val rowHeight = (maxHeight * .085f).coerceIn(54.dp, 72.dp)
            val gap = (maxHeight * .012f).coerceIn(6.dp, 12.dp)
            Column(Modifier.widthIn(max = 452.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                GameTitle(large = true)
                Spacer(Modifier.height(gap * 2))
                DifficultyHeading()
                Spacer(Modifier.height(gap * 2))
                if (!match.loaded) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = Red)
                    return@Column
                }
                levels.indices.forEach { index ->
                    if (index > 0) Spacer(Modifier.height(gap))
                    DifficultyRow(index, rowHeight) { match.startGame(index) }
                }
                if (match.game.moves.isNotEmpty()) {
                    Spacer(Modifier.height(gap * 2))
                    Surface(onClick = match::continueGame, color = Red,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                        shape = RoundedCornerShape(13.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Text(if (match.result == null) "继续对局" else "查看终局",
                                fontWeight = FontWeight.Bold, color = Paper, fontSize = 19.sp)
                            Text("${levels[match.level]} · 第 ${match.round} 回合",
                                color = Paper, fontSize = 14.sp)
                        }
                    }
                }
                if (match.saveFailed) Text("棋局暂时无法读取或保存", color = Red)
            }
        }
    }
}
