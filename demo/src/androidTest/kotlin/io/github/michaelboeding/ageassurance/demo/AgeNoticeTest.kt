package io.github.michaelboeding.ageassurance.demo

import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import io.github.michaelboeding.ageassurance.views.AgeNoticeDialogStyle
import io.github.michaelboeding.ageassurance.views.R as NoticeR
import io.github.michaelboeding.ageassurance.views.ageNoticeDialog
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgeNoticeTest {
    @Test fun customDialogAppliesColorsAndRunsTheActionOnce() {
        ActivityScenario.launch(DemoActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val style = AgeNoticeDialogStyle(
                    tint = Color.CYAN, background = Color.BLACK,
                    titleColor = Color.WHITE, messageColor = Color.LTGRAY,
                    actionTextColor = Color.BLACK, centered = true
                )
                var calls = 0
                val dialog = ageNoticeDialog(
                    activity, style, "Check", "Try later", "Close", R.drawable.shield, "Retry"
                ) { calls++ }
                dialog.show()
                val title = requireNotNull(dialog.findViewById<TextView>(NoticeR.id.aak_title))
                assertEquals(Color.WHITE, title.currentTextColor)
                assertEquals(Gravity.CENTER_HORIZONTAL, title.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
                val dismiss = requireNotNull(dialog.findViewById<TextView>(NoticeR.id.aak_dismiss))
                assertEquals(Color.CYAN, dismiss.currentTextColor)
                val action = requireNotNull(dialog.findViewById<TextView>(NoticeR.id.aak_action))
                assertEquals(Color.BLACK, action.currentTextColor)
                assertEquals(Color.CYAN, action.backgroundTintList?.defaultColor)
                assertEquals(0, calls)
                action.performClick()
                assertFalse(dialog.isShowing)
                assertEquals(1, calls)
            }
        }
    }

    @Test fun defaultDialogHidesMissingIconAndAction() {
        ActivityScenario.launch(DemoActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val dialog = ageNoticeDialog(activity, "Check", "Try later", "Close")
                dialog.show()
                assertEquals(View.GONE, dialog.findViewById<View>(NoticeR.id.aak_icon)?.visibility)
                assertEquals(View.GONE, dialog.findViewById<View>(NoticeR.id.aak_action)?.visibility)
                requireNotNull(dialog.findViewById<View>(NoticeR.id.aak_dismiss)).performClick()
                assertFalse(dialog.isShowing)
            }
        }
    }

    @Test fun styledComposeSheetShowsBothChoicesAndClosesOnDismiss() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val intent = Intent(instrumentation.targetContext, DemoActivity::class.java)
            .putExtra("customStyle", true).putExtra("previewNotice", true)
        ActivityScenario.launch<DemoActivity>(intent).use {
            val device = UiDevice.getInstance(instrumentation)
            assertTrue(device.wait(Until.hasObject(By.text("Try again")), 15000))
            val close = requireNotNull(device.wait(Until.findObject(By.text("Not now")), 5000))
            close.click()
            assertTrue(device.wait(Until.gone(By.text("Try again")), 5000))
        }
    }
}
