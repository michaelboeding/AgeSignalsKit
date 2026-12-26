package io.github.michaelboeding.ageassurance.compose

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp


/** Unspecified colors use the current Material theme. */
@Immutable
data class AgeNoticeSheetStyle(
    val tint: Color = Color.Unspecified,
    val background: Color = Color.Unspecified,
    val titleColor: Color = Color.Unspecified,
    val messageColor: Color = Color.Unspecified,
    val actionTextColor: Color = Color.Unspecified,
    val centered: Boolean = false,
    val showsGrabber: Boolean = true
)

/** Remove the sheet from composition in both onDismiss and onAction. */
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
) = AgeNoticeSheet(
    AgeNoticeSheetStyle(), title, message, dismissTitle, onDismiss, modifier, actionTitle, onAction, icon
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgeNoticeSheet(
    style: AgeNoticeSheetStyle,
    title: String,
    message: String,
    dismissTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val alignment = if (style.centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (style.centered) TextAlign.Center else TextAlign.Start
    val buttonsAlignment = if (style.centered) Alignment.CenterHorizontally else Alignment.End
    val handle: @Composable () -> Unit = {
        if (style.titleColor == Color.Unspecified) {
            BottomSheetDefaults.DragHandle()
        } else {
            BottomSheetDefaults.DragHandle(color = style.titleColor.copy(alpha = 0.4f))
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = style.background.takeOrElse { BottomSheetDefaults.ContainerColor },
        dragHandle = if (style.showsGrabber) handle else null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, top = if (style.showsGrabber) 0.dp else 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = alignment
        ) {
            if (icon != null) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = style.tint.takeOrElse { colors.secondaryContainer },
                    contentColor = if (style.tint == Color.Unspecified) {
                        colors.onSecondaryContainer
                    } else {
                        style.actionTextColor.takeOrElse { colors.onPrimary }
                    }
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { icon() }
                }
            }
            Text(
                title, Modifier.semantics { heading() },
                color = style.titleColor.takeOrElse { LocalContentColor.current },
                textAlign = textAlign, style = MaterialTheme.typography.headlineSmall
            )
            Text(
                message, color = style.messageColor.takeOrElse { colors.onSurfaceVariant },
                textAlign = textAlign, style = MaterialTheme.typography.bodyLarge
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, buttonsAlignment)
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = style.tint)
                ) { Text(dismissTitle) }
                if (actionTitle != null && onAction != null) {
                    Button(
                        onClick = onAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.tint, contentColor = style.actionTextColor
                        )
                    ) { Text(actionTitle) }
                }
            }
        }
    }
}
