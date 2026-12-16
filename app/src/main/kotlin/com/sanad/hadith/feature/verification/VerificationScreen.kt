package com.sanad.hadith.feature.verification

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.model.Highlight
import com.sanad.hadith.domain.model.SourceReference
import com.sanad.hadith.domain.verification.ComparedPart
import com.sanad.hadith.domain.verification.MatchEvidence
import com.sanad.hadith.domain.verification.VerificationCategory
import com.sanad.hadith.domain.verification.VerificationClassifier
import com.sanad.hadith.domain.verification.VerificationResult
import com.sanad.hadith.ui.MatchLabel
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.TestDataBadge
import com.sanad.hadith.ui.appContainer
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.ui.highlighted
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * Text verification against the installed records (spec §8.E, docs/VERIFICATION_RULES.md).
 * Exactly one of four categories is shown, with the evidence and its limits. There are no
 * percentages and no verdicts: gradings appear only as attributed in the dataset.
 */
@Composable
fun VerificationScreen(onOpenRecord: (String) -> Unit) {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    val container = appContainer()
    val vm = viewModel { VerificationViewModel(container.verificationRepository) }
    val installed = status is DatasetStatus.Installed

    ScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_verification)) }) {
        if (installed) TestDataBadge((status as DatasetStatus.Installed).datasetId)
        OutlinedTextField(
            value = vm.input,
            onValueChange = vm::onInputChange,
            enabled = installed,
            label = { Text(stringResource(R.string.verify_input_label)) },
            textStyle = LocalSanadTypography.current.hadithBody.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
            minLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("verify_input"),
        )
        Button(
            onClick = vm::verify,
            enabled = installed && vm.input.isNotBlank() && !vm.running,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("verify_button"),
        ) { Text(stringResource(R.string.verify_button)) }

        if (status == DatasetStatus.NotInstalled) {
            InfoNotice(DsR.drawable.ic_info, stringResource(R.string.verify_unavailable_title), stringResource(R.string.verify_unavailable_body))
        }
        if (vm.running) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                Text(stringResource(R.string.verify_running), style = MaterialTheme.typography.bodyMedium)
            }
        }
        vm.result?.let { ResultSection(it, onOpenRecord) }

        SectionHeader(stringResource(R.string.verify_results_title))
        SanadCard(Modifier.fillMaxWidth()) {
            VerificationCategory.entries.forEach { CategoryRow(it, selected = vm.result?.category == it) }
        }
        InfoNotice(DsR.drawable.ic_info, stringResource(R.string.verify_limitation_title), stringResource(R.string.verify_limitation_body))
    }
}

@Composable
private fun categoryLabel(c: VerificationCategory) = stringResource(
    when (c) {
        VerificationCategory.STRONG_TEXTUAL_MATCH -> R.string.verify_result_strong
        VerificationCategory.PARTIAL_TEXTUAL_MATCH -> R.string.verify_result_partial
        VerificationCategory.SEMANTIC_SIMILARITY -> R.string.verify_result_semantic
        VerificationCategory.NO_RESULT -> R.string.verify_result_none
    },
)

private fun VerificationCategory.number() = ordinal + 1

@Composable
private fun ResultSection(r: VerificationResult, onOpenRecord: (String) -> Unit) {
    SectionHeader(stringResource(R.string.verify_result_heading))
    SanadCard(Modifier.fillMaxWidth().testTag("verify_result_${r.category.name.lowercase()}")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            Text(
                "${r.category.number()}. ${categoryLabel(r.category)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            when (r.category) {
                VerificationCategory.STRONG_TEXTUAL_MATCH -> Body(stringResource(R.string.verify_strong_body))
                VerificationCategory.PARTIAL_TEXTUAL_MATCH -> Body(stringResource(R.string.verify_partial_body))
                VerificationCategory.SEMANTIC_SIMILARITY -> Body(stringResource(R.string.verify_semantic_body))
                VerificationCategory.NO_RESULT -> {
                    Body(stringResource(R.string.verify_none_title), Modifier.testTag("verify_none_title"))
                    Body(stringResource(R.string.verify_none_body), Modifier.testTag("verify_none_body"))
                }
            }
        }
    }
    if (r.matches.isNotEmpty()) {
        SectionHeader(stringResource(R.string.verify_matches_heading))
        r.matches.forEach { EvidenceCard(it, onOpenRecord) }
    }
    TransparencyCard(r)
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = modifier)

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)

