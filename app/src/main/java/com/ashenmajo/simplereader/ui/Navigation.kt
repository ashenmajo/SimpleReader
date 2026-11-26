package com.ashenmajo.simplereader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ashenmajo.simplereader.R
import com.ashenmajo.simplereader.data.Book
import kotlinx.coroutines.launch

object  Routes{
    const val HOME="home"
    const val DATA="data"
    const val SETTINGS="settings"
}

data class NavigationItem(
    val route: String,
    val icon: Int,
    val name: String
)

val items=listOf(
    NavigationItem(Routes.HOME, R.drawable.baseline_home_24,"首页"),
    NavigationItem(Routes.DATA, R.drawable.baseline_bar_chart_24,"数据"),
    NavigationItem(Routes.SETTINGS, R.drawable.baseline_settings_24,"设置"),
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MainScreen(){
    val navController= rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination=navBackStackEntry?.destination
    val homeGridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var detailBook by remember { mutableStateOf<Book?>(null) }
    var detailVisible by remember { mutableStateOf(false) }
    BackHandler(enabled = detailVisible) { detailVisible = false }
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    // 底栏无条件常驻，详情页打开时直接被覆盖层盖住，永不移动
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp)
                    ) {
                        items.forEach {item ->
                            NavigationBarItem(
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer,),
                                selected = currentDestination?.route==item.route,
                                icon ={Icon(painterResource(item.icon),contentDescription = item.name)},
                                label ={Text(item.name)},
                                onClick ={
                                    if (item.route== Routes.HOME&&currentDestination?.route== Routes.HOME) {
                                        scope.launch{
                                            homeGridState.animateScrollToItem(0)
                                        }
                                    }else{
                                        navController.navigate(item.route){
                                            popUpTo(navController.graph.findStartDestination().id){
                                                saveState=true
                                            }
                                            launchSingleTop=true
                                            restoreState=true
                                        }
                                    }

                                }
                            )
                        }
                    }
                }
            ){ p->

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.padding(p),
                        popExitTransition = { fadeOut(animationSpec = tween(300)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(300)) },
                        enterTransition = { fadeIn(animationSpec = tween(300, delayMillis = 100)) },
                        exitTransition = { fadeOut(animationSpec = tween(300)) }
                    ) {
                        composable(Routes.HOME) {
                            HomePage(
                                modifier = Modifier,
                                bookViewModel = viewModel(),
                                gridState = homeGridState,
                                selectedBook = if (detailVisible) detailBook else null,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                onBookClick = {
                                    detailBook = it
                                    detailVisible = true
                                }
                            )
                        }
                        composable(Routes.DATA) {
                            DataPage(modifier = Modifier)
                        }
                        composable(Routes.SETTINGS) {
                            SettingsPage(modifier = Modifier)
                        }
                }
            }

            AnimatedVisibility(
                visible = detailVisible,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(300))
            ) {
                detailBook?.let { book ->
                    DetailPage(
                        book = book,
                        onBack = { detailVisible = false },
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility
                    )
                }
            }
        }
    }
}
