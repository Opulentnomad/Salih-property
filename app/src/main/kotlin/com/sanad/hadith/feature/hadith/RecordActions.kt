package com.sanad.hadith.feature.hadith

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sanad.hadith.R
import com.sanad.hadith.domain.model.BookmarkGroup
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.ui.EditorPanel
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * The text that is shared or copied: the record exactly as stored, then its location and canonical
 * reference, then the dataset's source and licence (attribution travels with the text), then "via SANAD".
 * Nothing is added to or removed from the record text.
 */
object ShareText {
    fun build(recordText: String, location: String, canonicalReference: String, via: String, attribution: String? = null): String =
        buildString {
            append(recordText.trim())
            append("\n\n— ").append(location)
            if (canonicalReference.isNotBlank()) append("\n").append(canonicalReference)
            if (!attribution.isNullOrBlank()) append("\n").append(attribution)
            append("\n").append(via)
        }
}

fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser_title)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun copyText(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("SANAD", text))
    // Android 13+ shows its own confirmation when something is copied.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
}

@Composable
fun NoteEditor(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    EditorPanel(
        title = stringResource(if (initial.isEmpty()) R.string.note_add else R.string.note_edit),
        onClose = onDismiss,
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { onSave(text) },
        confirmTag = "note_save",
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(UserDataRepository.MAX_NOTE_LENGTH) },
            label = { Text(stringResource(R.string.note_field_label)) },
            minLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("note_field"),
        )
        Text(stringResource(R.string.note_private_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (initial.isNotEmpty()) Text(stringResource(R.string.note_delete_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Choose the groups of one record; a new group can be created on the spot. */
@Composable
fun GroupsEditor(
    groups: List<BookmarkGroup>,
    initial: Set<Long>,
    onCreate: (String, (Long) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Set<Long>) -> Unit,
) {
    var selected by remember(initial) { mutableStateOf(initial) }
    var newName by rememberSaveable { mutableStateOf("") }
    EditorPanel(
        title = stringResource(R.string.groups_choose),
        onClose = onDismiss,
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { onSave(selected) },
        confirmTag = "groups_save",
    ) {
        if (groups.isEmpty()) Text(stringResource(R.string.groups_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column {
            groups.forEach { g ->
                val on = g.id in selected
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(on, role = Role.Checkbox) { selected = if (it) selected + g.id else selected - g.id }
                        .testTag("group_option_${g.id}"),
                ) {
                    Checkbox(checked = on, onCheckedChange = null)
                    Text(g.name, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it.take(UserDataRepository.MAX_GROUP_NAME_LENGTH) },
                label = { Text(stringResource(R.string.groups_new)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("group_new_field"),
            )
            IconButton(
                onClick = { onCreate(newName) { id -> selected = selected + id }; newName = "" },
                enabled = newName.isNotBlank(),
                modifier = Modifier.testTag("group_new_add"),
            ) { Icon(painterResource(DsR.drawable.ic_add), contentDescription = stringResource(R.string.groups_new)) }
        }
    }
}
