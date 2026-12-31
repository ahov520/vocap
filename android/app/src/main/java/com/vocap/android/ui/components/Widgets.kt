package com.vocap.android.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.R
import com.vocap.android.data.BookMeta
import com.vocap.android.data.Example
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.Divider
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange
import com.vocap.android.ui.theme.VocapGreen

fun colorFromHex(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        VocapGreen
    }
}

fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

/** 按下缩小回弹的点击修饰符（丝滑按压反馈）。 */
fun Modifier.bouncyClick(enabled: Boolean, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 650f),
        label = "pressScale",
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
}

fun Modifier.bouncyClick(onClick: () -> Unit): Modifier = bouncyClick(true, onClick)

/** 首页/例句卡片使用的背景图。 */
fun bgResForBook(bookId: String): Int = R.drawable.bg_bluebell

/** 沉浸场景背景图（首页 / 学习页共用）。 */
fun sceneResFor(scene: String): Int = when (scene) {
    "dusk" -> R.drawable.bg_dusk
    "snow" -> R.drawable.bg_snow
    "reed" -> R.drawable.bg_reed
    else -> R.drawable.bg_bluebell
}

fun exampleResForWord(word: String): Int =
    if ((word.hashCode() and 1) == 0) R.drawable.ex_kitchen else R.drawable.ex_rain

/** 把句子里的目标词高亮成橙色（仿不背单词的例句高亮）。 */
fun highlightSentence(text: String, word: String, highlight: Color, base: Color): AnnotatedString {
    val lowerText = text.lowercase()
    val lowerWord = word.lowercase()
    if (lowerWord.isEmpty()) return AnnotatedString(text, SpanStyle(color = base))
    return buildAnnotatedString {
        var start = 0
        while (start < text.length) {
            val idx = lowerText.indexOf(lowerWord, start)
            if (idx < 0) {
                append(text.substring(start))
                break
            }
            append(text.substring(start, idx))
            withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold)) {
                append(text.substring(idx, idx + lowerWord.length))
            }
            start = idx + lowerWord.length
        }
    }
}

@Composable
fun ExampleCard(ex: Example, word: String, modifier: Modifier = Modifier, height: Dp = 178.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(exampleResForWord(word)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0x55000000), Color(0xCC000000)))
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                highlightSentence(ex.en, word, Color(0xFFFFC46B), Color.White),
                fontSize = 17.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
            )
            if (ex.zh.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(ex.zh, fontSize = 13.sp, color = Color.White.copy(alpha = 0.86f), lineHeight = 18.sp)
            }
        }
    }
}

@Composable
fun BackHeader(title: String, onBack: () -> Unit, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(52.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = Ink)
        }
        Text(
            title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

/** 词书封面（圆角彩色卡片 + 书名缩写）。 */
@Composable
fun BookCover(
    book: BookMeta,
    modifier: Modifier = Modifier,
    width: Dp = 62.dp,
    height: Dp = 84.dp,
    fontSize: TextUnit = 15.sp,
) {
    val c = colorFromHex(book.color)
    Box(
        modifier
            .size(width, height)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.35f).compositeOver(c),
                        c.copy(alpha = 0.96f),
                        c.copy(alpha = 0.82f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                book.short,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "VOCAB",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 7.sp,
                letterSpacing = 1.sp,
            )
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(4.dp)
                .height(height)
                .background(Color.Black.copy(alpha = 0.16f))
        )
    }
}

@Composable
fun VocapPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Orange,
            contentColor = Color(0xFF1A1200),
            disabledContainerColor = Color(0xFF3A3F4B),
            disabledContentColor = InkSub,
        ),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Avatar(size: Dp = 30.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFF8DFA0), Color(0xFFE9BE62)))),
        contentAlignment = Alignment.Center,
    ) {
        Text("V", color = Color(0xFF3A2A08), fontWeight = FontWeight.Bold, fontSize = (size.value * 0.45f).sp)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
}

@Composable
fun SubText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontSize = 12.sp, color = InkSub)
}

/** 释义卡片（学习卡与复习揭示卡共用）。 */
@Composable
fun MeaningCard(
    trans: List<String>,
    enDef: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 18.sp,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Card2)
            .padding(16.dp)
    ) {
        trans.forEachIndexed { index, line ->
            if (index > 0) Spacer(Modifier.height(6.dp))
            Text(line, fontSize = fontSize, lineHeight = (fontSize.value * 1.45f).sp, color = Ink)
        }
        if (enDef.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(enDef, fontSize = 13.sp, lineHeight = 19.sp, color = InkSub)
        }
    }
}

@Composable
fun HLine(modifier: Modifier = Modifier, color: Color = Divider) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

// —— 深色设置页通用行 ——

@Composable
fun PrefCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Card2)
            .padding(horizontal = 16.dp, vertical = 2.dp),
        content = content,
    )
}

@Composable
fun PrefRow(title: String, value: String = "", showArrow: Boolean = false, onClick: () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyClick(onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) Text(value, color = InkSub, fontSize = 15.sp)
        if (showArrow) {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkSub,
                modifier = Modifier.padding(start = 4.dp).size(20.dp),
            )
        }
    }
}

@Composable
fun SwitchRow(title: String, sub: String? = null, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 16.sp)
            if (sub != null) {
                Text(sub, color = InkSub, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Orange,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color(0xFFE3E7EE),
                uncheckedTrackColor = Color(0xFF3A4050),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
