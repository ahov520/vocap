package com.vocap.android.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vocap.android.data.BookMeta
import com.vocap.android.ui.components.BookCover
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.components.toast
import com.vocap.android.ui.theme.Bg
import com.vocap.android.ui.theme.Card2
import com.vocap.android.ui.theme.Ink
import com.vocap.android.ui.theme.InkSub
import com.vocap.android.ui.theme.Orange

/** 换本词书：深色列表。 */
@Composable
fun LibraryScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf<BookMeta?>(null) }
    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = Ink)
            }
            Text("换本词书", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(ui.catalog, key = { it.id }) { book ->
                val cur = book.id == ui.currentBookId
                val bp = ui.bookProgress[book.id]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (cur) Color(0xFF232A3A) else Card2)
                        .bouncyClick { confirm = book }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCover(book, width = 52.dp, height = 72.dp, fontSize = 14.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(book.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            if (cur) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Orange.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("在学", color = Orange, fontSize = 11.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text("${book.count} 词 · ${book.category}", color = InkSub, fontSize = 12.sp)
                        if (bp != null && bp.learned > 0) {
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF333A4A))
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth((bp.learned.toFloat() / book.count.coerceAtLeast(1)).coerceIn(0f, 1f))
                                        .height(3.dp)
                                        .background(Orange)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { book ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = Color(0xFF1E2330),
            title = { Text("切换到《${book.name}》？", color = Ink, fontSize = 17.sp) },
            text = { Text("切换后首页进度将显示该词书的学习数据。", color = InkSub, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    vm.switchBook(book.id)
                    toast(ctx, "已切换到 ${book.name}")
                }) { Text("确认切换", color = Orange) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("取消", color = InkSub) }
            },
        )
    }
}
