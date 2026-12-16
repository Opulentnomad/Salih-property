package com.sanad.hadith.feature.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * Phase 1: the search field is shown but disabled, because there is nothing installed
 * to search. It is NOT presented as a working feature.
 */
@Composable
fun SearchScreen() {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    ScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_search)) }) {
        OutlinedTextField(
            value = "",
            onValueChange = {},
            enabled = status is DatasetStatus.Installed,
            label = { Text(stringResource(R.string.search_field_label)) },
            leadingIcon = { Icon(painterResource(DsR.drawable.ic_nav_search), contentDescription = null) },
            shape = MaterialTheme.shapes.extraLarge,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (status == DatasetStatus.NotInstalled) {
            InfoNotice(
                icon = DsR.drawable.ic_info,
                title = stringResource(R.string.search_unavailable_title),
                body = stringResource(R.string.search_unavailable_body),
            )
        }
        InfoNotice(
            icon = DsR.drawable.ic_info,
            title = stringResource(R.string.search_semantic_title),
            body = stringResource(R.string.search_semantic_body),
        )
    }
}
