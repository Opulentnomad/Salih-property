package com.sanad.hadith.feature.library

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

/** Phase 1: no dataset is installed, so the library shows an honest empty state. */
@Composable
fun LibraryScreen() {
    ScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_library)) }) {
        EmptyState(
            icon = DsR.drawable.ic_nav_library,
            title = stringResource(R.string.library_empty_title),
            body = stringResource(R.string.library_empty_body),
            modifier = Modifier.padding(top = SanadSpacing.xl),
        )
    }
}
