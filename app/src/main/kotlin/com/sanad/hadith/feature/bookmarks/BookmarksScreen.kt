package com.sanad.hadith.feature.bookmarks

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.EmptyState
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.core.designsystem.R as DsR

/** Bookmark features are built in Phase 4 on top of the user database. */
@Composable
fun BookmarksScreen() {
    ScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_bookmarks)) }) {
        EmptyState(
            icon = DsR.drawable.ic_nav_bookmarks,
            title = stringResource(R.string.bookmarks_empty_title),
            body = stringResource(R.string.bookmarks_empty_body),
            modifier = Modifier.padding(top = SanadSpacing.xl),
        )
    }
}
