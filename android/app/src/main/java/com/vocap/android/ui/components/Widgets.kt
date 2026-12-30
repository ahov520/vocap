package com.vocap.android.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.VocapGreen
import com.vocap.android.ui.theme.VocapGreenDark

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

/** 首页/例句卡片使用的背景图（按词书 id / 词条分配）。 */
fun bgResForBook(bookId: String): Int = when (bookId) {
    "cet4", "ielts", "bec" -> R.drawable.bg_dusk
    "cet6", "toefl", "chuzhong" -> R.drawable.bg_snow
    else -> R.drawable.bg_reed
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
                    Brush.verticalGradient(listOf(Color(0x44000000), Color(0xAA000000)))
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
            .background(Brush.verticalGradient(listOf(c.copy(alpha = 0.92f), c))),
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
        // 书脊装饰
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(4.dp)
                .height(height)
                .background(Color.Black.copy(alpha = 0.10f))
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
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = VocapGreen,
            contentColor = Color.White,
            disabledContainerColor = Color(0xFFD9DEE3),
            disabledContentColor = Color.White,
        ),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Avatar(size: Dp = 30.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF2ED3A3), VocapGreenDark))),
        contentAlignment = Alignment.Center,
    ) {
        Text("V", color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.45f).sp)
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
            .background(Color(0xFFF5F7F9))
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
fun HLine(modifier: Modifier = Modifier, color: Color = Color(0xFFEDF0F2)) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}
