package com.sanad.hadith.feature.datasets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetReport
import com.sanad.hadith.domain.dataset.InstalledDatasetInfo
import com.sanad.hadith.domain.dataset.PackageInfo
import com.sanad.hadith.ui.BackButton
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.TestDataBadge
import com.sanad.hadith.ui.appContainer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * The installed dataset, its import report, the kept previous version (rollback), and installing
 * a signed package from a file chosen by the user. Everything here works offline.
 */
@Composable
fun DatasetsScreen(onBack: () -> Unit) {
    val container = appContainer()
    val vm = viewModel { DatasetsViewModel(container.datasetManagementRepository) }
    val overview by vm.overview.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.check(context.contentResolver, it) }
    }

    ScreenFrame(title = { ScreenTitle(stringResource(R.string.datasets_title)) }, navigationIcon = { BackButton(onBack) }) {
        val o = overview ?: return@ScreenFrame

        SectionHeader(stringResource(R.string.datasets_active))
        val active = o.active
        if (active == null) {
            InfoNotice(DsR.drawable.ic_info, stringResource(R.string.dataset_none_title), stringResource(R.string.datasets_none), Modifier.testTag("datasets_none"))
        } else {
            InstalledCard(active, "datasets_active_card")
            Text(stringResource(R.string.datasets_authenticity_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SectionHeader(stringResource(R.string.report_title))
            val report = o.report
            if (report == null) Text(stringResource(R.string.report_missing), style = MaterialTheme.typography.bodyMedium)
            else ReportCard(report)
        }

        o.previous?.let { prev ->
            SectionHeader(stringResource(R.string.datasets_previous))
            InstalledCard(prev, "datasets_previous_card", showChecks = false)
            OutlinedButton(
                onClick = { vm.confirmRollback = true },
                enabled = !vm.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("datasets_rollback"),
            ) {
                Icon(painterResource(DsR.drawable.ic_restore), contentDescription = null)
                Text(stringResource(R.string.datasets_rollback), modifier = Modifier.padding(start = SanadSpacing.xs))
            }
        }

        SectionHeader(stringResource(R.string.datasets_install))
        SanadCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
                Text(stringResource(R.string.datasets_install_body), style = MaterialTheme.typography.bodyMedium)
                StepList(DatasetCheckStep.entries, failed = null)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(stringResource(R.string.datasets_keys), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                if (o.trustedKeyIds.isEmpty()) {
                    Text(stringResource(R.string.datasets_no_keys), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("datasets_no_keys"))
                } else {
                    o.trustedKeyIds.forEach { Latin(it) }
                }
                Button(
                    onClick = { pick.launch(arrayOf("*/*")) },
                    enabled = !vm.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("datasets_choose"),
                ) {
                    Icon(painterResource(DsR.drawable.ic_folder), contentDescription = null)
                    Text(stringResource(R.string.datasets_choose), modifier = Modifier.padding(start = SanadSpacing.xs))
                }
            }
        }
        ActionResult(vm)
    }

    if (vm.confirmRollback) {
        AlertDialog(
            onDismissRequest = { vm.confirmRollback = false },
            title = { Text(stringResource(R.string.datasets_rollback_confirm_title)) },
            text = { Text(stringResource(R.string.datasets_rollback_confirm_body)) },
            confirmButton = { TextButton(onClick = vm::rollback, modifier = Modifier.testTag("datasets_rollback_confirm")) { Text(stringResource(R.string.datasets_rollback)) } },
            dismissButton = { TextButton(onClick = { vm.confirmRollback = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun ActionResult(vm: DatasetsViewModel) {
    when (val a = vm.action) {
        DatasetAction.Idle -> Unit
        DatasetAction.Checking -> Progress(stringResource(R.string.datasets_checking))
        DatasetAction.Switching -> Progress(stringResource(R.string.datasets_switching))
        is DatasetAction.Rejected -> SanadCard(Modifier.fillMaxWidth().testTag("datasets_rejected_${a.step.name.lowercase()}")) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                Text(stringResource(R.string.datasets_rejected_title, stepTitle(a.step)), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                Text(stepBody(a.step), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.datasets_nothing_changed), style = MaterialTheme.typography.bodyMedium)
                StepList(DatasetCheckStep.entries, failed = a.step)
                Detail(a.detail)
            }
        }
        is DatasetAction.Staged -> SanadCard(Modifier.fillMaxWidth().testTag("datasets_staged")) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                Text(stringResource(R.string.datasets_staged_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                TestDataBadge(a.staged.pkg.datasetId)
                PackageFacts(a.staged.pkg)
                StepList(a.staged.checksPassed, failed = null)
                Text(stringResource(R.string.datasets_staged_body), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                    Button(onClick = vm::activate, modifier = Modifier.heightIn(min = 48.dp).testTag("datasets_activate")) { Text(stringResource(R.string.datasets_activate)) }
                    OutlinedButton(onClick = vm::cancelStaged, modifier = Modifier.heightIn(min = 48.dp).testTag("datasets_cancel")) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        }
        is DatasetAction.Activated -> Message(stringResource(R.string.datasets_activated, a.info.pkg.sourceName, a.info.pkg.datasetVersion))
        is DatasetAction.RolledBack -> Message(stringResource(R.string.datasets_rolled_back, a.info.pkg.sourceName, a.info.pkg.datasetVersion))
        is DatasetAction.RollbackRefused -> SanadCard(Modifier.fillMaxWidth().testTag("datasets_rollback_refused")) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                Text(stringResource(R.string.datasets_rollback_refused, stepTitle(a.step)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Detail(a.detail)
            }
        }
        is DatasetAction.Failed -> Message(stringResource(R.string.datasets_failed, a.detail))
    }
}

@Composable
private fun InstalledCard(info: InstalledDatasetInfo, tag: String, showChecks: Boolean = true) {
    SanadCard(Modifier.fillMaxWidth().testTag(tag)) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            Text(info.pkg.sourceName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            TestDataBadge(info.pkg.datasetId)
            PackageFacts(info.pkg)
            Fact(stringResource(R.string.datasets_installed_at), date(info.installedAt))
            if (showChecks) Text(stringResource(R.string.datasets_checked_at_install), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PackageFacts(p: PackageInfo) {
    Fact(stringResource(R.string.datasets_id_version), "${p.datasetId} · ${p.datasetVersion}", latin = true)
    Fact(stringResource(R.string.datasets_license), p.license)
    Fact(stringResource(R.string.datasets_records), p.recordCount.toString())
    Fact(stringResource(R.string.datasets_signed_by), p.keyId, latin = true)
    Fact(stringResource(R.string.datasets_package_created), p.packageCreatedAt, latin = true)
    Fact(stringResource(R.string.datasets_content_sha), p.contentSha256, latin = true)
}

@Composable
private fun ReportCard(r: DatasetReport) {
    // A count missing from the report is shown as unknown, never as zero.
    val unknown = stringResource(R.string.report_expected_unknown)
    SanadCard(Modifier.fillMaxWidth().testTag("report_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            Text(stringResource(R.string.report_intro), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Fact(stringResource(R.string.report_source), r.sourceName)
            Fact(stringResource(R.string.report_source_reference), r.sourceReference, latin = true)
            r.sourceVersion?.let { Fact(stringResource(R.string.report_source_version), it, latin = true) }
            Fact(stringResource(R.string.report_retrieved_at), date(r.retrievedAt))
            Fact(stringResource(R.string.datasets_license), r.license)
            Fact(stringResource(R.string.report_license_evidence), r.licenseEvidence)
            Fact(stringResource(R.string.report_validation), r.validationStatus, latin = true)
            Fact(stringResource(R.string.report_builder_version), r.builderVersion, latin = true)
            Text(
                stringResource(R.string.report_imported, (r.imported ?: r.recordCount).toString(), r.expectedRecordCount?.toString() ?: unknown),
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("report_imported"),
            )
            Text(stringResource(R.string.report_problems, r.rejected?.toString() ?: unknown, r.duplicates?.toString() ?: unknown, r.missingReferences?.toString() ?: unknown), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.report_warnings), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
            if (r.warnings.isEmpty()) Text(stringResource(R.string.report_no_warnings), style = MaterialTheme.typography.bodyMedium)
            else r.warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Fact(stringResource(R.string.report_source_sha), r.sourcePackageSha256, latin = true)
            r.reportSha256?.let { Fact(stringResource(R.string.report_sha), it, latin = true) }
        }
    }
}

@Composable
private fun StepList(steps: List<DatasetCheckStep>, failed: DatasetCheckStep?) {
    Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
        steps.forEachIndexed { i, step ->
            val isFailed = step == failed
            val notRun = failed != null && step.ordinal > failed.ordinal
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs), modifier = Modifier.testTag("step_${step.name.lowercase()}")) {
                Text(
                    "${i + 1}.",
                    style = MaterialTheme.typography.labelLarge,
                    color = when { isFailed -> MaterialTheme.colorScheme.error; notRun -> MaterialTheme.colorScheme.outline; else -> MaterialTheme.colorScheme.primary },
                )
                Column {
                    Text(
                        stepTitle(step),
                        style = MaterialTheme.typography.labelLarge,
                        color = when { isFailed -> MaterialTheme.colorScheme.error; notRun -> MaterialTheme.colorScheme.outline; else -> MaterialTheme.colorScheme.onSurface },
                    )
                    Text(stepBody(step), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun stepTitle(s: DatasetCheckStep) = stringResource(
    when (s) {
        DatasetCheckStep.FILE -> R.string.check_file
        DatasetCheckStep.SIGNATURE -> R.string.check_signature
        DatasetCheckStep.MANIFEST -> R.string.check_manifest
        DatasetCheckStep.CHECKSUM -> R.string.check_checksum
        DatasetCheckStep.METADATA -> R.string.check_metadata
        DatasetCheckStep.SCHEMA -> R.string.check_schema
        DatasetCheckStep.INTEGRITY -> R.string.check_integrity
    },
)

@Composable
private fun stepBody(s: DatasetCheckStep) = stringResource(
    when (s) {
        DatasetCheckStep.FILE -> R.string.check_file_body
        DatasetCheckStep.SIGNATURE -> R.string.check_signature_body
        DatasetCheckStep.MANIFEST -> R.string.check_manifest_body
        DatasetCheckStep.CHECKSUM -> R.string.check_checksum_body
        DatasetCheckStep.METADATA -> R.string.check_metadata_body
        DatasetCheckStep.SCHEMA -> R.string.check_schema_body
        DatasetCheckStep.INTEGRITY -> R.string.check_integrity_body
    },
)

@Composable
private fun Fact(label: String, value: String, latin: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
        if (latin) Latin(value) else SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
    }
}

/** Latin identifiers and hashes are isolated as left-to-right runs (LRI … PDI) inside the Arabic layout. */
@Composable
private fun Latin(value: String) {
    SelectionContainer {
        Text("\u2066$value\u2069", style = LocalSanadTypography.current.latinLabel, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Detail(detail: String) {
    Text(stringResource(R.string.datasets_detail, "\u2066$detail\u2069"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Progress(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm), modifier = Modifier.testTag("datasets_progress")) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Message(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("datasets_message"))
}

private val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private fun date(millis: Long): String = dateFormat.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
