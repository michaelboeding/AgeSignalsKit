package io.github.michaelboeding.ageassurance.compose

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * An optional app message, independent of Play. Supply localized strings and a decorative icon.
 * The calling composable owns state and should remove the sheet on either callback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgeNoticeSheet(
    title: String,
    message: String,
    dismissTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null
) {
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (icon != null) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { icon() }
                }
            }
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = onDismiss) { Text(dismissTitle) }
                if (actionTitle != null && onAction != null) {
                    Button(onClick = onAction) { Text(actionTitle) }
                }
            }
        }
    }
}
