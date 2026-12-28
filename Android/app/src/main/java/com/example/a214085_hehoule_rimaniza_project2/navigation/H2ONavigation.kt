package com.example.a214085_hehoule_rimaniza_project2.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.a214085_hehoule_rimaniza_project2.HydrationApplication
import com.example.a214085_hehoule_rimaniza_project2.screens.*
import com.example.a214085_hehoule_rimaniza_project2.viewmodel.HydrationViewModel
import com.example.a214085_hehoule_rimaniza_project2.viewmodel.SaveResult

object Routes {
    const val HOME = "home"
    const val ADD = "add"
    const val HISTORY = "history"
    const val PLAN = "plan"
    const val GOAL = "goal"
    const val WEATHER = "weather"
    const val COMMUNITY = "community"
    const val DETAIL = "detail/{id}"
    fun detail(id: Long) = "detail/$id"
}

@Composable
fun H2OFlowApp() {
    val application = LocalContext.current.applicationContext as HydrationApplication
    // 导航容器外获取唯一共享实例，避免每个页面分别创建。
    val vm: HydrationViewModel = viewModel(factory = HydrationViewModel.factory(application.repository, application.weatherRepository, application.locationSource, application.communityRepository))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val connected by vm.connectedUiState.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val back: () -> Unit = { nav.popBackStack() }
    val add: () -> Unit = { nav.navigate(Routes.ADD) { launchSingleTop = true } }
    val goal: () -> Unit = { nav.navigate(Routes.GOAL) { launchSingleTop = true } }

    // 定位页与社区页互相切换时复用前一个页面，保留未提交的表单。
    fun switchPage(route: String) {
        if (nav.previousBackStackEntry?.destination?.route == route) nav.popBackStack()
        else nav.navigate(route) { launchSingleTop = true }
    }

    // 只有数据库写入成功才跳转；旋转后由新的界面接收未处理的成功通知。
    LaunchedEffect(vm, nav, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.saveResults.collect { result ->
                when (result) {
                    SaveResult.RECORD_SAVED -> nav.navigate(Routes.HISTORY) {
                        popUpTo(Routes.HOME)
                        launchSingleTop = true
                    }
                    SaveResult.RECORD_DELETED -> { if (nav.currentDestination?.route == Routes.DETAIL) nav.popBackStack(); Unit }
                    SaveResult.GOAL_SAVED -> { if (nav.currentDestination?.route == Routes.GOAL) nav.popBackStack(); Unit }
                }
            }
        }
    }

    Scaffold { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.loadError != null) {
            Column(Modifier.padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(state.loadError.orEmpty())
                Button(onClick = vm::loadData) { Text("Retry") }
            }
        } else {
            NavHost(navController = nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
                composable(Routes.HOME) {
                    DashboardScreen(state, add,
                        { nav.navigate(Routes.HISTORY) { launchSingleTop = true } },
                        { nav.navigate(Routes.PLAN) { launchSingleTop = true } }, goal,
                        onNewDay = { vm.startNewDay() },
                        onWeather = { switchPage(Routes.WEATHER) },
                        onCommunity = { switchPage(Routes.COMMUNITY) })
                }
                composable(Routes.WEATHER) {
                    WeatherScreen(connected, back, vm::locateAndLoadWeather, vm::locationPermissionDenied,
                        vm::stopLocationRequest,
                        { nav.navigate(Routes.PLAN) { launchSingleTop = true } },
                        { switchPage(Routes.COMMUNITY) })
                }
                composable(Routes.COMMUNITY) {
                    CommunityScreen(connected, back, vm::connectCommunity, vm::disconnectCommunity,
                        { switchPage(Routes.WEATHER) }, vm::publishPoint, vm::deletePoint)
                }
                composable(Routes.ADD) { AddIntakeScreen(back) { name, amount -> vm.saveEntry(name, amount) } }
                composable(Routes.HISTORY) { HistoryScreen(state, back, add) { nav.navigate(Routes.detail(it)) } }
                composable(Routes.PLAN) { PlanScreen(state, back, add, goal) }
                composable(Routes.GOAL) { GoalScreen(state, back, vm::updateGoal) }
                composable(Routes.DETAIL, arguments = listOf(navArgument("id") { type = NavType.LongType })) { route ->
                    val id = route.arguments?.getLong("id")
                    DetailScreen(state.entries.find { it.id == id }, back,
                        onSave = { name, amount -> if (id == null) "Record unavailable." else vm.saveEntry(name, amount, id) },
                        onDelete = { if (id != null) vm.deleteEntry(id) })
                }
            }
        }
    }
    // 写入期间阻止重复点击，避免连续插入相同记录。
    if (state.isSaving) Dialog(onDismissRequest = {}, properties = DialogProperties(
        dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = MaterialTheme.shapes.medium) {
            Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp))
                Text("Saving...")
            }
        }
    }
    state.operationError?.let { error ->
        AlertDialog(onDismissRequest = vm::dismissError, title = { Text("Change not saved") },
            text = { Text(error) }, confirmButton = { TextButton(onClick = vm::dismissError) { Text("OK") } })
    }
}
