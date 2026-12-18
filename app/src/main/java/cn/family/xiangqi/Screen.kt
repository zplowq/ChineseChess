package cn.family.xiangqi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlin.math.sin

@Composable
internal fun Landscape(home: Boolean = false) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xfffff8e7),Color(0xfff2e3c2),Color(0xfff8edda))))
        val sun = if (home) Offset(.82f*w,.112f*h) else Offset(.68f*w,.082f*h)
        drawCircle(if (home) Color(0x48c44b21) else Color(0x28c44b21),.079f*w,sun)
        if (home) {
            for ((x,y,s) in listOf(Triple(.12f,.105f,.024f), Triple(.18f,.08f,.017f), Triple(.23f,.09f,.012f))) {
                val bird = Path().apply {
                    moveTo((x-s)*w,y*h)
                    quadraticTo((x-.36f*s)*w,y*h,x*w,y*h+.34f*s*w)
                    quadraticTo((x+.3f*s)*w,y*h-.3f*s*w,(x+s)*w,y*h-.25f*s*w)
                    quadraticTo((x+.4f*s)*w,y*h,(x+.04f*s)*w,y*h+.66f*s*w)
                    close()
                }
                drawPath(bird,Ink.copy(alpha=.6f))
            }
        }
        for (base in listOf(h*.21f,h*1.04f)) for (k in 0..3) {
            val path = Path()
            path.moveTo(0f,base)
            for (i in 0..240) {
                val t = i/240f
                val v = .42f*sin(t*9+k*1.4f)+.21f*sin(t*23+3*k)+.08f*sin(t*69+k)+.025f*sin(t*260)
                path.lineTo(w*t,base-(1.3f+v-.24f*k)*w*.14f)
            }
            path.lineTo(w,base)
            path.close()
            drawPath(path,Brush.verticalGradient(listOf(Color(0x23847554),Color.Transparent),base-.25f*w,base))
        }
    }
}

@Composable
private fun Action(title: String, icon: Int, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val replay = icon == 2
    val color = when {
        !enabled -> Ink.copy(alpha=.5f)
        replay -> Paper
        else -> Ink
    }
    val highlight = replay && enabled
    Surface(onClick=onClick, enabled=enabled, modifier=modifier.heightIn(min=60.dp),
        shape=RoundedCornerShape(14.dp), color=if(highlight)Red else Paper,
        border=BorderStroke(1.dp,if(highlight) Red else Color(0xffc8a77d)), shadowElevation=2.dp) {
        Row(horizontalArrangement=Arrangement.Center, verticalAlignment=Alignment.CenterVertically) {
            if (!replay) Canvas(Modifier.size(23.dp)) {
                val u = size.width/24
                fun bar(x:Int,y:Int,a:Int,b:Int) = drawLine(color,Offset(x*u,y*u),Offset(a*u,b*u),2.2f*u,StrokeCap.Round)
                when(icon) {
                    0 -> {
                        bar(3,9,8,4); bar(3,9,8,14); bar(3,9,14,9)
                        drawArc(color,-90f,180f,false,Offset(8*u,9*u),Size(12*u,11*u),style=androidx.compose.ui.graphics.drawscope.Stroke(2.2f*u))
                        bar(9,20,14,20)
                    }
                    1 -> {
                        drawCircle(color,7*u,Offset(12*u,9*u),style=androidx.compose.ui.graphics.drawscope.Stroke(2*u))
                        bar(9,19,15,19);bar(11,22,13,22);bar(12,15,12,11);bar(10,9,12,11);bar(12,11,14,9)
                    }
                }
            }
            if (!replay) Spacer(Modifier.width(6.dp))
            Text(title,color=color,fontWeight=FontWeight.Bold,fontSize=if(replay) 18.sp else 20.sp)
        }
    }
}

