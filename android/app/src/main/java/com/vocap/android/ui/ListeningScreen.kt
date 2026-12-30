package com.vocap.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.theme.Bg
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange
import kotlinx.coroutines.delay

/** 随身听：旋转唱片 + 自动连播 TTS。 */
@Composable
fun ListeningScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val list = ui.home?.listening ?: emptyList()
    var index by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf("基础") }
    val word = if (list.isEmpty()) null else list[index % list.size]

    LaunchedEffect(playing, index) {
        if (playing && word != null) {
            vm.speakWord(word)
            delay(2200)
            if (playing && list.isNotEmpty()) index = (index + 1) % list.size
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF1B1E2C), Bg, Bg)))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { playing = false; onBack() }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = Ink)
                }
                Text("随身听", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.weight(0.35f))
            val transition = rememberInfiniteTransition(label = "disc")
            val angle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
                label = "angle",
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(250.dp)
                        .graphicsLayer { rotationZ = angle }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF3C4258),
                                    Color(0xFF15171F),
                                    Color(0xFF262B3A),
                                    Color(0xFF0E1015),
                                )
                            )
                        )
                        .border(1.dp, Color(0x22FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(86.dp).clip(CircleShape).background(Color(0xFF1B1F2B)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (word?.text ?: "V").take(1).uppercase(),
                            color = Orange,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Text(
                word?.text ?: "暂无单词",
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (word != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    word.mainTrans,
                    color = InkSub,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf("基础", "进阶", "听写").forEach { m ->
                    val sel = m == mode
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Orange.copy(alpha = 0.2f) else Card2)
                            .border(1.dp, if (sel) Orange else Color.Transparent, RoundedCornerShape(14.dp))
                            .bouncyClick { mode = m }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            m,
                            color = if (sel) Orange else InkSub,
                            fontSize = 14.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth().padding(bottom = 28.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    if (list.isNotEmpty()) index = (index - 1 + list.size) % list.size
                }) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = Ink, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.size(24.dp))
                Box(
                    Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Orange)
                        .bouncyClick { playing = !playing },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "播放",
                        tint = Color(0xFF1A1200),
                        modifier = Modifier.size(40.dp),
                    )
                }
                Spacer(Modifier.size(24.dp))
                IconButton(onClick = {
                    if (list.isNotEmpty()) index = (index + 1) % list.size
                }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = Ink, modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}
