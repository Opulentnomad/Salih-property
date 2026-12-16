package com.sanad.hadith.feature.verification

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * Phase 1: explains the four result categories and the limitations. The verification
 * engine itself is built in Phase 3, so input and button are disabled — not faked.
 */
@Composable
fun VerificationScreen() {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    val available = false // Engine arrives in Phase 3; never enabled before it exists.
    ScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_verification)) }) {
        OutlinedTextField(
            value = "",
            onValueChange = {},
            enabled = available,
            label = { Text(stringResource(R.string.verify_input_label)) },
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = {}, enabled = available, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.verify_button))
        }
        if (status == DatasetStatus.NotInstalled) {
            InfoNotice(
                icon = DsR.drawable.ic_info,
                title = stringResource(R.string.verify_unavailable_title),
                body = stringResource(R.string.verify_unavailable_body),
            )
        }

        SectionHeader(stringResource(R.string.verify_results_title))
        SanadCard(Modifier.fillMaxWidth()) {
            ResultCategoryRow(1, stringResource(R.string.verify_result_strong))
            ResultCategoryRow(2, stringResource(R.string.verify_result_partial))
            ResultCategoryRow(3, stringResource(R.string.verify_result_semantic))
            ResultCategoryRow(4, stringResource(R.string.verify_result_none))
        }

        InfoNotice(
            icon = DsR.drawable.ic_info,
            title = stringResource(R.string.verify_limitation_title),
            body = stringResource(R.string.verify_limitation_body),
        )
    }
}

/** Categories are identified by number and text, never by colour alone. */
@Composable
private fun ResultCategoryRow(number: Int, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm),
        modifier = Modifier.heightIn(min = 36.dp),
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(20.dp),
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
