package io.github.michaelboeding.ageassurance.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import io.github.michaelboeding.ageassurance.*
import io.github.michaelboeding.ageassurance.compose.AgeNoticeSheet
import io.github.michaelboeding.ageassurance.views.ageNoticeDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class DemoActivity : ComponentActivity() {
    // Confirm scope before opting in. This app never calls Play in its default configuration.
    private val policy = AgeCheckPolicy.DISABLED
    private var viewSheet: BottomSheetDialog? = null
    private var check: Job? = null
    private var status by mutableStateOf("Checks are off")

    private fun runCheck() {
        if (check?.isActive == true) return
        check = lifecycleScope.launch {
            status = when (AgeAssuranceKit.checkAge(this@DemoActivity, policy)) {
                AgeCheckResult.Disabled -> "Checks are off"
                AgeCheckResult.NotApplicable -> "Outside scope"
                AgeCheckResult.NotShared -> "Range not shared"
                AgeCheckResult.VerificationRequired -> "Finish the check in Google Play"
                is AgeCheckResult.Shared -> "Range received"
                is AgeCheckResult.Unavailable -> "Check unavailable"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Playground()
            }
        }
        // A store request needs a visible, attached Activity.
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
                Text("AgeAssuranceKit", style = MaterialTheme.typography.headlineLarge)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(status, style = MaterialTheme.typography.titleLarge)
                        Text("The demo starts with live requests disabled. Preview the app’s response with sample data.")
                    }
                }
                Text("Explore outcomes", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { declined = false; showing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Temporary error · Compose")
                }
                OutlinedButton(onClick = { declined = true; showing = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sharing declined · Compose")
                }
                OutlinedButton(onClick = ::showViewNotice, modifier = Modifier.fillMaxWidth()) {
                    Text("Temporary error · Views")
                }
                Text("A shared range can be handled silently. Your app decides when a notice is useful.")
            }
        }
        if (showing) {
            AgeNoticeSheet(
                title = if (declined) "Age range not shared" else "Check unavailable",
                message = if (declined) "You can continue using the rest of the app." else message,
                dismissTitle = if (declined) "Done" else "Not now",
                onDismiss = { showing = false },
                actionTitle = if (declined) null else "Try again",
                onAction = { showing = false; runCheck() },
                icon = { Icon(painterResource(R.drawable.shield), contentDescription = null) }
            )
        }
    }

    private val message = "We couldn’t get your age range. You can try again or continue with other features."

    private fun showViewNotice() {
        viewSheet?.dismiss()
        viewSheet = ageNoticeDialog(
            activity = this, title = "Check unavailable", message = message,
            dismissTitle = "Not now", icon = R.drawable.shield, actionTitle = "Try again", onAction = ::runCheck
        ).also { it.show() }
    }

    override fun onDestroy() {
        viewSheet?.dismiss()
        viewSheet = null
        super.onDestroy()
    }
}
