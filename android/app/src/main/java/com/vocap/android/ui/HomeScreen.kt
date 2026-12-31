package com.vocap.android.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.components.Avatar
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.components.sceneResFor
import com.vocap.android.ui.theme.Bg
import com.vocap.android.ui.theme.Orange
import com.vocap.android.ui.theme.RedAccent

/**
 * 深色首页：全屏沉浸场景背景（缓慢推近）+ 左上头像红点 + 居中大词 + 底部 Learn / Review 磨砂卡。
 */
@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenMine: () -> Unit,
    onLearn: () -> Unit,
    onReview: () -> Unit,
) {
    val ui by vm.ui.collectAsState()
    val home = ui.home

    // 背景 Ken Burns 缓慢推近
    val zoom by rememberInfiniteTransition(label = "kenburns").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom",
    )
    // 入场淡入上移
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(420),
        label = "enter",
    )

    Box(Modifier.fillMaxSize().background(Bg)) {
        Image(
            painter = painterResource(sceneResFor(ui.scene)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
            }
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x66000000),
                            Color(0x14000000),
                            Color(0x1F000000),
                            Color(0xE0000000),
                        )
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * (-16f)
                }
            ) {
                Avatar(44.dp, Modifier.bouncyClick(onOpenMine))
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-6).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(RedAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${(home?.streak ?: 0).coerceAtLeast(1)}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 70.dp)
            ) {
                val title = home?.wordOfDay?.text ?: home?.book?.eng ?: "Vocap"
                Text(
                    title,
                    color = Color.White,
                    fontSize = 60.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif,
                    maxLines = 1,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = enter
                            translationY = (1f - enter) * 36f
                        }
                        .bouncyClick { home?.wordOfDay?.let { vm.speakWord(it) } }
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 104.dp)
                    .graphicsLayer {
                        alpha = enter
                        translationY = (1f - enter) * 48f
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassCard("Learn", home?.newLeft ?: 0, Modifier.weight(1f), onLearn)
                GlassCard("Review", home?.dueCount ?: 0, Modifier.weight(1f), onReview)
            }
        }
    }
}

@Composable
private fun GlassCard(label: String, num: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .bouncyClick(onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.13f))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Text(label, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text("$num", color = Orange, fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}
