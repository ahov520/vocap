package com.vocap.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.components.Avatar
import com.vocap.android.ui.components.HLine
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.PageBg
import com.vocap.android.ui.theme.VocapGreen
import com.vocap.android.ui.theme.VocapGreenDark

/** 我的：个人卡片 + 学习设置 + 关于。 */
@Composable
fun MineScreen(vm: AppViewModel, onOpenDashboard: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val stats = ui.stats
    var showTargetDialog by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().background(PageBg).statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 118.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("我的", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(VocapGreen, VocapGreenDark)))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(50.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) { Avatar(40.dp) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Vocap 学习者", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "已连续签到 ${stats.streak} 天 · 累计学习 ${stats.totalLearned} 词",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
            ) {
                SettingRow(
                    title = "学习数据",
                    value = "今日 ${stats.todayLearned + stats.todayReviewed} 词",
                    onClick = onOpenDashboard,
                )
                HLine(Modifier.padding(horizontal = 16.dp))
                SettingRow(
                    title = "每日新词目标",
                    value = "${ui.dailyTarget} 词",
                    onClick = { showTargetDialog = true },
                )
                HLine(Modifier.padding(horizontal = 16.dp))
                SettingRow(
                    title = "发音口音",
                    value = if (ui.accent == "uk") "英音" else "美音",
                    onClick = { vm.setAccent(if (ui.accent == "uk") "us" else "uk") },
                )
                HLine(Modifier.padding(horizontal = 16.dp))
                SettingRow(
                    title = "进入学习页自动发音",
                    trailing = {
                        Switch(
                            checked = ui.autoSpeak,
                            onCheckedChange = { vm.setAutoSpeak(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VocapGreen,
                            ),
                        )
                    },
                )
            }
        }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
            ) {
                SettingRow(
                    title = "关于 Vocap Android",
                    value = "v1.0.0",
                    onClick = { showAbout = true },
                )
            }
        }

        item {
            Text(
                "界面布局参照「不背单词」安卓版复刻；词库来自 qwerty-learner 开源词表，例句来自 Tatoeba 与 dictionaryapi.dev，间隔重复算法为 FSRS-5。本项目与上述商业产品无任何关联。",
                fontSize = 11.sp,
                lineHeight = 17.sp,
                color = InkSub,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (showTargetDialog) {
        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            title = { Text("每日新词目标", fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    listOf(10, 20, 30, 50).forEach { n ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (ui.dailyTarget == n) Color(0xFFE6F7F0) else Color.Transparent)
                                .clickable {
                                    vm.setDailyTarget(n)
                                    showTargetDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$n 词 / 天", fontSize = 15.sp, color = Ink)
                            Spacer(Modifier.weight(1f))
                            if (ui.dailyTarget == n) {
                                Text("当前", fontSize = 12.sp, color = VocapGreenDark)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTargetDialog = false }) { Text("关闭", color = InkSub) }
            },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("关于 Vocap Android", fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text("Vocap Android v1.0.0", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "由 vocap 桌面版（Electron + Vue 3）移植而来的安卓背单词客户端。\n\n" +
                            "· 词库：qwerty-learner 开源词表（10 本）\n" +
                            "· 例句：Tatoeba（CC BY 2.0 FR）、dictionaryapi.dev\n" +
                            "· 释义：ECDICT\n" +
                            "· 记忆算法：FSRS-5（MIT）\n\n" +
                            "仅用于学习交流，与任何商业平台无关。",
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = InkSub,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("知道了", color = VocapGreenDark) }
            },
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String = "",
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) {
            Text(value, fontSize = 13.sp, color = InkSub)
        }
        if (trailing != null) trailing()
        if (onClick != null) {
            Spacer(Modifier.width(2.dp))
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFC4CAD1),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
