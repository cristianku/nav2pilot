package com.cristianku.nav2pilot

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import com.cristianku.nav2pilot.ui.MainViewModel
import com.cristianku.nav2pilot.ui.Nav2PilotRoot
import com.cristianku.nav2pilot.ui.theme.Nav2PilotTheme
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability

internal fun AppUpdateInfo.newerVersionCode(installedVersionCode: Int): Int? {
    if (updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return null
    return availableVersionCode().takeIf { it > installedVersionCode }
}

class MainActivity : ComponentActivity() {
    private val regularLaunch = mutableStateOf(false)
    private val availableUpdate = mutableStateOf<Int?>(null)
    private val playUpdates by lazy { AppUpdateManagerFactory.create(applicationContext) }

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as Nav2PilotApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 15+ always draws under the system bars; the same on older versions, the Compose insets do the rest
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        regularLaunch.value = intent?.action == Intent.ACTION_MAIN || intent?.action == null
        // A recreated activity (rotation) already handled its intent; the ViewModel kept the result.
        if (savedInstanceState == null) {
            handleIntent(intent)
        }
        setContent {
            Nav2PilotTheme {
                Nav2PilotRoot(viewModel, regularLaunch.value, availableUpdate.value, ::openPlayStore)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        playUpdates.appUpdateInfo
            .addOnSuccessListener(this) { availableUpdate.value = it.newerVersionCode(BuildConfig.VERSION_CODE) }
            .addOnFailureListener(this) { availableUpdate.value = null }
    }

    private fun openPlayStore() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
                .setPackage("com.android.vending"))
        } catch (_: ActivityNotFoundException) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.update_store_unavailable, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        regularLaunch.value = intent.action == Intent.ACTION_MAIN || intent.action == null
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) {
            return
        }
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: ""
            if (text.isNotBlank() || subject.isNotBlank()) {
                viewModel.handleShare(text, subject)
            }
            return
        }
        if (intent.action == Intent.ACTION_SEARCH) {
            viewModel.voiceSearch(intent.getStringExtra(android.app.SearchManager.QUERY).orEmpty())
            return
        }
        if (intent.action == Intent.ACTION_VIEW) {
            val link = intent.dataString
            if (link != null && link.isNotBlank()) {
                viewModel.handleLink(link)
            }
        }
    }
}
