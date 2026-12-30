@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.vocap.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.vocap.android.data.Fsrs
import com.vocap.android.data.StudyItem
import com.vocap.android.data.StudySession
import com.vocap.android.data.Word
import com.vocap.android.ui.components.ExampleCard
import com.vocap.android.ui.components.HLine
import com.vocap.android.ui.components.MeaningCard
import com.vocap.android.ui.components.PrefCard
import com.vocap.android.ui.components.PrefRow
import com.vocap.android.ui.components.SwitchRow
import com.vocap.android.ui.components.VocapPrimaryButton
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Bg
import com.vocap.android.ui.theme.Card
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.Divider
import com.vocap.android.ui.theme.GreenAccent
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange
import com.vocap.android.ui.theme.RedAccent
import com.vocap.android.ui.theme.Sheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun phoneticOf(word: Word, accent: String): String {
    return if (accent == "uk") word.uk.ifBlank { word.us } else word.us.ifBlank { word.uk }
}

/** 拆分 "n. 保护；节约，保存" → ("n.", "保护；节约，保存") */
private fun splitPos(s: String): Pair<String, String> {
    val t = s.trim()
    val i = t.indexOf(' ')
    if (i in 1..6) {
        val head = t.substring(0, i)
        if (head.endsWith(".") && head.count { it.isLetter() } >= 1) {
            return head to t.substring(i + 1).trim()
        }
    }
    return "" to t
}

/**
 * 学习 / 复习页（深色 · 仿不背单词界面）。
 * learn：4 选 1 释义 → 上滑释义面板 → 拼写（可关） → 下一个。
 * review：回忆卡 → 看答案 → 不认识 / 模糊 / 认识（FSRS 评分）。
 */
@Composable
fun StudyScreen(vm: AppViewModel, mode: String, onExit: () -> Unit) {
    var session by remember { mutableStateOf<StudySession?>(null) }
    var loaded by remember { mutableStateOf(false) }
    val startAt = remember { System.currentTimeMillis() }

    val exit: () -> Unit = {
        val secs = ((System.currentTimeMillis() - startAt) / 1000).toInt()
        vm.addDuration(secs)
        onExit()
    }

    BackHandler { exit() }

    LaunchedEffect(mode) {
        session = vm.buildSession(mode)
        loaded = true
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF171A23), Bg, Bg)))
    ) {
        if (!loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Orange)
            }
        } else {
            val s = session
            when {
                s == null -> EmptySession(mode, exit)
                mode == "review" -> ReviewContent(vm, s, exit)
                else -> LearnContent(vm, s, exit)
            }
        }
    }
}

@Composable
private fun EmptySession(mode: String, onExit: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = Ink, modifier = Modifier.size(20.dp))
            }
        }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Text(
                if (mode == "review") "暂无到期复习" else "今日新词已学完",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (mode == "review") "先去 Learn 学几个新词吧" else "明天再来，或者去 Review 复习",
                fontSize = 13.sp,
                color = InkSub,
            )
            Spacer(Modifier.height(24.dp))
            VocapPrimaryButton("返回", onExit, Modifier.width(180.dp))
            Spacer(Modifier.weight(1.3f))
        }
    }
}

// ------------------------------------------------------------------ 顶栏与公共组件

