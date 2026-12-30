package com.vocap.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.components.HLine
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Bg
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.GreenAccent
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange
import com.vocap.android.ui.theme.RedAccent
import androidx.compose.material.icons.rounded.EventAvailable

private val Cyan = Color(0xFF5BD6E8)

/**
 * 「我的内容」：随手听 / 听写 / 在学词书 / 已学 / 单词本 等入口。
 */
@Composable
fun MyContentScreen(
    vm: AppViewModel,
    onOpenLibrary: () -> Unit,
    onOpenListening: () -> Unit,
) {
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    val home = ui.home
    val stats = ui.stats
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(54.dp)) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(28.dp),
            )
            Text(
                "我的内容",
                color = Ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )
            Icon(
                Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp).size(24.dp),
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 108.dp)
        ) {
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ListenGroupCard(onOpenListening)
                DictateCard { toast(ctx, "听写 · 单元测即将开始") }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Card2)
                    .padding(vertical = 2.dp)
            ) {
                ContentRow(
                    icon = Icons.Rounded.MenuBook,
                    tint = GreenAccent,
                    title = "在学词书",
                    value = "${home?.book?.count ?: 0} 词",
                    onClick = onOpenLibrary,
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Card2)
                    .padding(vertical = 2.dp)
            ) {
                ContentRow(
                    icon = Icons.Rounded.FactCheck,
                    tint = Orange,
                    title = "近日已学",
                    value = "今天 ${stats.todayLearned} 词",
                )
                HLine(Modifier.padding(horizontal = 16.dp))
                ContentRow(
                    icon = Icons.Rounded.TaskAlt,
                    tint = Orange,
                    title = "全部已学",
                    value = "${stats.totalLearned} 词",
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Card2)
                    .padding(vertical = 2.dp)
            ) {
                ContentRow(icon = Icons.Rounded.Book, tint = Color(0xFF5B8DEF), title = "单词本", value = "1 本")
                HLine(Modifier.padding(horizontal = 16.dp))
                ContentRow(icon = Icons.Rounded.FormatQuote, tint = Color(0xFF5B8DEF), title = "句库", value = "0 句")
                HLine(Modifier.padding(horizontal = 16.dp))
                ContentRow(icon = Icons.Rounded.EditNote, tint = Color(0xFF5B8DEF), title = "笔记", value = "0 条")
            }
        }
    }
}

@Composable
private fun ListenGroupCard(onOpenListening: () -> Unit) {
    Column(
        Modifier
            .width(246.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2A2B45), Color(0xFF1D2030))))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Orange),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = Color(0xFF1A1200),
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "随手听",
                color = Orange,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniListenCard("回顾", "10 词", Modifier.weight(1f), onOpenListening)
            MiniListenCard("预习", "20 词", Modifier.weight(1f), onOpenListening)
        }
    }
}

@Composable
private fun MiniListenCard(title: String, count: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(104.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x2EFFFFFF))
            .bouncyClick(onClick)
            .padding(12.dp)
    ) {
        Column {
            Text(title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            Text(count, color = InkSub, fontSize = 12.sp)
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0x33000000)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DictateCard(onClick: () -> Unit) {
    Column(
        Modifier
            .width(176.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF14303B), Color(0xFF16232E))))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Cyan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = Color(0xFF08262E),
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("听写", color = Cyan, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x2EFFFFFF))
                .bouncyClick(onClick)
                .padding(12.dp)
        ) {
            Column {
                Text("单元测", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text("10 词", color = InkSub, fontSize = 12.sp)
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0x33000000)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ContentRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    value: String,
    onClick: () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyClick(onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = InkSub, fontSize = 14.sp)
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkSub,
            modifier = Modifier.padding(start = 2.dp).size(20.dp),
        )
    }
}
