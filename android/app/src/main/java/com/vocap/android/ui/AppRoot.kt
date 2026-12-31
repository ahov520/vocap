package com.vocap.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vocap.android.ui.components.bouncyClick
import com.vocap.android.ui.theme.Bg

@Composable
fun AppRoot(vm: AppViewModel) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "main") {
        composable("main") { MainScreen(vm, nav) }
        composable(
            "study/{mode}",
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { entry ->
            val mode = entry.arguments?.getString("mode") ?: "learn"
            StudyScreen(vm, mode) {
                vm.refreshAll()
                nav.popBackStack()
            }
        }
        composable("library") {
            LibraryScreen(vm) { nav.popBackStack() }
        }
        composable("listening") {
            ListeningScreen(vm) { nav.popBackStack() }
        }
    }
}

@Composable
private fun MainScreen(vm: AppViewModel, nav: NavHostController) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().background(Bg)) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "tab",
        ) { t ->
            when (t) {
                0 -> HomeScreen(
                    vm = vm,
                    onOpenMine = { tab = 2 },
                    onLearn = { nav.navigate("study/learn") },
                    onReview = { nav.navigate("study/review") },
                )
                1 -> MyContentScreen(
                    vm = vm,
                    onOpenLibrary = { nav.navigate("library") },
                    onOpenListening = { nav.navigate("listening") },
                )
                else -> MyLearningScreen(
                    vm = vm,
                    onOpenLibrary = { nav.navigate("library") },
                )
            }
        }
        BottomBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun BottomBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier = Modifier) {
    val icons = listOf(Icons.Rounded.School, Icons.Rounded.Style, Icons.Rounded.Wallpaper)
    val labels = listOf("学习", "我的内容", "我的学习")
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000))))
            .navigationBarsPadding()
            .padding(bottom = 4.dp)
            .height(62.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icons.forEachIndexed { i, icon ->
                val scale by animateFloatAsState(
                    targetValue = if (i == tab) 1.18f else 1f,
                    animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
                    label = "tabScale",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .bouncyClick { onTab(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = labels[i],
                        tint = if (i == tab) Color.White else Color.White.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                }
            }
        }
    }
}
