package com.vocap.android.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.components.BookCover
import com.vocap.android.ui.components.HLine
import com.vocap.android.ui.components.PrefCard
import com.vocap.android.ui.components.PrefRow
import com.vocap.android.ui.components.SwitchRow
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Bg
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.DarkChip
import com.vocap.android.ui.theme.Divider
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange
import com.vocap.android.ui.theme.RedAccent
import com.vocap.android.util.Dates

/**
 * 「我的」页：顶部胶囊切换「我的学习 / 学习偏好」。
 */
@Composable
fun MyLearningScreen(vm: AppViewModel, onOpenLibrary: () -> Unit) {
    val ui by vm.ui.collectAsState()
    var showPrefs by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(54.dp)) {
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(28.dp),
            )
            Row(
                Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(22.dp))
                    .background(DarkChip)
                    .padding(4.dp),
            ) {
                SegTab("我的学习", !showPrefs) { showPrefs = false }
                SegTab("学习偏好", showPrefs) { showPrefs = true }
            }
            Icon(
                Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp).size(24.dp),
            )
        }
        if (showPrefs) PrefsPane(vm, ui) else LearningPane(vm, ui, onOpenLibrary)
    }
}

@Composable
private fun SegTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) Color(0xFF262D3D) else Color.Transparent,
        label = "segBg",
    )
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .bouncyClick(onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            color = if (selected) Ink else InkSub,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun SectionHeader(title: String, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
private fun TagChip(text: String, onClick: () -> Unit = {}) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Orange.copy(alpha = 0.18f))
            .bouncyClick(onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, color = Orange, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ------------------------------------------------------------------ 我的学习

@Composable
private fun LearningPane(vm: AppViewModel, ui: AppUiState, onOpenLibrary: () -> Unit) {
    val ctx = LocalContext.current
    val book = ui.home?.book
    val bp = ui.bookProgress[ui.currentBookId]
    val total = book?.count ?: bp?.total ?: 0
    val learned = bp?.learned ?: 0
    val stats = ui.stats

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 108.dp)
    ) {
        SectionHeader("设备") {}
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card2)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE6E9EE)),
                contentAlignment = Alignment.Center,
            ) {
                Text("VOCAP", color = Color(0xFF23262E), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Vocap 学习机", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text("VOCAP-Dot-One", color = InkSub, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkSub)
        }

        SectionHeader("计划") { TagChip("换本词书", onOpenLibrary) }

        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Card2)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                if (book != null) {
                    BookCover(book, width = 72.dp, height = 98.dp, fontSize = 16.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("配套真题词组", color = InkSub, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .size(64.dp, 76.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Divider, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = InkSub)
                    }
                }
                Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = InkSub)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.2.dp, InkSub, RoundedCornerShape(5.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text("生词本 0", color = InkSub, fontSize = 14.sp)
            }
            Spacer(Modifier.height(14.dp))
            val frac = if (total > 0) (learned.toFloat() / total).coerceIn(0f, 1f) else 0f
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF2E3340))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(frac.coerceAtLeast(0.012f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Orange)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("已学习 $learned", color = InkSub, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("总词数 $total", color = InkSub, fontSize = 13.sp)
            }
            Spacer(Modifier.height(14.dp))
            HLine()
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("每日自由学", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(
                    "制定计划",
                    color = Orange,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.bouncyClick {
                        toast(ctx, "已按每日目标 ${ui.dailyTarget} 词学习")
                    },
                )
            }
        }

        SectionHeader("统计") { TagChip("晒成绩") { toast(ctx, "今日已学习 ${stats.todayLearned} 词，继续加油！") } }

        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card2)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "概览",
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkSub, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                StatCell(
                    Icons.Rounded.BarChart, Orange, "今日学习&复习",
                    "${stats.todayLearned + stats.todayReviewed}", Modifier.weight(1f),
                )
                StatCell(
                    Icons.Rounded.ShowChart, RedAccent, "累计学习",
                    "${stats.totalLearned}", Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth()) {
                StatCell(
                    Icons.Rounded.AccessTime, Orange, "今日时长",
                    Dates.formatSeconds(stats.todayDurationSec), Modifier.weight(1f), unit = "",
                )
                StatCell(
                    Icons.Rounded.Timer, RedAccent, "累计时长",
                    Dates.formatSeconds(stats.totalDurationSec), Modifier.weight(1f), unit = "",
                )
            }
        }
    }
}

@Composable
private fun StatCell(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String = "词",
) {
    Row(modifier.padding(end = 8.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(top = 3.dp).size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, color = InkSub, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(3.dp))
                    Text(unit, color = InkSub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
        }
    }
}

// ------------------------------------------------------------------ 学习偏好

@Composable
private fun PrefsPane(vm: AppViewModel, ui: AppUiState) {
    var dialog by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 108.dp)
    ) {
        PrefCard {
            PrefRow("学习提醒", "智能提醒") {}
            HLine()
            PrefRow("单词发音类型", if (ui.accent == "uk") "英式" else "美式") {
                vm.setAccent(if (ui.accent == "uk") "us" else "uk")
            }
            HLine()
            PrefRow("自动发音", if (ui.autoSpeak) "全部开启" else "关闭") {
                vm.setAutoSpeak(!ui.autoSpeak)
            }
        }
        PrefCard {
            PrefRow("拼写", if (ui.spellEnabled) "全部开启" else "关闭") {
                vm.setSpellEnabled(!ui.spellEnabled)
            }
        }
        PrefCard {
            PrefRow("学习节奏", "10 词/组") {}
            HLine()
            PrefRow("复习节奏", "10 词/组") {}
        }
        PrefCard {
            SwitchRow("听音选义题型", null, ui.listenChoice) { vm.setListenChoice(it) }
            HLine()
            SwitchRow("混淆项辨析", "显示选择题错误选项词义", ui.showConfusion) { vm.setShowConfusion(it) }
        }
        PrefCard {
            PrefRow("更多学习偏好", showArrow = true) { dialog = true }
        }
    }
    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            containerColor = Card2,
            title = { Text("每日新词目标", color = Ink, fontSize = 18.sp) },
            text = {
                Column {
                    listOf(10, 20, 30, 50).forEach { n ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .bouncyClick { vm.setDailyTarget(n); dialog = false }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$n 词 / 天", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            if (ui.dailyTarget == n) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Orange, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dialog = false }) { Text("关闭", color = Orange) }
            },
        )
    }
}
