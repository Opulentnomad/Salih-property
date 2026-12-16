package com.sanad.hadith.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.model.Highlight
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * Highlighted search matches. Colour is not the only cue: matches are also bold and
 * underlined, so they remain visible for colour-blind users and in monochrome.
 */
@Composable
fun highlighted(text: String, highlights: List<Highlight>): AnnotatedString {
    val style = SpanStyle(
        background = MaterialTheme.colorScheme.tertiaryContainer,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        fontWeight = FontWeight.Bold,
        textDecoration = TextDecoration.Underline,
    )
    return buildAnnotatedString {
        append(text)
        highlights.filter { it.start in 0..<it.end && it.end <= text.length }.forEach { addStyle(style, it.start, it.end) }
    }
}

/** One record in a list: reference line + (possibly shortened) text from the dataset. */
@Composable
fun RecordCard(
    record: HadithSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: AnnotatedString = AnnotatedString(record.text),
    maxLines: Int = 6,
    label: String? = null,
) {
    SanadCard(onClick = onClick, modifier = modifier.fillMaxWidth().testTag("record_${record.key}")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            if (label != null) MatchLabel(label)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.record_meta, record.collectionName, record.number),
                    style = LocalSanadTypography.current.reference,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text,
                style = LocalSanadTypography.current.hadithBody.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.1f, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.4f),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A small text label (never colour alone) describing how a record matched. */
@Composable
fun MatchLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.small)
            .padding(horizontal = SanadSpacing.xs, vertical = 2.dp),
    )
}

@Composable
fun LoadMoreFooter(loading: Boolean, canLoadMore: Boolean, onLoadMore: () -> Unit) {
    when {
        loading -> {
            val label = stringResource(R.string.loading)
            CircularProgressIndicator(Modifier.padding(SanadSpacing.md).size(28.dp).semantics { contentDescription = label }, strokeWidth = 2.dp)
        }
        canLoadMore -> TextButton(onClick = onLoadMore) { Text(stringResource(R.string.load_more)) }
    }
}

/** Shown wherever the installed data is a neutral test fixture, so it is never mistaken for real content. */
@Composable
fun TestDataBadge(datasetId: String?) {
    if (datasetId?.startsWith("fixture-") != true) return
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
        Text(
            stringResource(R.string.library_test_data_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = SanadSpacing.xs, vertical = SanadSpacing.xxs),
        )
    }
}
