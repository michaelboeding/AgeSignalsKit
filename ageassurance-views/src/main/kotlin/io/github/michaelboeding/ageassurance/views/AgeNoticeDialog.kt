package io.github.michaelboeding.ageassurance.views

import android.app.Activity
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.MainThread
import androidx.core.view.ViewCompat
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * Create, but do not show, an optional Material sheet. Use a Material theme and localized strings.
 * The Activity owns the dialog and its lifecycle. The action dismisses before invoking the callback.
 */
@MainThread
fun ageNoticeDialog(
    activity: Activity,
    title: CharSequence,
    message: CharSequence,
    dismissTitle: CharSequence,
    @DrawableRes icon: Int? = null,
    actionTitle: CharSequence? = null,
    onAction: (() -> Unit)? = null
): BottomSheetDialog {
    val dialog = BottomSheetDialog(activity)
    val root = android.widget.FrameLayout(dialog.context)
    val content = dialog.layoutInflater.inflate(R.layout.aak_notice, root, false)
    dialog.setContentView(content)
    content.findViewById<TextView>(R.id.aak_title).apply {
        text = title
        ViewCompat.setAccessibilityHeading(this, true)
    }
    content.findViewById<TextView>(R.id.aak_message).text = message
    content.findViewById<TextView>(R.id.aak_dismiss).apply {
        text = dismissTitle
        setOnClickListener { dialog.dismiss() }
    }
    if (icon != null) {
        content.findViewById<ImageView>(R.id.aak_icon).apply {
            setImageResource(icon)
            visibility = View.VISIBLE
        }
    }
    if (actionTitle != null && onAction != null) {
        content.findViewById<TextView>(R.id.aak_action).apply {
            text = actionTitle
            visibility = View.VISIBLE
            setOnClickListener {
                dialog.dismiss()
                onAction()
            }
        }
    }
    return dialog
}