@Composable
private fun EvidenceCard(m: MatchEvidence, onOpenRecord: (String) -> Unit) {
    val ext = LocalSanadTypography.current
    val bodyStyle = ext.hadithBody.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.1f, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.4f)
    SanadCard(Modifier.fillMaxWidth().testTag("evidence_${m.hadith.key}")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                Text(
                    stringResource(R.string.record_meta, m.hadith.collectionName, m.hadith.number),
                    style = ext.reference, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f),
                )
                MatchLabel(categoryLabel(m.category))
            }

            // The matching passage, highlighted inside the compared text.
            SubHeading(stringResource(R.string.verify_matching_passage))
            val (passage, ranges) = passage(m.comparedText, m.highlights)
            Text(highlighted(passage, ranges), style = bodyStyle, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("passage_${m.hadith.key}"))
            Caption(stringResource(if (m.comparedPart == ComparedPart.MATN) R.string.verify_compared_matn else R.string.verify_compared_full))

            // The original record, as stored (highlights only when the whole text was compared).
            SubHeading(stringResource(R.string.verify_original_record))
            var expanded by rememberSaveable(m.hadith.key) { mutableStateOf(false) }
            val original = if (m.comparedPart == ComparedPart.FULL_TEXT) highlighted(m.hadith.text, m.highlights) else AnnotatedString(m.hadith.text)
            Text(original, style = bodyStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = if (expanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) R.string.verify_show_less else R.string.verify_show_full))
            }

            // Why it matched: counts only, never a percentage or a score.
            SubHeading(stringResource(R.string.verify_explain_title))
            val mt = m.metrics
            Body(stringResource(R.string.verify_explain_in_order, mt.matchedInOrder, mt.inputWords))
            Body(stringResource(R.string.verify_explain_run, mt.longestRun))
            Body(stringResource(R.string.verify_explain_coverage, mt.matchedInOrder, mt.recordWords))

            SubHeading(stringResource(R.string.hadith_references))
            Body(stringResource(R.string.hadith_reference_canonical) + ": " + isolate(m.canonicalReference))
            m.references.forEach { Caption(referenceLine(it)) }

            SubHeading(stringResource(R.string.verify_grading_title))
            if (m.gradings.isEmpty()) {
                Caption(stringResource(R.string.hadith_gradings_none), Modifier.testTag("evidence_gradings_none"))
            } else m.gradings.forEach { g ->
                Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                    Body(g.gradingText)
                    Caption(stringResource(R.string.hadith_grading_by, g.scholarName))
                    Caption(stringResource(R.string.hadith_grading_ref, g.gradingReference))
                    g.dateOrEdition?.let { Caption(it) }
                }
            }
            OutlinedButton(onClick = { onOpenRecord(m.hadith.key) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_${m.hadith.key}")) {
                Text(stringResource(R.string.verify_open_record))
            }
        }
    }
}

@Composable
private fun SubHeading(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun referenceLine(r: SourceReference): String = listOfNotNull(
    r.volume?.let { stringResource(R.string.hadith_ref_volume, it) },
    r.page?.let { stringResource(R.string.hadith_ref_page, it) },
    r.number?.let { stringResource(R.string.hadith_ref_number, it) },
    r.edition?.let { stringResource(R.string.hadith_ref_edition, it) },
    stringResource(R.string.hadith_ref_source, isolate(r.sourceIdentifier)),
).joinToString(" · ")

/** Keeps Latin identifiers in their own direction inside Arabic text (LRI … PDI when Latin). */
private fun isolate(s: String) = if (s.any { it in 'A'..'z' }) "\u2066$s\u2069" else s

/** The span from the first to the last matched word, with highlights moved into it. */
internal fun passage(text: String, highlights: List<Highlight>): Pair<String, List<Highlight>> {
    if (highlights.isEmpty()) return text to emptyList()
    val from = highlights.first().start
    val to = highlights.last().end
    return text.substring(from, to) to highlights.map { Highlight(it.start - from, it.end - from) }
}

@Composable
private fun TransparencyCard(r: VerificationResult) {
    SectionHeader(stringResource(R.string.verify_transparency_title))
    SanadCard(Modifier.fillMaxWidth().testTag("verify_transparency")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            Fact(stringResource(R.string.verify_t_collections), r.searchedCollections.joinToString("، "))
            Fact(stringResource(R.string.verify_t_match_type), "${r.category.number()}. ${categoryLabel(r.category)}")
            Fact(
                stringResource(R.string.verify_t_supporting),
                if (r.matches.isEmpty()) stringResource(R.string.verify_t_supporting_none)
                else r.matches.joinToString("؛ ") { it.hadith.collectionName + " · " + it.hadith.number },
            )
            if (r.matches.isNotEmpty()) {
                Fact(
                    stringResource(R.string.verify_t_grading),
                    stringResource(if (r.matches.any { it.gradings.isNotEmpty() }) R.string.verify_t_grading_yes else R.string.verify_t_grading_no),
                )
            }
            HorizontalDivider(Modifier.padding(vertical = SanadSpacing.xxs))
            SubHeading(stringResource(R.string.verify_t_limits))
            Bullet(stringResource(R.string.verify_limit_installed_only))
            if (r.inputTruncated) Bullet(stringResource(R.string.verify_limit_truncated, VerificationClassifier.MAX_INPUT_WORDS))
            if (r.inputTooShort && r.category == VerificationCategory.NO_RESULT) {
                Bullet(stringResource(R.string.verify_limit_short, VerificationClassifier.PARTIAL_MIN_RUN))
            }
            if (!r.semanticSearchAvailable) Bullet(stringResource(R.string.verify_limit_semantic_off))
            Bullet(stringResource(R.string.verify_limit_no_percent))
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column {
        Caption(label)
        Body(value)
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
        Body("•")
        Body(text)
    }
}

/** Categories are identified by number and text, never by colour alone. */
@Composable
private fun CategoryRow(category: VerificationCategory, selected: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm),
        modifier = Modifier.heightIn(min = 36.dp),
    ) {
        Text(
            text = category.number().toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            categoryLabel(category),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
