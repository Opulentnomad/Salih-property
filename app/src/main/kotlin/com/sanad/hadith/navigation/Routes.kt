package com.sanad.hadith.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sanad.hadith.R
import kotlinx.serialization.Serializable
import com.sanad.hadith.core.designsystem.R as DsR

@Serializable data object HomeRoute
@Serializable data object LibraryRoute
@Serializable data object SearchRoute
@Serializable data object VerificationRoute
@Serializable data object BookmarksRoute
@Serializable data object SettingsRoute
@Serializable data object DatasetsRoute
@Serializable data object LicensesRoute
@Serializable data class CollectionRoute(val collectionId: String)
@Serializable data class ChapterRoute(val chapterId: Long)
@Serializable data class RecordListRoute(val collectionId: String)
@Serializable data class HadithRoute(val key: String)

/** The five primary destinations shown in the bottom navigation bar, in order. */
enum class TopLevelDestination(
    val route: Any,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    HOME(HomeRoute, R.string.nav_home, DsR.drawable.ic_nav_home),
    LIBRARY(LibraryRoute, R.string.nav_library, DsR.drawable.ic_nav_library),
    SEARCH(SearchRoute, R.string.nav_search, DsR.drawable.ic_nav_search),
    VERIFICATION(VerificationRoute, R.string.nav_verification, DsR.drawable.ic_nav_verification),
    BOOKMARKS(BookmarksRoute, R.string.nav_bookmarks, DsR.drawable.ic_nav_bookmarks),
}
