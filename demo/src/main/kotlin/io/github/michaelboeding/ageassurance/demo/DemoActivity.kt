package io.github.michaelboeding.ageassurance.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.android.material.bottomsheet.BottomSheetDialog
import io.github.michaelboeding.ageassurance.*
import io.github.michaelboeding.ageassurance.compose.AgeNoticeSheet
import io.github.michaelboeding.ageassurance.compose.AgeNoticeSheetStyle
import io.github.michaelboeding.ageassurance.views.AgeNoticeDialogStyle
import io.github.michaelboeding.ageassurance.views.ageNoticeDialog
import kotlinx.coroutines.Job

private val ocean = AgeNoticeSheetStyle(
    tint = Color(0xFF72E6D4), background = Color(0xFF102D3B),
    titleColor = Color.White, messageColor = Color(0xFFD2E0E5),
    actionTextColor = Color.Black, centered = true
)

private val oceanDialog = AgeNoticeDialogStyle(
    tint = ocean.tint.toArgb(), background = ocean.background.toArgb(),
    titleColor = ocean.titleColor.toArgb(), messageColor = ocean.messageColor.toArgb(),
    actionTextColor = ocean.actionTextColor.toArgb(), centered = ocean.centered
)

class DemoActivity : ComponentActivity(), AgeAssuranceDelegate {
    private var custom by mutableStateOf(false)
    private var viewSheet: BottomSheetDialog? = null
    private var check: Job? = null
    private var status by mutableStateOf("Checks off")

    private fun runCheck() {
        if (check?.isActive == true) return
        check = AgeAssuranceKit.checkAge(this, AgeCheckPolicy.DISABLED, delegate = this)
    }

    override fun onAgeCheckResult(result: AgeCheckResult) {
        status = when (result) {
            AgeCheckResult.Disabled -> "Checks off"
            AgeCheckResult.NotApplicable -> "Outside scope"
            AgeCheckResult.NotShared -> "No range shared"
            AgeCheckResult.VerificationRequired -> "Finish the check in Google Play"
            is AgeCheckResult.Shared -> "Range received"
            is AgeCheckResult.Unavailable -> "Check unavailable"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        custom = intent.getBooleanExtra("customStyle", false)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Playground()
            }
        }
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                runCheck()
                if (intent.getBooleanExtra("previewViews", false)) showViewNotice()
            }
        }
    }

    @Composable private fun Playground() {
        var showing by remember { mutableStateOf(intent.getBooleanExtra("previewNotice", false)) }
        var declined by remember { mutableStateOf(false) }
        Scaffold { insets ->
            Column(
                Modifier.padding(insets).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("AgeSignalsKit", style = MaterialTheme.typography.headlineLarge)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().toggleable(custom, role = Role.Switch) { custom = it },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Custom style", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Switch(checked = custom, onCheckedChange = null)
                        }
                        Text(status, style = MaterialTheme.typography.titleLarge)
                        Text("This demo uses sample data. It never requests your age range.")
                    }
                }
                Text("Compose", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { declined = false; showing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Temporary error")
                }
                OutlinedButton(onClick = { declined = true; showing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sharing declined")
                }
                Text("Views", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = ::showViewNotice, modifier = Modifier.fillMaxWidth()) {
                    Text("Temporary error")
                }
            }
        }
        if (showing) {
            AgeNoticeSheet(
                style = if (custom) ocean else AgeNoticeSheetStyle(),
                title = if (declined) "No range shared" else "Check unavailable",
                message = if (declined) "You can keep using the rest of the app." else message,
                dismissTitle = if (declined) "Done" else "Not now",
                onDismiss = { showing = false },
                actionTitle = if (declined) null else "Try again",
                onAction = { showing = false; runCheck() },
                icon = { Icon(painterResource(R.drawable.shield), contentDescription = null) }
            )
        }
    }

    private val message = "We couldn’t get your age range. Try again later."

    private fun showViewNotice() {
        viewSheet?.dismiss()
        viewSheet = ageNoticeDialog(
            activity = this, style = if (custom) oceanDialog else AgeNoticeDialogStyle(),
            title = "Check unavailable", message = message,
            dismissTitle = "Not now", icon = R.drawable.shield, actionTitle = "Try again", onAction = ::runCheck
        ).also { it.show() }
    }

    override fun onDestroy() {
        viewSheet?.dismiss()
        viewSheet = null
        super.onDestroy()
    }
}