@Composable
private fun StudyTopBar(
    idx: Int,
    total: Int,
    onBack: () -> Unit,
    onStar: () -> Unit,
    onPrefs: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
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
                MenuItem("学习偏好", Icons.Rounded.Tune) { menu = false; onPrefs() }
                MenuItem("沉浸场景", Icons.Rounded.MusicNote) { menu = false }
                MenuItem("小窍门", Icons.Rounded.Lightbulb) { menu = false }
                MenuItem("纠错 | 举报", Icons.Rounded.Build) { menu = false }
            }
        }
    }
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
private fun WordHead(word: Word, accent: String, onSpeak: () -> Unit, fontSize: TextUnit = 52.sp) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = word.text,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically { it / 8 }) togetherWith fadeOut(tween(120))
            },
            label = "word",
        ) { w ->
            Text(w, color = Ink, fontSize = fontSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.bouncyClick(onSpeak),
        ) {
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Card).padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (accent == "uk") "英" else "美", color = InkSub, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = InkSub, modifier = Modifier.size(14.dp))
                }
            }
            val ph = phoneticOf(word, accent)
            if (ph.isNotEmpty()) {
                Spacer(Modifier.width(10.dp))
                Text("/$ph/", color = InkSub, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun RevealButton(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.bouncyClick(onClick),
        ) {
            Text(text, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.size(14.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(RedAccent))
        }
    }
}

@Composable
private fun AnswerSheet(
    word: Word,
    accent: String,
    onSpeak: () -> Unit,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Sheet,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(36.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF3A4050))
            )
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(word.text, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (accent == "uk") "英" else "美", color = InkSub, fontSize = 13.sp)
                        val ph = phoneticOf(word, accent)
                        if (ph.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Text("/$ph/", color = InkSub, fontSize = 14.sp)
                        }
                    }
                }
                IconButton(onClick = onSpeak) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = "发音", tint = Orange)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = InkSub)
                }
            }
            if (word.examples.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                ExampleCard(word.examples.first(), word.text, height = 150.dp)
            }
            Spacer(Modifier.height(12.dp))
            MeaningCard(word.trans, word.enDef)
            Spacer(Modifier.height(16.dp))
            VocapPrimaryButton("记住了，继续", onContinue, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StudyPrefsSheet(vm: AppViewModel, ui: AppUiState, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Sheet,
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 26.dp)) {
            Box(Modifier.fillMaxWidth().height(34.dp)) {
                Text(
                    "学习偏好",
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
                        .bouncyClick(onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Ink, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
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

// ------------------------------------------------------------------ 学习流程

@Composable
private fun LearnContent(vm: AppViewModel, session: StudySession, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui by vm.ui.collectAsState()
    val accent = ui.accent
    val items = session.items

    var idx by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("quiz") } // quiz | spell
    var options by remember { mutableStateOf(listOf<String>()) }
    var selected by remember { mutableIntStateOf(-1) }
    var revealed by remember { mutableStateOf(false) }
    var sheetOpen by remember { mutableStateOf(false) }
    var prefsSheet by remember { mutableStateOf(false) }
    var hadError by remember { mutableStateOf(false) }
    var spelling by remember { mutableStateOf("") }
    var wrongChar by remember { mutableStateOf<Char?>(null) }
    var shownAnswer by remember { mutableStateOf(false) }
    var doneCount by remember { mutableIntStateOf(0) }

    if (idx >= items.size) {
        DoneContent("本组学习完成", "新学 $doneCount 个单词 · 记得明天来复习", onExit)
        return
    }

    val item = items[idx]
    val word = item.word
    val target = word.text.lowercase().filter { it.isLetter() }

    LaunchedEffect(idx) {
        phase = "quiz"
        selected = -1
        revealed = false
        sheetOpen = false
        hadError = false
        spelling = ""
        shownAnswer = false
        wrongChar = null
        options = vm.buildOptions(word, items)
        if (vm.ui.value.autoSpeak) vm.speakWord(word)
    }

    val finishCurrent: () -> Unit = {
        scope.launch {
            vm.finishLearnWord(word.id, hadError || shownAnswer)
            doneCount += 1
            idx += 1
        }
    }

    val nextStep: () -> Unit = {
        sheetOpen = false
        if (phase == "quiz" && ui.spellEnabled && target.length > 1) {
            spelling = target.take(1)
            phase = "spell"
        } else {
            finishCurrent()
        }
    }

    val onReveal: () -> Unit = {
        if (!revealed) {
            revealed = true
            sheetOpen = true
        } else {
            nextStep()
        }
    }

    Column(Modifier.fillMaxSize()) {
        StudyTopBar(
            idx = idx,
            total = items.size,
            onBack = onExit,
            onStar = { toast(ctx, "已加入生词本") },
            onPrefs = { prefsSheet = true },
        )

        if (phase == "quiz") {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(36.dp))
                WordHead(word = word, accent = accent, onSpeak = { vm.speakWord(word) })
                Spacer(Modifier.height(44.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    options.forEachIndexed { i, opt ->
                        val correct = opt == word.mainTrans
                        val chosen = i == selected
                        val bg by animateColorAsState(
                            targetValue = when {
                                !revealed -> Card
                                correct -> GreenAccent.copy(alpha = 0.22f)
                                chosen -> RedAccent.copy(alpha = 0.22f)
                                else -> Card
                            },
                            animationSpec = tween(220),
                            label = "optBg",
                        )
                        val (pos, body) = splitPos(opt)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .bouncyClick(enabled = !revealed) {
                                    selected = i
                                    if (!correct) hadError = true
                                    revealed = true
                                    sheetOpen = true
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                        ) {
                            if (pos.isNotEmpty()) {
                                Text(pos, color = InkSub, fontSize = 12.sp)
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                body,
                                color = if (revealed && chosen && !correct) RedAccent else Ink,
                                fontSize = 18.sp,
                                lineHeight = 25.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(8.dp))
                RevealButton(text = if (revealed) "继续" else "看答案", onClick = onReveal)
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "abc",
                        color = InkSub,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).bouncyClick {
                            if (ui.spellEnabled && target.length > 1) {
                                sheetOpen = false
                                spelling = target.take(1)
                                phase = "spell"
                            } else {
                                toast(ctx, "可在「学习偏好」中开启拼写")
                            }
                        },
                    )
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "查词",
                            tint = InkSub,
                            modifier = Modifier.size(24.dp).bouncyClick {
                                revealed = true
                                sheetOpen = true
                            },
                        )
                    }
                    Text(
                        "熟",
                        color = InkSub,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).bouncyClick { finishCurrent() },
                    )
                }
            }
        } else {
            LearnSpell(
                word = word,
                target = target,
                spelling = spelling,
                wrongChar = wrongChar,
                shownAnswer = shownAnswer,
                onKey = { ch ->
                    if (spelling.length < target.length) {
                        if (target[spelling.length] == ch) {
                            spelling += ch
                            if (spelling.length == target.length) {
                                scope.launch {
                                    delay(240)
                                    finishCurrent()
                                }
                            }
                        } else {
                            hadError = true
                            wrongChar = ch
                            scope.launch {
                                delay(240)
                                if (wrongChar == ch) wrongChar = null
                            }
                        }
                    }
                },
                onBackspace = {
                    if (spelling.length > 1) spelling = spelling.dropLast(1)
                },
                onShowAnswer = {
                    shownAnswer = true
                    hadError = true
                },
                onNext = finishCurrent,
            )
        }
    }

    if (sheetOpen) {
        AnswerSheet(
            word = word,
            accent = accent,
            onSpeak = { vm.speakWord(word) },
            onDismiss = { sheetOpen = false },
            onContinue = { sheetOpen = false; nextStep() },
        )
    }
    if (prefsSheet) {
        StudyPrefsSheet(vm = vm, ui = ui, onDismiss = { prefsSheet = false })
    }
}

