@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.vocap.android.ui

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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.vocap.android.data.Fsrs
import com.vocap.android.data.StudyItem
import com.vocap.android.data.StudySession
import com.vocap.android.data.Word
import com.vocap.android.ui.components.ExampleCard
import com.vocap.android.ui.components.MeaningCard
import com.vocap.android.ui.components.VocapPrimaryButton
import com.vocap.android.ui.theme.ErrorRed
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.VocapGreen
import com.vocap.android.ui.theme.VocapGreenDark
import com.vocap.android.ui.theme.VocapGreenSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun phoneticOf(word: Word, accent: String): String {
    return if (accent == "uk") word.uk.ifBlank { word.us } else word.us.ifBlank { word.uk }
}

/**
 * 学习 / 复习页。
 * learn：词卡浏览 → 4 选 1 选释义 → 拼写 → 本组完成。
 * review：回忆卡（显示答案）→ 不认识 / 模糊 / 认识（FSRS 评分）→ 完成。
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

    Box(Modifier.fillMaxSize().background(Color.White)) {
        if (!loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VocapGreen)
            }
        } else {
            val s = session
            if (s == null) {
                EmptySession(mode, exit)
            } else if (mode == "review") {
                ReviewContent(vm, s, exit)
            } else {
                LearnContent(vm, s, exit)
            }
        }
    }
}

@Composable
private fun EmptySession(mode: String, onExit: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = Ink)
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

@Composable
private fun StudyTopBar(idx: Int, total: Int, fraction: Float, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = Ink)
        }
        LinearProgressIndicator(
            progress = { ((idx + fraction) / total.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = VocapGreen,
            trackColor = Color(0xFFE9EDF0),
        )
        Spacer(Modifier.width(12.dp))
        Text("${minOf(idx + 1, total)}/$total", fontSize = 13.sp, color = InkSub)
        Spacer(Modifier.width(14.dp))
    }
}

// ------------------------------------------------------------------ 学习流程

@Composable
private fun LearnContent(vm: AppViewModel, session: StudySession, onExit: () -> Unit) {
    val scope = rememberCoroutineScope()
    val ui by vm.ui.collectAsState()
    val accent = ui.accent
    val items = session.items

    var idx by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("card") } // card | quiz | spell
    var hadError by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(-1) }
    var options by remember { mutableStateOf(listOf<String>()) }
    var spelling by remember { mutableStateOf("") }
    var wrongChar by remember { mutableStateOf<Char?>(null) }
    var shownAnswer by remember { mutableStateOf(false) }
    var doneCount by remember { mutableIntStateOf(0) }
    var exIndex by remember { mutableIntStateOf(0) }

    if (idx >= items.size) {
        DoneContent("本组学习完成", "新学 $doneCount 个单词 · 记得明天来复习", onExit)
        return
    }

    val item = items[idx]
    val word = item.word
    val target = word.text.lowercase().filter { it.isLetter() }

    LaunchedEffect(idx, phase) {
        if ((phase == "card") && vm.ui.value.autoSpeak) vm.speakWord(word)
    }

    val finishCurrent: () -> Unit = {
        scope.launch {
            vm.finishLearnWord(word.id, hadError || shownAnswer)
            doneCount += 1
            idx += 1
            phase = "card"
            hadError = false
            selected = -1
            options = emptyList()
            spelling = ""
            shownAnswer = false
            wrongChar = null
            exIndex = 0
        }
    }

    val goQuiz: () -> Unit = {
        scope.launch {
            options = vm.buildOptions(word, items)
            selected = -1
            phase = "quiz"
        }
    }

    val goSpell: () -> Unit = {
        if (target.length <= 1) {
            finishCurrent()
        } else {
            spelling = target.take(1)
            phase = "spell"
        }
    }

    Column(Modifier.fillMaxSize()) {
        StudyTopBar(
            idx = idx,
            total = items.size,
            fraction = when (phase) {
                "quiz" -> 0.45f
                "spell" -> 0.8f
                else -> 0.1f
            },
            onBack = onExit,
        )

        when (phase) {
            "card" -> LearnCard(
                word = word,
                accent = accent,
                exIndex = exIndex,
                onNextExample = { exIndex++ },
                onSpeak = { vm.speakWord(word) },
                onNext = goQuiz,
            )
            "quiz" -> LearnQuiz(
                word = word,
                accent = accent,
                options = options,
                selected = selected,
                onSelect = { i ->
                    selected = i
                    if (options.getOrNull(i) != word.mainTrans) hadError = true
                },
                onSpeak = { vm.speakWord(word) },
                onContinue = goSpell,
            )
            else -> LearnSpell(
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
}

@Composable
private fun LearnCard(
    word: Word,
    accent: String,
    exIndex: Int,
    onNextExample: () -> Unit,
    onSpeak: () -> Unit,
    onNext: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(word.text, fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(4.dp))
                    val ph = phoneticOf(word, accent)
                    if (ph.isNotEmpty()) {
                        Text("/$ph/", fontSize = 14.sp, color = InkSub)
                    }
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        Icons.Rounded.VolumeUp,
                        contentDescription = "发音",
                        tint = VocapGreenDark,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            if (word.examples.isNotEmpty()) {
                val ex = word.examples[exIndex % word.examples.size]
                ExampleCard(ex, word.text)
                if (word.examples.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            "${exIndex % word.examples.size + 1}/${word.examples.size} · 点击切换",
                            fontSize = 11.sp,
                            color = InkSub,
                            modifier = Modifier.clickable { onNextExample() },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            MeaningCard(word.trans, word.enDef)
            Spacer(Modifier.height(16.dp))
            Text(
                "词形提示 · ${word.text.length} 个字母",
                fontSize = 11.sp,
                color = InkSub,
            )
            Spacer(Modifier.height(100.dp))
        }
        VocapPrimaryButton(
            text = "记住了，下一步",
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        )
    }
}

@Composable
private fun LearnQuiz(
    word: Word,
    accent: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onSpeak: () -> Unit,
    onContinue: () -> Unit,
) {
    val hasAnswer = selected >= 0
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(6.dp))
        Text(word.text, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            val ph = phoneticOf(word, accent)
            if (ph.isNotEmpty()) Text("/$ph/", fontSize = 14.sp, color = InkSub)
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onSpeak, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Rounded.VolumeUp,
                    contentDescription = "发音",
                    tint = VocapGreenDark,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("选出正确的中文释义", fontSize = 12.sp, color = InkSub)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            options.forEachIndexed { i, opt ->
                val correct = opt == word.mainTrans
                val chosen = i == selected
                val bg = when {
                    !hasAnswer -> Color.White
                    correct -> VocapGreenSoft
                    chosen -> Color(0xFFFFEBEB)
                    else -> Color(0xFFFAFBFC)
                }
                val borderColor = when {
                    !hasAnswer -> Color(0xFFE6E9ED)
                    correct -> VocapGreen
                    chosen -> ErrorRed
                    else -> Color(0xFFEDF0F2)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(1.2.dp, borderColor, RoundedCornerShape(14.dp))
                        .clickable(enabled = !hasAnswer) { onSelect(i) }
                        .padding(horizontal = 14.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        ('A' + i).toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            hasAnswer && correct -> VocapGreenDark
                            hasAnswer && chosen -> ErrorRed
                            else -> InkSub
                        },
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        opt,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = if (hasAnswer && chosen && !correct) ErrorRed else Ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasAnswer && correct) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = VocapGreen,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (hasAnswer) {
                Spacer(Modifier.height(4.dp))
                VocapPrimaryButton(
                    text = if (options.getOrNull(selected) == word.mainTrans) "继续" else "记下正确释义，继续",
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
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
        Spacer(Modifier.height(4.dp))
        Text("看中文释义，拼出单词", fontSize = 12.sp, color = InkSub)
        Spacer(Modifier.height(8.dp))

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
                    .background(Color(0xFFF5F7F9))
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
                            .background(if (filled) Color.White else Color(0xFFF1F3F5))
                            .border(
                                1.dp,
                                if (filled) VocapGreen else Color(0xFFE1E5E9),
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
                color = VocapGreenDark,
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
                            .background(if (isWrong) ErrorRed else Color(0xFFF2F4F6))
                            .clickable { onKey(ch) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            ch.uppercase(),
                            fontSize = 16.sp,
                            color = if (isWrong) Color.White else Ink,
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
                    .background(Color(0xFFF2F4F6))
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
    val scope = rememberCoroutineScope()
    val ui by vm.ui.collectAsState()
    val accent = ui.accent
    val items = session.items

    var idx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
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
            fraction = if (revealed) 0.7f else 0.1f,
            onBack = onExit,
        )

        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(word.text, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(4.dp))
            val ph = phoneticOf(word, accent)
            if (ph.isNotEmpty()) Text("/$ph/", fontSize = 14.sp, color = InkSub)
            Spacer(Modifier.height(6.dp))
            IconButton(onClick = { vm.speakWord(word) }) {
                Icon(
                    Icons.Rounded.VolumeUp,
                    contentDescription = "发音",
                    tint = VocapGreenDark,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        if (!revealed) {
            Spacer(Modifier.weight(1f))
            Text("先回想它的意思，再显示答案", fontSize = 12.sp, color = InkSub)
            Spacer(Modifier.height(14.dp))
            VocapPrimaryButton("显示答案", { revealed = true }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(40.dp))
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (word.examples.isNotEmpty()) {
                    ExampleCard(word.examples.first(), word.text)
                    Spacer(Modifier.height(14.dp))
                }
                MeaningCard(word.trans, word.enDef, fontSize = 19.sp)
                Spacer(Modifier.height(12.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GradeButton("不认识", ErrorRed, Modifier.weight(1f)) { grade(Fsrs.AGAIN) }
                GradeButton("模糊", Color(0xFFF0A63A), Modifier.weight(1f)) { grade(Fsrs.HARD) }
                GradeButton("认识", VocapGreen, Modifier.weight(1f)) { grade(Fsrs.GOOD) }
            }
        }
    }
}

@Composable
private fun GradeButton(text: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(color)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
            Modifier.size(84.dp).clip(CircleShape).background(VocapGreenSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = VocapGreen,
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
