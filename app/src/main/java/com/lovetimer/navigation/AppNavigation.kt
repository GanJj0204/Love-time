package com.lovetimer.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lovetimer.anniversary.AnniversaryScreen
import com.lovetimer.design.DesignDetailScreen
import com.lovetimer.design.ThemeGalleryScreen
import com.lovetimer.design.WidgetEditorScreen
import com.lovetimer.home.HomeScreen
import com.lovetimer.settings.DiagnosticsScreen
import com.lovetimer.settings.LockWallpaperScreen
import com.lovetimer.lockscreen.LockOverlayScreen
import com.lovetimer.settings.SettingsScreen
import com.lovetimer.widget.MyWidgetsScreen

private data class Tab(val route: String, val icon: String, val label: String)

private val tabs = listOf(
    Tab("home", "♥", "홈"),
    Tab("anniversary", "📅", "기념일"),
    Tab("gallery", "🎨", "갤러리"),
    Tab("widgets", "▦", "내 위젯"),
    Tab("settings", "⚙", "설정"),
)

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val inEditor = current?.startsWith("editor") == true

    fun goTab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!inEditor) NavigationBar {
                tabs.forEach { t ->
                    val selected = current == t.route ||
                        (t.route == "gallery" && current?.startsWith("design") == true) ||
                        (t.route == "settings" && (current == "test" || current == "lockwall" || current == "lockoverlay"))
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            // 이미 그 탭의 하위 화면(상세·배경 모드 등)에 있으면 탭의 첫 화면으로 돌아간다
                            if (selected && current != t.route) nav.popBackStack(t.route, inclusive = false)
                            else goTab(t.route)
                        },
                        icon = { Text(t.icon, fontSize = 18.sp) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") {
                HomeScreen(
                    onOpenTest = { nav.navigate("test") { launchSingleTop = true } },
                    onOpenGallery = { goTab("gallery") },
                )
            }
            composable("anniversary") { AnniversaryScreen() }
            composable("gallery") {
                ThemeGalleryScreen(
                    onOpen = { id -> nav.navigate("design/$id") },
                    onNew = { nav.navigate("editor/0") },
                )
            }
            composable("design/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments?.getLong("id") ?: 0L
                DesignDetailScreen(
                    id = id,
                    onEdit = { editId -> nav.navigate("editor/$editId") },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("editor/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
                val id = e.arguments?.getLong("id") ?: 0L
                WidgetEditorScreen(id) { savedId ->
                    nav.popBackStack()
                    if (savedId != null) nav.navigate("design/$savedId") {
                        popUpTo("gallery")
                    }
                }
            }
            composable("widgets") { MyWidgetsScreen() }
            composable("test") {
                DiagnosticsScreen(
                    onOpenLockWallpaper = { nav.navigate("lockwall") { launchSingleTop = true } },
                    onOpenLockOverlay = { nav.navigate("lockoverlay") { launchSingleTop = true } },
                )
            }
            composable("lockwall") { LockWallpaperScreen(onBack = { nav.popBackStack() }) }
            composable("lockoverlay") { LockOverlayScreen(onBack = { nav.popBackStack() }) }
            composable("settings") {
                SettingsScreen(
                    onOpenTest = { nav.navigate("test") { launchSingleTop = true } },
                    onOpenLockWallpaper = { nav.navigate("lockwall") { launchSingleTop = true } },
                    onOpenLockOverlay = { nav.navigate("lockoverlay") { launchSingleTop = true } },
                )
            }
        }
    }
}
