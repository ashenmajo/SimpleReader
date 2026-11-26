package com.ashenmajo.simplereader.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ashenmajo.simplereader.R
import com.ashenmajo.simplereader.data.Book
import com.ashenmajo.simplereader.data.readBookBasic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.ashenmajo.simplereader.data.BookViewModel
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.ashenmajo.simplereader.FilePickerActivity
import com.ashenmajo.simplereader.ReaderActivity
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HomePage(modifier: Modifier,
             bookViewModel: BookViewModel,
             gridState: LazyGridState,
             selectedBook: Book?,
             sharedTransitionScope: SharedTransitionScope,
             onBookClick:(Book)-> Unit){
    val context= LocalContext.current
    val scope= rememberCoroutineScope()
    val books= bookViewModel.books

    val filePickerLauncher= rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ){result->
        if (result.resultCode== Activity.RESULT_OK){
            val paths = result.data?.getStringArrayListExtra("EXTRA_PATHS")

            if (!paths.isNullOrEmpty()) {

                scope.launch {
                    for (path in paths) {
                        val uri = Uri.fromFile(File(path))

                        val book = withContext(Dispatchers.IO) {
                            readBookBasic(context, uri)
                        }

                        bookViewModel.addBook(book)
                    }
                    //Toast.makeText(context, "已导入 $books.size本书", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val scrollBehavior= TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    //val showFloatButton=scrollBehavior.state.collapsedFraction>0.1f
    Scaffold(
        modifier= modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            BookshelfTopBar(scrollBehavior)
        },
        floatingActionButton = {

                ExtendedFloatingActionButton(
                    text = { Text("添加书籍")},
                    icon = { Icon(
                        Icons.Default.Add,
                        contentDescription = "添加书籍"
                    )},
                    onClick = {
                        val intent = Intent(context, FilePickerActivity::class.java)
                        filePickerLauncher.launch(intent)
                    },
                    expanded = scrollBehavior.state.collapsedFraction == 0f
                )
        }
    ) {p->
        Box(
            modifier= Modifier.fillMaxSize().padding(p),
        ){
            if (books.isEmpty()){
               Text(
                   "还没书喵~\n请点击右下角按钮导入书籍",
                   modifier= Modifier.align(Alignment.Center),
                   textAlign = TextAlign.Center,
                   color = MaterialTheme.colorScheme.onSurfaceVariant,
               )
            }
            else
            {
                LazyVerticalGrid(
                    modifier= Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp),
                    columns = GridCells.Adaptive(100.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    state = gridState
                ){
                    items(books, key = { it.uri }) { book ->
                        AnimatedVisibility(
                            visible = book.uri != selectedBook?.uri,
                            enter = fadeIn(tween(300)),
                            exit = fadeOut(tween(300)) + scaleOut(tween(300)),
                            modifier = Modifier.animateItem()
                        ) {
                            BookCar(
                                modifier = Modifier,
                                book = book,
                                onBookClick = onBookClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = this
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BookCar(
    modifier: Modifier,
    book: Book,
    onBookClick: (Book) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope
){
    with(sharedTransitionScope) {
        Column(
             modifier= modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier= Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors( MaterialTheme.colorScheme.surfaceContainer),
              //  elevation = CardDefaults.cardElevation(8.dp),
                onClick = {
                    onBookClick(book)
                }
            ){
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (book.cover!=null){
                        Image(
                            book.cover.asImageBitmap(),
                            modifier= Modifier
                                    .sharedElement(
                                        rememberSharedContentState(key = "cover-${book.uri}"),
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        boundsTransform = BoundsTransform { _, _ -> tween(300) }
                                    )
                                    .fillMaxWidth()
                                    .aspectRatio(2f/3f)
                                    .clip(RoundedCornerShape(10.dp)),
                            contentDescription = "封面",
                            contentScale = ContentScale.Crop
                        )
                    }else {
                        Image(
                            painterResource(R.drawable.ic_launcher_background),
                            modifier= Modifier.size(100.dp),

                            contentDescription = "未知封面",
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text(
                        book.title,
                        modifier= Modifier.fillMaxWidth() .padding(top = 10.dp, bottom = 10.dp, start = 5.dp, end = 5.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Start,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

        }
    }

}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfTopBar(scrollBehavior: TopAppBarScrollBehavior) {
    val density = LocalDensity.current
    val expanded = 120.dp
    val collapsed = 66.dp
    val state = scrollBehavior.state

    val limitPx = with(density) { (expanded - collapsed).toPx() }
    SideEffect {
        if (state.heightOffsetLimit != -limitPx) state.heightOffsetLimit = -limitPx
    }

    val f = state.collapsedFraction.coerceIn(0f, 1f)
    val barHeight = (expanded + with(density) { state.heightOffset.toDp() })
        .coerceIn(collapsed, expanded)
    val scrolledUnder = f > 0.99f

    val bg = if (scrolledUnder) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val fontSyle=if (f>0.5f){
        FontWeight.Normal
    }else  {
        FontWeight.Bold
    }

    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(bg) }
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(barHeight)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(y = 12.dp * (1f - f))
                .padding(start = 10.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable {  }
                .padding(start = 5.dp, end = 5.dp)
        ) {
            Text(
                "书架1",
                fontWeight = fontSyle,
                fontSize = lerp(28.sp, 22.sp, f),
                modifier = Modifier
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "切换分类",
                modifier = Modifier.size(lerp(28.dp, 22.dp, f))
            )
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .height(collapsed)
                .padding(end = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = {}
            ) {
                Icon(Icons.Default.Search, contentDescription = "搜索")
            }
        }
    }
}