@Composable
fun ChessScreen(match: Match) {
    if (!match.playing) {
        HomeScreen(match)
        return
    }
    var dialog by remember { mutableStateOf("") }
    val result = match.result
    val requestHome: () -> Unit = {
        if (match.result == null) dialog = "返回首页" else match.goHome()
    }
    BackHandler(enabled = dialog.isEmpty(), onBack = requestHome)
    val game = match.game
    val red = game.board.red
    val status = when {
        !match.loaded -> "正在摆棋…"
        match.travel?.returning == true -> "请选择落点"
        match.travel != null -> if (red) "电脑走棋中…" else "红方走棋中…"
        match.problem -> "引擎未响应，点重试"
        result != null -> result.outcome.status
        match.aiTurn -> if (game.board.inCheck()) "将军！电脑应将中" else "电脑思考中…"
        match.thinking -> "正在寻找走法…"
        match.hint != null -> "按箭头走棋"
        match.selected != null -> "请选择落点"
        game.board.inCheck() -> "将军！请应将"
        else -> "轮到您走棋"
    }
    Box(Modifier.fillMaxSize()) {
        Landscape()
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(vertical=6.dp),
            verticalArrangement=Arrangement.SpaceEvenly,
            horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick=requestHome, contentPadding=PaddingValues(horizontal=6.dp)) {
                    Canvas(Modifier.size(16.dp)) {
                        val tip = Offset(size.width*.2f,center.y)
                        for (y in listOf(.1f,.9f)) drawLine(Red,tip,Offset(size.width*.63f,size.height*y),
                            2.dp.toPx(),StrokeCap.Round)
                    }
                    Text("首页", fontSize=18.sp, color=Red, fontWeight=FontWeight.Bold)
                }
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center) { GameTitle() }
                Box(Modifier.width(64.dp), contentAlignment=Alignment.CenterEnd) {
                    IconButton(onClick = { dialog = "设置" }) {
                        Icon(Icons.Filled.Settings, contentDescription = "设置", tint = Ink,
                            modifier = Modifier.size(28.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).heightIn(min=48.dp), verticalAlignment=Alignment.CenterVertically) {
                Text("将",color=Paper,fontSize=20.sp,modifier=Modifier.background(Ink,CircleShape).padding(7.dp,3.dp))
                Text("  电脑",fontWeight=FontWeight.Bold,fontSize=20.sp,color=Ink)
                Text("难度 · ${levels[match.level]}", fontSize=16.sp, color=Ink,
                    fontWeight=FontWeight.SemiBold, modifier=Modifier.padding(start=10.dp))
                Spacer(Modifier.weight(1f))
                Text("第 ${match.round} 回合",fontSize=17.sp,color=Ink)
            }
            Box(Modifier.weight(1f,fill=false).fillMaxWidth().padding(horizontal=1.dp),contentAlignment=Alignment.Center) {
                ChessBoard(match,Modifier)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).heightIn(min=48.dp), verticalAlignment=Alignment.CenterVertically) {
                Text("帅",color=Paper,fontSize=20.sp,modifier=Modifier.background(Red,CircleShape).padding(7.dp,3.dp))
                Text("  您",fontWeight=FontWeight.Bold,fontSize=20.sp,color=Red)
                Spacer(Modifier.weight(1f))
                Text(status,fontSize=20.sp,color=if(red)Red else Ink,fontWeight=FontWeight.Bold)
            }
            if(match.saveFailed) Text("棋局暂时无法保存",color=Red)
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Action("悔棋",0,Modifier.weight(1f)) { if (game.moves.isNotEmpty()) match.undo() else dialog="无棋" }
                val middle = when {
                    result != null -> "结果"
                    match.problem -> "重试"
                    else -> "提示"
                }
                Action(middle,1,Modifier.weight(1f)) {
                    if (result != null) match.viewResult() else match.search()
                }
                Action("回看上一步",2,Modifier.weight(1.3f), enabled=match.canReplay, onClick=match::replay)
            }
        }
    }
    // 让最后一步与将军/吃子特效播完，再弹出结算。回看最后一步不重复弹窗。
    if (dialog.isEmpty()) {
        if (result != null && match.showResult && match.travel == null && match.notice == null) {
            ResultDialog(match, result)
        }
        return
    }
    val dismiss = { dialog="" }
    val title = when (dialog) {
        "无棋" -> "还没有走棋"
        "新局" -> "重新开始？"
        "返回首页" -> "返回首页？"
        else -> dialog
    }
    AlertDialog(onDismissRequest=dismiss,containerColor=Paper,title={Text(title,fontWeight=FontWeight.Bold)},
        text={
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                @Composable fun item(label: String, action: () -> Unit) {
                    Text(label, color=Ink, fontSize=20.sp, modifier=Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp)).clickable(onClick=action).padding(12.dp))
                }
                when(dialog) {
                    "设置" -> {
                        item("重新开始") { dialog="新局" }
                        @Composable fun option(label: String, checked: Boolean, toggle: () -> Unit) {
                            Row(Modifier.fillMaxWidth().clickable(onClick=toggle).padding(horizontal=12.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Text(label,color=Ink,fontSize=20.sp,modifier=Modifier.weight(1f))
                                Switch(checked=checked,onCheckedChange={ toggle() })
                            }
                        }
                        option("音效和语音",match.soundEnabled,match::toggleSounds)
                        option("将军震动",match.vibrationEnabled,match::toggleVibration)
                        if (!match.thinking && match.travel == null && match.notice == null) {
                            item("体验将军提示") { dismiss(); match.previewCheck() }
                        }
                        item("玩法说明") { dialog="玩法说明" }
                        item("关于游戏") { dialog="关于游戏" }
                    }
                    "返回首页" -> Text(when {
                        match.saveFailed -> "棋局保存失败，返回后可能丢失进度。仍要返回吗？"
                        game.moves.isEmpty() -> "本局还没有走棋，确定要返回首页吗？"
                        else -> "棋局会自动保存，稍后可在首页继续对局。"
                    }, fontSize=19.sp)
                    "新局" -> Text("当前棋局将被新棋局替换。",fontSize=19.sp)
                    "无棋" -> Text("走棋后就可以悔棋了。",fontSize=19.sp)
                    "玩法说明" -> Text("点一下棋子，再点绿点或标记的对方棋子。再点一次原来的棋子可取消选择。\n\n白点标出上一步的起点，蓝色方框标出落点。点「回看上一步」可慢放，点「提示」可查看建议走法。\n\n人机对战时您执红先行。游戏会自动保存，在首页点「继续对局」即可接着下。",fontSize=18.sp)
                    "关于游戏" -> {
                        Text(stringResource(R.string.app_name)+" 0.3\n仅供家庭娱乐，完全离线。\n\n走棋音效和语音取自提供的对局录屏。\n\nPikafish 2026-09-06\nGPL v3，模型另有使用条款。\n源码及构建说明见安装包 assets 中的 SOURCE.txt。")
                        item("引擎许可") { dialog="引擎许可" }
                        item("模型许可") { dialog="模型许可" }
                        item("源代码说明") { dialog="源代码说明" }
                    }
                    else -> {
                        val context = LocalContext.current
                        val file = when(dialog) { "引擎许可" -> "Copying.txt"; "模型许可" -> "NNUE-License.md"; else -> "SOURCE.txt" }
                        val content = remember(file) { context.assets.open(file).bufferedReader().use { it.readText() } }
                        Text(content,fontSize=15.sp)
                    }
                }
            }
        },
        confirmButton={
            if (dialog == "返回首页") {
                TextButton(onClick=match::goHome) { Text("确认返回",fontSize=20.sp) }
            } else if (dialog == "新局") {
                TextButton(onClick={ match.restart(); dismiss() }) { Text("确定",fontSize=20.sp) }
            }
        },
        dismissButton={ TextButton(onClick=dismiss) {
            Text(if (dialog == "返回首页") "继续下棋" else "返回",fontSize=20.sp)
        } })
}
