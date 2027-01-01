package com.mstudio.mawaqit.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.MushafPages
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The mushaf the way it is printed: one page at a time, 604 pages, swiped left and right.
 * The page numbers come from the same text file the reader uses, so the two views agree.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MushafScreen(startPage: Int, onBack: () -> Unit) {
    val c = LocalMqColors.current
    val context = LocalContext.current
    val pager = rememberPagerState(initialPage = (startPage - 1).coerceIn(0, MushafPages.TOTAL - 1)) {
        MushafPages.TOTAL
    }
    // A printed page is dense; this size fits a page like page 2 without cutting a line.
    var fontSize by remember { mutableStateOf(1.2f) }
    var chrome by remember { mutableStateOf(true) }

    // Every page he lands on counts towards the reading stats, the same way the reader does.
    LaunchedEffect(pager.currentPage) {
        val page = pager.currentPage + 1
        val today = java.time.LocalDate.now().toString()
        withContext(Dispatchers.IO) { runCatching { Store.db.markPages(today, listOf(page)) } }
    }

    Column(Modifier.fillMaxSize()) {
        if (chrome) {
            TopBar(title = "المصحف", onBack = onBack) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface)
                            .clickable { fontSize = (fontSize - 0.1f).coerceAtLeast(0.8f) },
                        contentAlignment = Alignment.Center
                    ) { MqIc(MqIcon.Minus, 17.dp, c.textSec) }
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(c.surface)
                            .clickable { fontSize = (fontSize + 0.1f).coerceAtMost(1.6f) },
                        contentAlignment = Alignment.Center
                    ) { MqIc(MqIcon.Plus, 17.dp, c.textSec) }
                }
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
            val page = index + 1
            val ayahs = remember(page) { MushafPages.page(context, page) }
            val heading = remember(page) { MushafPages.heading(context, page) }
            Column(
                Modifier.fillMaxSize().padding(horizontal = MqDims.margin)
                    .clickable { chrome = !chrome }
            ) {
                if (ayahs.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("بيحمّل الصفحة…", style = MqType.helper, color = c.textSec)
                    }
                    return@Column
                }
                // Header: the surah this page belongs to, on its own line so nothing collides.
                Text(
                    heading, style = MqType.cardTitle, color = c.gold,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp),
                    textAlign = TextAlign.Center
                )
                Box(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                ) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // One paragraph for the whole page, so every line but the last is stretched
                        // to the full width the way a printed mushaf is.
                        Text(
                            buildString {
                                ayahs.forEach { a ->
                                    append(a.text)
                                    append(" ﴿")
                                    append(arabicPageNumber(a.ayah))
                                    append("﴾ ")
                                }
                            },
                            style = MqType.verse.copy(
                                fontFamily = com.mstudio.mawaqit.ui.MushafFamily,
                                fontSize = (24 * fontSize).sp,
                                lineHeight = (50 * fontSize).sp,
                                textAlign = TextAlign.Justify,
                                lineBreak = LineBreak.Paragraph
                            ),
                            color = c.textPri,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }
                // The page number sits under the card, outside the scroll, so it is always visible
                // the way it is on a printed page.
                Text(
                    "﴿ ${arabicPageNumber(page)} ﴾",
                    style = MqType.label.copy(fontSize = 13.sp), color = c.gold,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "اسحب يمين أو شمال للصفحة اللي بعدها · دوس على الصفحة تخفي الشريط",
                    style = MqType.label, color = c.textTer, modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/** Page and ayah numbers in Arabic-Indic digits, like the printed mushaf. */
private fun arabicPageNumber(n: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return n.toString().map { digits[it - '0'] }.joinToString("")
}
