package com.vocap.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.vocap.android.data.BookMeta
import com.vocap.android.data.BookProgress
import com.vocap.android.ui.components.BookCover
import com.vocap.android.ui.components.colorFromHex
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.PageBg
import com.vocap.android.ui.theme.VocapGreen
import com.vocap.android.ui.theme.VocapGreenDark
import com.vocap.android.ui.theme.VocapGreenSoft

/** 词库：按分类浏览 10 本开源词书，切换当前学习的词书。 */
@Composable
fun LibraryScreen(vm: AppViewModel) {
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    var category by rememberSaveable { mutableStateOf("全部") }
    var pendingBook by remember { mutableStateOf<BookMeta?>(null) }

    val cats = remember(ui.catalog) { listOf("全部") + ui.catalog.map { it.category }.distinct() }
    val list = ui.catalog.filter { category == "全部" || it.category == category }
    val learnedTotal = ui.bookProgress.values.sumOf { it.learned }

    Box(Modifier.fillMaxSize().background(PageBg)) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("词库", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "共 ${ui.catalog.size} 本词书 · 累计已学 $learnedTotal 词",
                        fontSize = 12.sp,
                        color = InkSub,
                    )
                }
            }
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    cats.forEach { cat ->
                        val active = cat == category
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) Ink else Color.White)
                                .clickable { category = cat }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                cat,
                                fontSize = 13.sp,
                                color = if (active) Color.White else Ink,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
            items(list, key = { it.id }) { book ->
                val bp = ui.bookProgress[book.id] ?: BookProgress(0, book.count, 0, 0)
                BookRow(book, bp, isCurrent = book.id == ui.currentBookId) {
                    if (book.id == ui.currentBookId) {
                        toast(ctx, "正在学习这本词书")
                    } else {
                        pendingBook = book
                    }
                }
            }
        }
        if (ui.loading) {
            Box(
                Modifier.fillMaxSize().background(Color(0x77FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = VocapGreen)
            }
        }
    }

    pendingBook?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingBook = null },
            title = { Text("切换词书", fontWeight = FontWeight.SemiBold) },
            text = { Text("切换到《${book.name}》？\n已学进度会保留，随时可以切回来。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingBook = null
                    vm.switchBook(book.id)
                }) { Text("切换", color = VocapGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBook = null }) { Text("取消", color = InkSub) }
            },
        )
    }
}

@Composable
private fun BookRow(
    book: BookMeta,
    bp: BookProgress,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    book.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCurrent) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(VocapGreenSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("学习中", fontSize = 11.sp, color = VocapGreenDark, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                book.desc,
                fontSize = 11.sp,
                color = InkSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (bp.total > 0) bp.learned.toFloat() / bp.total else 0f },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = colorFromHex(book.color),
                trackColor = Color(0xFFEDF0F2),
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("已学 ${bp.learned} / ${bp.total}", fontSize = 11.sp, color = InkSub)
                Spacer(Modifier.weight(1f))
                if (!isCurrent) {
                    Text("点击切换 →", fontSize = 11.sp, color = VocapGreenDark)
                }
            }
        }
    }
}
