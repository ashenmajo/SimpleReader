package com.ashenmajo.simplereader.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ashenmajo.simplereader.ReaderActivity
import com.ashenmajo.simplereader.data.Book
import com.ashenmajo.simplereader.data.parseChapter
import com.ashenmajo.simplereader.data.readChapterContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val DETAIL_TABS = listOf("概述", "目录")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DetailPage(
    book: Book,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    val context = LocalContext.current
    var tabIndex by rememberSaveable(book.uri.toString()) { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(pageCount = { DETAIL_TABS.size })

    LaunchedEffect(pagerState.currentPage) { tabIndex = pagerState.currentPage }
    LaunchedEffect(tabIndex) { pagerState.animateScrollToPage(tabIndex) }

    var chapters by remember(book.uri) { mutableStateOf<List<String>>(emptyList()) }
    var chaptersLoading by remember(book.uri) { mutableStateOf(false) }
    var tocRequested by remember(book.uri) { mutableStateOf(false) }

    LaunchedEffect(tabIndex) {
        if (tabIndex == 1) tocRequested = true
    }
    LaunchedEffect(tocRequested, book.uri) {
        if (!tocRequested || chapters.isNotEmpty() || chaptersLoading) return@LaunchedEffect
        chaptersLoading = true
        chapters = withContext(Dispatchers.IO) {
            parseChapter(context, book.uri).map { path ->
                readChapterContent(context, book.uri, path)
            }
        }
        chaptersLoading = false
    }

    Scaffold(
        modifier = Modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {

                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    IconButton(
                        {onBack()}
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },

            )
        },
    ) { p ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val heroHeight = maxHeight * 0.50f

            Column(modifier = Modifier.fillMaxSize()) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // 背景：模糊图 + 渐变
                    if (book.cover != null) {
                        Image(
                            book.cover.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().blur(30.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                    )

                    Box(
                        modifier = Modifier
                            .padding(p)
                            .fillMaxSize()
                    ) {
                        Text(
                            book.title,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .align(Alignment.TopStart)
                        )

                        Row(
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .align(Alignment.BottomStart),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (book.cover != null) {
                                with(sharedTransitionScope) {
                                    Image(
                                        book.cover.asImageBitmap(),
                                        contentDescription = "封面",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .sharedElement(
                                                rememberSharedContentState(key = "cover-${book.uri}"),
                                                animatedVisibilityScope = animatedVisibilityScope,
                                                boundsTransform = { _, _ -> tween(300) }
                                            )
                                            .height(250.dp)
                                            .aspectRatio(2f / 3f)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .height(250.dp)
                                    .padding(start = 16.dp)
                            ) {
                                Text("作者", style = MaterialTheme.typography.titleSmall)
                                Text(book.author, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(16.dp))
                                Text("出版方", style = MaterialTheme.typography.titleSmall)
                                Text(book.publisher, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(16.dp))
                                Text("出版时间", style = MaterialTheme.typography.titleSmall)
                                Text(book.publishDate, style = MaterialTheme.typography.titleMedium)

                                Spacer(Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        context.startActivity(
                                            Intent(context, ReaderActivity::class.java)
                                                .putExtra(ReaderActivity.EXTRA_URI, book.uri.toString())
                                                .putExtra(ReaderActivity.EXTRA_TITLE, book.title)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("开始阅读")
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.width(150.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = tabIndex,
                        divider = {}
                        ) {
                        DETAIL_TABS.forEachIndexed { index, name ->
                            Tab(
                                selected = tabIndex == index,
                                onClick = { tabIndex = index },
                                text = { Text(name) },
                                selectedContentColor = MaterialTheme.colorScheme.primary,
                                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f)
                ) { page ->
                    when (page) {
                        0 -> IntroTab(book)
                        else -> TocTab(chapters, chaptersLoading)
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroTab(book: Book) {
    val others = book.contributors.filter { it != book.author }

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                "简介",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = book.description.ifBlank { "暂无简介" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (book.description.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TocTab(chapters: List<String>, loading: Boolean) {
    when {
        loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp
            )
        }

        chapters.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "没有目录",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            itemsIndexed(chapters) { index, title ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(32.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
