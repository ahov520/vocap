@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vocap.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.data.Word
import com.vocap.android.ui.components.HLine
import com.vocap.android.ui.components.PrefCard
import com.vocap.android.ui.components.PrefRow
import com.vocap.android.ui.components.SwitchRow
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.components.sceneResFor
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange
import com.vocap.android.ui.theme.Sheet

/** 学习页顶栏：‹ 0/10 … ★ ··· 菜单（学习偏好 / 沉浸场景 / 小窍门 / 纠错|举报）。 */
@Composable
fun StudyTopBar(
    vm: AppViewModel,
    ui: AppUiState,
    idx: Int,
    total: Int,
    word: Word,
    onBack: () -> Unit,
    onStar: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var prefsSheet by remember { mutableStateOf(false) }
    var sceneSheet by remember { mutableStateOf(false) }
    var tipsSheet by remember { mutableStateOf(false) }
    var reportSheet by remember { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(54.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = Ink, modifier = Modifier.size(20.dp))
        }
        Text("$idx/$total", color = Ink, fontSize = 17.sp, modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onStar) {
            Icon(Icons.Rounded.StarBorder, contentDescription = "收藏", tint = Ink, modifier = Modifier.size(26.dp))
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "更多", tint = Ink, modifier = Modifier.size(26.dp))
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF262C3A)),
            ) {
                MenuItem("学习偏好", Icons.Rounded.Tune) { menu = false; prefsSheet = true }
                MenuItem("沉浸场景", Icons.Rounded.MusicNote) { menu = false; sceneSheet = true }
                MenuItem("小窍门", Icons.Rounded.Lightbulb) { menu = false; tipsSheet = true }
                MenuItem("纠错 | 举报", Icons.Rounded.Build) { menu = false; reportSheet = true }
            }
        }
    }

    if (prefsSheet) StudyPrefsSheet(vm, ui) { prefsSheet = false }
    if (sceneSheet) SceneSheet(vm, ui) { sceneSheet = false }
    if (tipsSheet) TipsSheet { tipsSheet = false }
    if (reportSheet) ReportSheet(word) { reportSheet = false }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, color = Ink, fontSize = 16.sp) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
    )
}

@Composable
private fun SheetHandle() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .size(36.dp, 4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF3A4050))
    )
}

@Composable
private fun SheetTitle(title: String, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(34.dp)) {
        Text(
            title,
            color = Ink,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center),
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color(0xFF2A3040))
                .bouncyClick(onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun StudyPrefsSheet(vm: AppViewModel, ui: AppUiState, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Sheet,
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 26.dp)) {
            SheetTitle("学习偏好", onDismiss)
            Spacer(Modifier.height(12.dp))
            PrefCard {
                SwitchRow("听音选义题型", "只听发音，选出正确释义", ui.listenChoice) { vm.setListenChoice(it) }
            }
            PrefCard {
                SwitchRow("混淆项辨析", "显示选择题错误选项词义", ui.showConfusion) { vm.setShowConfusion(it) }
            }
            PrefCard {
                PrefRow("拼写", if (ui.spellEnabled) "全部开启" else "关闭") {
                    vm.setSpellEnabled(!ui.spellEnabled)
                }
                HLine()
                PrefRow("自动发音", if (ui.autoSpeak) "全部开启" else "关闭") {
                    vm.setAutoSpeak(!ui.autoSpeak)
                }
            }
        }
    }
}

@Composable
private fun SceneSheet(vm: AppViewModel, ui: AppUiState, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Sheet,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 26.dp)) {
            SheetTitle("沉浸场景", onDismiss)
            Spacer(Modifier.height(12.dp))
            val scenes = listOf(
                "bluebell" to "蓝铃花夜",
                "dusk" to "晚霞海面",
                "snow" to "雪岭松林",
                "reed" to "晴空芦苇",
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                scenes.forEach { (id, name) ->
                    val sel = ui.scene == id
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Orange.copy(alpha = 0.18f) else Card2)
                            .border(1.dp, if (sel) Orange else Color.Transparent, RoundedCornerShape(14.dp))
                            .bouncyClick { vm.setScene(id) }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(sceneResFor(id)),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(name, color = if (sel) Orange else Ink, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("选择后首页背景立即生效", color = InkSub, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TipsSheet(onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Sheet,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 26.dp)) {
            SheetTitle("小窍门", onDismiss)
            Spacer(Modifier.height(10.dp))
            val tips = listOf(
                "先选释义再看答案：主动回忆比直接看答案记得更牢。",
                "听音选义题型：只听发音选释义，可在学习偏好里开启或关闭。",
                "混淆项辨析：开启后，做错的选项会标出它原本对应的单词。",
                "拼写环节首字母已给出，输入正确会自动进入下一个词。",
                "每天睡前用「随手听」回顾 10 词，记忆更持久。",
            )
            PrefCard {
                tips.forEachIndexed { i, tip ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        Text("${i + 1}", color = Orange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 10.dp))
                        Text(tip, color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
                    }
                    if (i < tips.size - 1) HLine()
                }
            }
        }
    }
}

@Composable
private fun ReportSheet(word: Word, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Sheet,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 26.dp)) {
            SheetTitle("纠错 | 举报", onDismiss)
            Spacer(Modifier.height(6.dp))
            Text("当前词条：${word.text}", color = InkSub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(10.dp))
            PrefCard {
                PrefRow("释义有误") { toast(ctx, "已收到反馈，我们会尽快校对"); onDismiss() }
                HLine()
                PrefRow("发音问题") { toast(ctx, "已收到反馈，我们会尽快校对"); onDismiss() }
                HLine()
                PrefRow("例句问题") { toast(ctx, "已收到反馈，我们会尽快校对"); onDismiss() }
            }
        }
    }
}