@Composable
private fun LearnSpell(
    word: Word,
    target: String,
    spelling: String,
    wrongChar: Char?,
    shownAnswer: Boolean,
    onKey: (Char) -> Unit,
    onBackspace: () -> Unit,
    onShowAnswer: () -> Unit,
    onNext: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(8.dp))
        Text("看中文释义，拼出单词", fontSize = 12.sp, color = InkSub)
        Spacer(Modifier.height(10.dp))

        if (shownAnswer) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(word.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.width(8.dp))
                Text("（正确答案）", fontSize = 12.sp, color = InkSub)
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Card2)
                    .padding(14.dp)
            ) {
                word.trans.take(3).forEachIndexed { i, line ->
                    if (i > 0) Spacer(Modifier.height(4.dp))
                    Text(line, fontSize = 17.sp, lineHeight = 24.sp, color = Ink)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var letterIdx = 0
            word.text.forEach { ch ->
                if (ch.isLetter()) {
                    val o = letterIdx
                    val filled = o < spelling.length || shownAnswer
                    val c = when {
                        o < spelling.length -> spelling[o].toString()
                        shownAnswer -> target[o].toString()
                        o == 0 -> target[0].toString()
                        else -> ""
                    }
                    Box(
                        Modifier
                            .size(32.dp, 42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (filled) Card2 else Color(0xFF171A22))
                            .border(
                                1.dp,
                                if (filled) Orange else Divider,
                                RoundedCornerShape(8.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            c.uppercase(),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                        )
                    }
                    letterIdx += 1
                } else {
                    Box(
                        Modifier.height(42.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(ch.toString(), fontSize = 19.sp, color = InkSub)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("首字母已给出 · 输入正确会自动进入下一个词", fontSize = 11.sp, color = InkSub)

        Spacer(Modifier.weight(1f))

        if (shownAnswer) {
            VocapPrimaryButton("下一个", onClick = onNext, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
        } else {
            SpellKeyboard(onKey = onKey, onBackspace = onBackspace, wrongChar = wrongChar)
            Spacer(Modifier.height(8.dp))
            Text(
                "不会？点这里查看答案",
                fontSize = 12.sp,
                color = Orange,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable { onShowAnswer() },
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SpellKeyboard(onKey: (Char) -> Unit, onBackspace: () -> Unit, wrongChar: Char?) {
    val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { ch ->
                    val isWrong = wrongChar == ch
                    Box(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isWrong) RedAccent else Card)
                            .clickable { onKey(ch) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            ch.uppercase(),
                            fontSize = 16.sp,
                            color = Ink,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .weight(3f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Card)
                    .clickable { onBackspace() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Backspace, contentDescription = "退格", tint = Ink)
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

// ------------------------------------------------------------------ 复习流程

@Composable
private fun ReviewContent(vm: AppViewModel, session: StudySession, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui by vm.ui.collectAsState()
    val accent = ui.accent
    val items = session.items

    var idx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var prefsSheet by remember { mutableStateOf(false) }
    var doneCount by remember { mutableIntStateOf(0) }
    var requeueCount by remember { mutableIntStateOf(0) }
    var handled by remember { mutableStateOf(false) }

    if (idx >= items.size) {
        DoneContent("今日复习完成", "本次复习 $doneCount 个单词", onExit)
        return
    }

    val item = items[idx]
    val word = item.word

    LaunchedEffect(idx, revealed) {
        if (!revealed && vm.ui.value.autoSpeak) vm.speakWord(word)
    }

    val grade: (Int) -> Unit = { rating ->
        if (!handled) {
            handled = true
            scope.launch {
                vm.gradeReview(word.id, rating, countStat = !item.requeued)
                doneCount += 1
                if (rating == Fsrs.AGAIN && requeueCount < 3) {
                    items.add(item.copy(requeued = true))
                    requeueCount += 1
                }
                idx += 1
                revealed = false
                handled = false
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        StudyTopBar(
            idx = idx,
            total = items.size,
            onBack = onExit,
            onStar = { toast(ctx, "已加入生词本") },
            onPrefs = { prefsSheet = true },
        )

        if (!revealed) {
            Spacer(Modifier.height(48.dp))
            WordHead(word = word, accent = accent, onSpeak = { vm.speakWord(word) })
            Spacer(Modifier.weight(1f))
            RevealButton(text = "看答案", onClick = { revealed = true })
            Spacer(Modifier.height(44.dp))
        } else {
            Spacer(Modifier.height(16.dp))
            WordHead(word = word, accent = accent, onSpeak = { vm.speakWord(word) }, fontSize = 40.sp)
            Spacer(Modifier.height(18.dp))
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (word.examples.isNotEmpty()) {
                    ExampleCard(word.examples.first(), word.text, height = 150.dp)
                }
                MeaningCard(word.trans, word.enDef, fontSize = 19.sp)
                Spacer(Modifier.height(4.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GradeButton("不认识", RedAccent, Modifier.weight(1f)) { grade(Fsrs.AGAIN) }
                GradeButton("模糊", Orange, Modifier.weight(1f)) { grade(Fsrs.HARD) }
                GradeButton("认识", GreenAccent, Modifier.weight(1f)) { grade(Fsrs.GOOD) }
            }
        }
    }

    if (prefsSheet) {
        StudyPrefsSheet(vm = vm, ui = ui, onDismiss = { prefsSheet = false })
    }
}

@Composable
private fun GradeButton(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .bouncyClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color(0xFF14161C), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DoneContent(title: String, subtitle: String, onExit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.8f))
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(Card2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = Orange,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, fontSize = 14.sp, color = InkSub)
        Spacer(Modifier.height(28.dp))
        VocapPrimaryButton(
            "完成",
            onExit,
            Modifier.fillMaxWidth().padding(horizontal = 48.dp),
        )
        Spacer(Modifier.weight(1f))
    }
}
