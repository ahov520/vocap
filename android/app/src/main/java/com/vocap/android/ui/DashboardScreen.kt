package com.vocap.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.data.BookProgress
import com.vocap.android.data.CalendarDay
import com.vocap.android.data.StatsSummary
import com.vocap.android.ui.components.BackHeader
import com.vocap.android.ui.components.BookCover
import com.vocap.android.ui.components.SectionTitle
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.PageBg
import com.vocap.android.ui.theme.VocapGreen
import com.vocap.android.ui.theme.VocapGreenDark
import com.vocap.android.ui.theme.VocapGreenSoft
import com.vocap.android.util.Dates

/** 仪表盘：正在学习的词书、我的数据、28 天日历。 */
@Composable
fun DashboardScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val home = ui.home
    val stats = ui.stats

    Column(Modifier.fillMaxSize().background(PageBg).statusBarsPadding()) {
        BackHeader("仪表盘", onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionTitle("正在学习") }
            item {
                if (home != null) {
                    val bp = ui.bookProgress[home.book.id] ?: BookProgress(0, home.book.count, 0, 0)
                    CurrentBookCard(home.book, bp)
                }
            }
            item { Spacer(Modifier.height(2.dp)); SectionTitle("我的数据") }
            item { StatsGrid(stats) }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("日历")
                    Spacer(Modifier.weight(1f))
                    Text("连续签到 ${stats.streak} 天", fontSize = 12.sp, color = InkSub)
                }
            }
            item { CalendarCard(ui.calendar) }
        }
    }
}

@Composable
private fun CurrentBookCard(book: com.vocap.android.data.BookMeta, bp: BookProgress) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BookCover(book, width = 54.dp, height = 72.dp, fontSize = 13.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(book.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(3.dp))
                Text("${book.category} · 共 ${bp.total} 词", fontSize = 11.sp, color = InkSub)
            }
        }
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { if (bp.total > 0) bp.learned.toFloat() / bp.total else 0f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = VocapGreen,
            trackColor = Color(0xFFEDF0F2),
        )
        Spacer(Modifier.height(8.dp))
        Row {
            Text("已学习 ${bp.learned}", fontSize = 12.sp, color = InkSub)
            Spacer(Modifier.weight(1f))
            Text("总词数 ${bp.total}", fontSize = 12.sp, color = InkSub)
        }
    }
}

@Composable
private fun StatsGrid(stats: StatsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCell("今日学习&复习", "${stats.todayLearned + stats.todayReviewed}", "词", Modifier.weight(1f))
            StatCell("累计学习", "${stats.totalLearned}", "词", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCell("今日学习时长", Dates.formatSeconds(stats.todayDurationSec), "", Modifier.weight(1f))
            StatCell("累计学习时长", Dates.formatSeconds(stats.totalDurationSec), "", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(VocapGreen))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 11.sp, color = InkSub)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(unit, fontSize = 11.sp, color = InkSub, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
private fun CalendarCard(days: List<CalendarDay>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(horizontal = 10.dp, vertical = 14.dp)
    ) {
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                week.forEach { d ->
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(d.weekLabel, fontSize = 10.sp, color = InkSub)
                        Spacer(Modifier.height(4.dp))
                        val shape = CircleShape
                        var boxModifier = Modifier.size(30.dp).clip(shape)
                        boxModifier = if (d.active) {
                            boxModifier.background(VocapGreen)
                        } else {
                            boxModifier.background(Color.Transparent)
                        }
                        if (d.isToday) {
                            boxModifier = boxModifier.border(1.5.dp, VocapGreenDark, shape)
                        }
                        Box(boxModifier, contentAlignment = Alignment.Center) {
                            Text(
                                d.dayOfMonth.toString(),
                                fontSize = 12.sp,
                                color = if (d.active) Color.White else Ink,
                                fontWeight = if (d.isToday) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(VocapGreen))
            Spacer(Modifier.width(5.dp))
            Text("已学习 / 已签到", fontSize = 10.sp, color = InkSub)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(VocapGreenSoft).border(1.dp, VocapGreenDark, CircleShape))
            Spacer(Modifier.width(5.dp))
            Text("今天", fontSize = 10.sp, color = InkSub)
        }
    }
}
