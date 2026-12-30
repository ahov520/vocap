package com.vocap.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.PageBg
import com.vocap.android.ui.theme.VocapGreen
import com.vocap.android.ui.theme.VocapGreenDark
import com.vocap.android.ui.theme.VocapGreenSoft
import kotlinx.coroutines.delay

/**
 * 随身听：转动唱片 + 三种模式（基础 / 进阶 / 听写）+ 播放控制。
 * 布局参照「不背单词」安卓版随身听页。
 */
@Composable
fun ListeningScreen(vm: AppViewModel) {
    val ui by vm.ui.collectAsState()
    val queue = ui.home?.listening ?: emptyList()
    var idx by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf("basic") }
    var showAnswer by remember { mutableStateOf(false) }

    if (queue.isNotEmpty() && idx >= queue.size) idx = 0
    val current = queue.getOrNull(idx)

    LaunchedEffect(playing, idx, mode) {
        if (!playing) return@LaunchedEffect
        val w = queue.getOrNull(idx) ?: return@LaunchedEffect
        showAnswer = false
        vm.speak(w.text)
        delay(650L + w.text.length * 60L)
        when (mode) {
            "dictation" -> {
                delay(2000)
                showAnswer = true
                delay(1600)
            }
            "advanced" -> {
                if (w.examples.isNotEmpty()) {
                    val ex = w.examples.first()
                    vm.speak(ex.en)
                    delay(900L + ex.en.length * 55L)
                    if (ex.zh.isNotBlank()) {
                        vm.speak(ex.zh, chinese = true)
                        delay(650L + ex.zh.length * 170L)
                    }
                } else {
                    val t = w.trans.joinToString(" ")
                    vm.speak(t, chinese = true)
                    delay(650L + t.length * 170L)
                }
            }
            else -> {
                val t = w.trans.joinToString(" ")
                vm.speak(t, chinese = true)
                delay(650L + t.length * 170L)
            }
        }
        delay(450)
        if (queue.isNotEmpty()) {
            idx = (idx + 1) % queue.size
        }
    }

    DisposableEffect(Unit) {
        onDispose { vm.tts.stop() }
    }

    val transition = rememberInfiniteTransition(label = "disc")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "angle",
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(PageBg)
            .statusBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("随身听", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.weight(1f))
            Text("今日已学 ${queue.size} 词", fontSize = 12.sp, color = InkSub)
        }

        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            // 唱片
            Box(Modifier.size(224.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF25323A), Color(0xFF0D1418))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(182.dp).border(1.dp, Color(0x24FFFFFF), CircleShape))
                    Box(Modifier.size(146.dp).border(1.dp, Color(0x18FFFFFF), CircleShape))
                    Box(Modifier.size(40.dp).clip(CircleShape).background(VocapGreen))
                }
                Box(
                    Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.96f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        current?.text ?: "—",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            // 当前词信息
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (current != null) {
                    val ph = if (ui.accent == "uk") current.uk.ifBlank { current.us } else current.us.ifBlank { current.uk }
                    if (ph.isNotEmpty()) {
                        Text("/$ph/", fontSize = 12.sp, color = InkSub)
                        Spacer(Modifier.height(4.dp))
                    }
                    val hideMeaning = mode == "dictation" && !showAnswer
                    Text(
                        if (hideMeaning) "听写中，注意听发音…" else current.trans.joinToString(" "),
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = if (hideMeaning) InkSub else Ink,
                        textAlign = TextAlign.Center,
                        maxLines = if (mode == "advanced") 3 else 2,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    if (mode == "advanced" && current.examples.isNotEmpty() && !hideMeaning) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            current.examples.first().en,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = InkSub,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                } else {
                    Text("今日还没有学过的单词", fontSize = 13.sp, color = InkSub)
                }
            }

            // 三种模式
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeCard("基础模式", "单词+释义", Icons.Rounded.School, mode == "basic", Modifier.weight(1f)) { mode = "basic" }
                ModeCard("进阶模式", "单词+例句", Icons.Rounded.Headphones, mode == "advanced", Modifier.weight(1f)) { mode = "advanced" }
                ModeCard("听写模式", "听音默写", Icons.Rounded.Edit, mode == "dictation", Modifier.weight(1f)) { mode = "dictation" }
            }

            // 进度 + 控制
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (queue.isEmpty()) "0 / 0" else "${idx + 1} / ${queue.size}",
                    fontSize = 11.sp,
                    color = InkSub,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = {
                        if (queue.isNotEmpty()) {
                            idx = (idx - 1 + queue.size) % queue.size
                            showAnswer = false
                        }
                    }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = Ink, modifier = Modifier.size(34.dp))
                    }
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(VocapGreen)
                            .clickable {
                                playing = !playing
                                if (!playing) vm.tts.stop()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "暂停" else "播放",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    IconButton(onClick = {
                        if (queue.isNotEmpty()) {
                            idx = (idx + 1) % queue.size
                            showAnswer = false
                        }
                    }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = Ink, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) VocapGreenSoft else Color.White)
            .border(
                1.2.dp,
                if (selected) VocapGreen else Color(0xFFE8ECEF),
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) VocapGreenDark else InkSub,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(subtitle, fontSize = 9.sp, color = InkSub, maxLines = 1)
    }
}
