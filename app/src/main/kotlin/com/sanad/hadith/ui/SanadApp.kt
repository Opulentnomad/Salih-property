package com.sanad.hadith.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sanad.hadith.feature.bookmarks.BookmarksScreen
import com.sanad.hadith.feature.home.HomeScreen
import androidx.navigation.toRoute
import com.sanad.hadith.feature.hadith.HadithDetailScreen
import com.sanad.hadith.feature.library.ChapterScreen
import com.sanad.hadith.feature.library.CollectionScreen
import com.sanad.hadith.feature.library.LibraryScreen
import com.sanad.hadith.feature.library.RecordListScreen
import com.sanad.hadith.navigation.ChapterRoute
import com.sanad.hadith.navigation.CollectionRoute
import com.sanad.hadith.navigation.HadithRoute
import com.sanad.hadith.navigation.RecordListRoute
import com.sanad.hadith.feature.search.SearchScreen
import com.sanad.hadith.feature.settings.SettingsScreen
import com.sanad.hadith.feature.verification.VerificationScreen
import com.sanad.hadith.navigation.BookmarksRoute
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanad.hadith.domain.model.ReadingSettings
import com.sanad.hadith.navigation.HomeRoute
import com.sanad.hadith.navigation.LibraryRoute
import com.sanad.hadith.navigation.SearchRoute
import com.sanad.hadith.navigation.SettingsRoute
import com.sanad.hadith.navigation.DatasetsRoute
import com.sanad.hadith.navigation.LicensesRoute
import com.sanad.hadith.feature.licenses.LicensesScreen
import com.sanad.hadith.feature.datasets.DatasetsScreen
import com.sanad.hadith.navigation.TopLevelDestination
import com.sanad.hadith.navigation.VerificationRoute

/** Root composable: bottom navigation + navigation graph. */
@Composable
fun SanadApp(navController: NavHostController = rememberNavController()) {
    val reading by appContainer().preferencesRepository.readingSettings.collectAsStateWithLifecycle(ReadingSettings())
    CompositionLocalProvider(LocalReadingSettings provides reading) { AppShell(navController) }
}

@Composable
private fun AppShell(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { top -> destination?.hierarchy?.any { it.hasRoute(top.route::class) } == true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    TopLevelDestination.entries.forEach { top ->
                        val selected = destination?.hierarchy?.any { it.hasRoute(top.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateToTopLevel(top) },
                            icon = { Icon(painterResource(top.icon), contentDescription = null) },
                            label = {
                                // Five labels share the width: they grow with the system font up to 1.3x, then stop,
                                // so no name is split mid-word or cut. Icons stay, and TalkBack reads the full name.
                                val density = androidx.compose.ui.platform.LocalDensity.current
                                androidx.compose.runtime.CompositionLocalProvider(
                                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, minOf(density.fontScale, 1.3f)),
                                ) {
                                    // On narrow screens the label shrinks just enough to fit (not below 10sp).
                                    val style = MaterialTheme.typography.labelMedium
                                    androidx.compose.foundation.text.BasicText(
                                        stringResource(top.label),
                                        style = style.copy(color = androidx.compose.material3.LocalContentColor.current),
                                        maxLines = 1,
                                        softWrap = false,
                                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize),
                                    )
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("nav_${top.name.lowercase()}"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController = navController, startDestination = HomeRoute, modifier = Modifier.padding(padding)) {
            val openRecord: (String) -> Unit = { navController.navigate(HadithRoute(it)) }
            val back: () -> Unit = { navController.popBackStack() }
            composable<HomeRoute> {
                HomeScreen(
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenDestination = { navController.navigateToTopLevel(it) },
                    onOpenRecord = openRecord,
                )
            }
            composable<LibraryRoute> { LibraryScreen(onOpenCollection = { navController.navigate(CollectionRoute(it)) }) }
            composable<CollectionRoute> { entry ->
                val id = entry.toRoute<CollectionRoute>().collectionId
                CollectionScreen(
                    collectionId = id,
                    onBack = back,
                    onOpenChapter = { navController.navigate(ChapterRoute(it)) },
                    onOpenAllRecords = { navController.navigate(RecordListRoute(id)) },
                )
            }
            composable<ChapterRoute> { entry ->
                ChapterScreen(
                    chapterId = entry.toRoute<ChapterRoute>().chapterId,
                    onBack = back,
                    onOpenChapter = { navController.navigate(ChapterRoute(it)) },
                    onOpenRecord = openRecord,
                )
            }
            composable<RecordListRoute> { entry ->
                RecordListScreen(entry.toRoute<RecordListRoute>().collectionId, onBack = back, onOpenRecord = openRecord)
            }
            composable<HadithRoute> { entry -> HadithDetailScreen(entry.toRoute<HadithRoute>().key, onBack = back) }
            composable<SearchRoute> { SearchScreen(onOpenRecord = openRecord) }
            composable<VerificationRoute> { VerificationScreen(onOpenRecord = openRecord) }
            composable<BookmarksRoute> { BookmarksScreen(onOpenRecord = openRecord) }
            composable<SettingsRoute> { SettingsScreen(onBack = { navController.popBackStack() }, onOpenDatasets = { navController.navigate(DatasetsRoute) }, onOpenLicenses = { navController.navigate(LicensesRoute) }) }
            composable<DatasetsRoute> { DatasetsScreen(onBack = { navController.popBackStack() }) }
            composable<LicensesRoute> { LicensesScreen(onBack = { navController.popBackStack() }) }
        }
    }
}

private fun NavHostController.navigateToTopLevel(top: TopLevelDestination) {
    navigate(top.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
