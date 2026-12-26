package io.github.michaelboeding.ageassurance.views

import android.app.Activity
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.MainThread
import androidx.annotation.StyleRes
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.bottomsheet.BottomSheetDialog


/** Pass resolved colors. Set theme to a Material bottom sheet theme resource for typography and shape. */
data class AgeNoticeDialogStyle(
    @param:ColorInt @get:ColorInt val tint: Int? = null,
    @param:ColorInt @get:ColorInt val background: Int? = null,
    @param:ColorInt @get:ColorInt val titleColor: Int? = null,
    @param:ColorInt @get:ColorInt val messageColor: Int? = null,
    @param:ColorInt @get:ColorInt val actionTextColor: Int? = null,
    val centered: Boolean = false,
    val tintIcon: Boolean = true,
    @param:StyleRes @get:StyleRes val theme: Int = 0
)

/** Call show() on the returned dialog. The action runs after dismissal. */
@MainThread
fun ageNoticeDialog(
    activity: Activity,
    title: CharSequence,
    message: CharSequence,
    dismissTitle: CharSequence,
    @DrawableRes icon: Int? = null,
    actionTitle: CharSequence? = null,
    onAction: (() -> Unit)? = null
): BottomSheetDialog = ageNoticeDialog(
    activity, AgeNoticeDialogStyle(), title, message, dismissTitle, icon, actionTitle, onAction
)

@MainThread
fun ageNoticeDialog(
    activity: Activity,
    style: AgeNoticeDialogStyle,
    title: CharSequence,
    message: CharSequence,
    dismissTitle: CharSequence,
    @DrawableRes icon: Int? = null,
    actionTitle: CharSequence? = null,
    onAction: (() -> Unit)? = null
): BottomSheetDialog {
    val dialog = BottomSheetDialog(activity, style.theme)
    val content = dialog.layoutInflater.inflate(R.layout.aak_notice, FrameLayout(dialog.context), false)
    dialog.setContentView(content)
    style.background?.let { background ->
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        sheet?.backgroundTintList = ColorStateList.valueOf(background)
    }
    content.findViewById<TextView>(R.id.aak_title).apply {
        text = title
        style.titleColor?.let(::setTextColor)
        if (style.centered) gravity = Gravity.CENTER_HORIZONTAL
        ViewCompat.setAccessibilityHeading(this, true)
    }
    content.findViewById<TextView>(R.id.aak_message).apply {
        text = message
        style.messageColor?.let(::setTextColor)
        if (style.centered) gravity = Gravity.CENTER_HORIZONTAL
    }
    content.findViewById<MaterialButton>(R.id.aak_dismiss).apply {
        text = dismissTitle
        style.tint?.let(::setTextColor)
        setOnClickListener { dialog.dismiss() }
    }
    if (icon != null) {
        content.findViewById<ImageView>(R.id.aak_icon).apply {
            setImageResource(icon)
            if (!style.tintIcon) {
                ImageViewCompat.setImageTintList(this, null)
            } else if (style.tint != null) {
                ImageViewCompat.setImageTintList(this, ColorStateList.valueOf(style.tint))
            }
            if (style.centered) (layoutParams as LinearLayout.LayoutParams).gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.VISIBLE
        }
    }
    if (actionTitle != null && onAction != null) {
        content.findViewById<MaterialButton>(R.id.aak_action).apply {
            text = actionTitle
            style.tint?.let { backgroundTintList = ColorStateList.valueOf(it) }
            style.actionTextColor?.let(::setTextColor)
            visibility = View.VISIBLE
            setOnClickListener {
                dialog.dismiss()
                onAction()
            }
        }
    }
    return dialog
}
