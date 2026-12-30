package com.vocap.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.ui.components.Avatar
import com.vocap.android.ui.components.bgResForBook
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.OrangeNum
import com.vocap.android.ui.theme.VocapGreenDark
import com.vocap.android.util.Dates

/**
 * 首页：全屏风景背景 + 签到卡片 + 词书大标题 + Learn / Review 磨砂卡片。
 * 布局参照「不背单词」安卓版首页。
 */
@Composable
fun HomeScreen(
    vm: AppViewModel,
    onLearn: () -> Unit,
    onReview: () -> Unit,
    onOpenDashboard: () -> Unit,
) {
    val ui by vm.ui.collectAsState()
    val home = ui.home ?: return
    val ctx = LocalContext.current

    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(bgResForBook(home.book.id)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x14000000), Color(0x00000000), Color(0x22000000))
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(30.dp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onOpenDashboard) {
                    Icon(Icons.Rounded.BarChart, contentDescription = "学习数据", tint = Ink)
                }
            }

            Spacer(Modifier.weight(0.20f))

            CheckInCard(
                checkedIn = home.checkedIn,
                streak = home.streak,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                if (!home.checkedIn) {
                    vm.checkIn()
                    toast(ctx, "签到成功")
                } else {
                    toast(ctx, "今天已签到")
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                home.book.eng,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                home.book.name,
                fontSize = 13.sp,
                color = Ink.copy(alpha = 0.68f),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Spacer(Modifier.weight(0.30f))

            home.wordOfDay?.let { w ->
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        w.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Ink.copy(alpha = 0.80f),
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = { vm.speakWord(w) }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = "发音",
                            tint = Ink.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                HomeActionCard("Learn", home.learnLeft, Modifier.weight(1f)) {
                    if (home.learnLeft <= 0) {
                        toast(
                            ctx,
                            if (home.newLeft <= 0) "这本词书的新词已全部学完" else "今日新词已学完，点 Review 复习吧"
                        )
                    } else {
                        onLearn()
                    }
                }
                HomeActionCard("Review", home.dueCount, Modifier.weight(1f)) {
                    if (home.dueCount <= 0) toast(ctx, "暂无到期复习") else onReview()
                }
            }
            Spacer(Modifier.height(92.dp)) // 给底部导航留出空间
        }
    }
}

@Composable
private fun CheckInCard(
    checkedIn: Boolean,
    streak: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .width(98.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.72f))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (checkedIn) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = if (checkedIn) VocapGreenDark else Ink.copy(alpha = 0.85f),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (checkedIn) "已签到" else "签到",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
        )
        Text(Dates.todayDisplay(), fontSize = 11.sp, color = Ink.copy(alpha = 0.6f))
        if (checkedIn) {
            Text("连续 $streak 天", fontSize = 10.sp, color = VocapGreenDark)
        }
    }
}

@Composable
private fun HomeActionCard(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.82f))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(count.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = OrangeNum)
    }
}
