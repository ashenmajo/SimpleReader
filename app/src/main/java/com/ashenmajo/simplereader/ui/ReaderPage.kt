package com.ashenmajo.simplereader.ui

import android.app.Activity
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashenmajo.simplereader.R
import com.ashenmajo.simplereader.data.parseChapter
import com.ashenmajo.simplereader.data.readChapterContent
import com.ashenmajo.simplereader.data.readChapterText
import com.ashenmajo.simplereader.data.textPaginate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChapterInfo(
    val path: String,
    val content: String
)

private data class FlatPage(
    val text: String,
    val chapterIndex: Int
)

private const val PREFETCH_CHAPTERS = 2

private const val FAR_JUMP_CHAPTERS = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderPage(modifier: Modifier, uri: Uri, title: String) {
    val context = LocalContext.current
    var chapters by remember { mutableStateOf<List<ChapterInfo>>(emptyList()) }
    var loadingChapters by remember { mutableStateOf(true) }
    var currentChapter by remember(uri) { mutableIntStateOf(0) }
    var pendingChapter by remember(uri) { mutableIntStateOf(-1) }
    var seeking by remember(uri) { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var bookMarked by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (bookMarked) 1.2f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(uri) {
        chapters = withContext(Dispatchers.IO) {
            parseChapter(context, uri).map { path ->
                ChapterInfo(path, readChapterContent(context, uri, path))
            }
        }
        loadingChapters = false
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(280.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "目录",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        selected = false,
                        onClick = {},
                        modifier = Modifier.padding(horizontal = 12.dp).padding(top = 8.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            unselectedContainerColor = Color.Transparent
                        )
                    )
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(chapters) { index, chapter ->
                            val isCurrent = index == currentChapter
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        text = chapter.content,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                selected = isCurrent,
                                onClick = {
                                    pendingChapter = index
                                    seeking = true
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,

        ) { p ->
            Box(
                modifier = modifier.fillMaxSize()
            ) {
                BoxWithConstraints(
                    Modifier.fillMaxSize().padding(p).padding(horizontal = 10.dp)
                ) {
                    val pageSize = IntSize(constraints.maxWidth, constraints.maxHeight)
                    val measurer = rememberTextMeasurer()
                    val style = MaterialTheme.typography.bodySmall.copy(fontSize = 20.sp, lineHeight = 28.sp)
                    val flatPages = remember(uri, pageSize, style) { mutableStateListOf<FlatPage>() }
                    val pagerState = rememberPagerState(pageCount = { flatPages.size })
                    var baseChapter by remember(uri, pageSize, style) { mutableIntStateOf(0) }
                    var paginatedThrough by remember(uri, pageSize, style) { mutableIntStateOf(0) }
                    var requestedThrough by remember(uri, pageSize, style) { mutableIntStateOf(1) }
                    val chapterStarts = remember(uri, pageSize, style) { mutableStateMapOf<Int, Int>() }

                    LaunchedEffect(
                        currentChapter,
                        pendingChapter,
                        chapters.size,
                        baseChapter,
                        paginatedThrough
                    ) {
                        if (chapters.isEmpty()) return@LaunchedEffect
                        val target = pendingChapter
                        if (target >= 0) {
                            val loadedEnd = baseChapter + paginatedThrough
                            val farAhead = target >= loadedEnd + FAR_JUMP_CHAPTERS
                            val behind = target < baseChapter
                            if (farAhead || behind) {
                                flatPages.clear()
                                chapterStarts.clear()
                                paginatedThrough = 0
                                baseChapter = maxOf(0, target - 1)
                            }
                            requestedThrough = minOf(chapters.size, target + 1)
                        } else {
                            if (flatPages.isEmpty() && baseChapter < currentChapter) {
                                baseChapter = currentChapter
                            }
                            requestedThrough = minOf(chapters.size, currentChapter + PREFETCH_CHAPTERS)
                        }
                    }

                    LaunchedEffect(chapters, pageSize, style, baseChapter) {
                        if (chapters.isEmpty()) return@LaunchedEffect

                        val startBase = baseChapter
                        var next = startBase + paginatedThrough
                        while (next < chapters.size) {

                            if (requestedThrough <= next) {
                                snapshotFlow { requestedThrough }.first { it > next }
                            }
                            val end = minOf(maxOf(requestedThrough, next + 1), chapters.size)
                            while (next < end) {
                                val chapterIndex = next
                                val text = withContext(Dispatchers.IO) {
                                    readChapterText(context, uri, chapters[chapterIndex].path)
                                }
                                val pages = withContext(Dispatchers.Default) {
                                    textPaginate(text, style, measurer, pageSize.width, pageSize.height)
                                }
                                if (baseChapter != startBase) return@LaunchedEffect
                                if (chapterStarts[chapterIndex] == null) {
                                    chapterStarts[chapterIndex] = flatPages.size
                                }
                                flatPages.addAll(pages.map { FlatPage(it.text, chapterIndex) })
                                next++
                                paginatedThrough = next - startBase
                            }
                        }
                    }

                    LaunchedEffect(pagerState, flatPages.size) {
                        snapshotFlow { pagerState.currentPage }.collect { page ->
                            flatPages.getOrNull(page)?.let { currentChapter = it.chapterIndex }
                        }
                    }

                    LaunchedEffect(pendingChapter, paginatedThrough, baseChapter, flatPages.size) {
                        val target = pendingChapter
                        if (target < 0 || chapters.isEmpty()) return@LaunchedEffect
                        val loadedThrough = baseChapter + paginatedThrough
                        if (target !in baseChapter until loadedThrough) return@LaunchedEffect
                        if (pagerState.pageCount == 0) {
                            pendingChapter = -1
                            seeking = false
                            return@LaunchedEffect
                        }
                        val startIndex = chapterStarts[target]
                            ?: flatPages.indexOfFirst { it.chapterIndex == target }
                        pagerState.scrollToPage(startIndex.coerceIn(0, pagerState.pageCount - 1))
                        currentChapter = target
                        pendingChapter = -1
                        seeking = false
                    }
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize().pointerInput(pagerState, showMenu) {
                            detectTapGestures { offset ->
                                if (showMenu) {
                                    showMenu = false
                                    return@detectTapGestures
                                }
                                val width = size.width
                                val height = size.height
                                when {
                                    offset.x < width * 0.3f -> {
                                        if (pagerState.currentPage > 0) {
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                        }
                                    }

                                    offset.x > width * 0.7f -> {
                                        if (pagerState.currentPage < pagerState.pageCount - 1) {
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                        }
                                    }

                                    offset.y > height * 0.3f && offset.y < height * 0.7f -> {
                                        showMenu = !showMenu
                                    }
                                }
                            }
                        },
                        beyondViewportPageCount = 1
                    ) { index ->
                        val page = flatPages.getOrNull(index)
                        if (page != null) {
                            Text(
                                text = page.text,
                                style = style,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
//这里的加载转圈显示在界面上有点不好看，所以注释掉了
//                    if (loadingChapters || (chapters.isNotEmpty() && (seeking || flatPages.isEmpty()))) {
//                        CircularProgressIndicator(
//                            modifier = Modifier.align(Alignment.Center).size(32.dp),
//                            color = MaterialTheme.colorScheme.primary,
//                            strokeWidth = 3.dp
//                        )
//                    }
                }

                AnimatedVisibility(
                    visible = showMenu,
                    enter = slideInVertically(initialOffsetY = { -it }),
                    exit = slideOutVertically(targetOffsetY = { -it })
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp))
                            .statusBarsPadding()
                            .height(56.dp)
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            modifier = Modifier,
                            onClick = {
                                (context as Activity).finish()
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = chapters.getOrNull(currentChapter)?.content ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            modifier = Modifier,
                            onClick = {
                                bookMarked = !bookMarked
                            }
                        ) {
                            Icon(
                                painter = if (bookMarked) {
                                    painterResource(R.drawable.bookmark_filled)
                                } else {
                                    painterResource(R.drawable.bookmark)
                                },
                                contentDescription = "收藏",
                                modifier = Modifier.size(25.dp).scale(scale),
                                tint = if (bookMarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                //由于使用AnimatedVisibility会出现ToolBar卡一下的问题，查了好久也没解决，干脆直接自己实现了
                val toolBarOffset by animateDpAsState(
                    targetValue = if (showMenu) 0.dp else 100.dp,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp)
                        .offset(y = toolBarOffset)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            scope.launch { drawerState.open() }
                            showMenu = false
                        }) {
                            Icon(
                                painterResource(R.drawable.menu),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "目录"
                            )
                        }
                        IconButton(onClick = { }) {
                            Icon(
                                painterResource(R.drawable.contrast),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "明暗切换"
                            )
                        }
                        IconButton(onClick = { }) {
                            Icon(
                                painterResource(R.drawable.text_fields),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "样式"
                            )
                        }
                        IconButton(onClick = { }) {
                            Icon(
                                Icons.Default.Settings,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "设置"
                            )
                        }
                        IconButton(onClick = { }) {
                            Icon(
                                Icons.Default.MoreVert,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "更多"
                            )
                        }
                    }
                }
            }
        }
    }
}