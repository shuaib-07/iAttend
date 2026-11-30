package com.iattend.app.feature.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iattend.app.R
import com.iattend.app.core.AppLinks
import com.iattend.app.core.tutorial.LocalTutorialController
import com.iattend.app.core.ui.ListItem
import com.iattend.app.core.ui.ListItemPosition
import com.iattend.app.core.ui.SquircleIconButton
import com.iattend.app.core.ui.hapticClick
import com.iattend.app.core.ui.toShape
import com.iattend.app.core.updates.UpdateAvailableModal
import com.iattend.app.core.updates.WhatsNewModal
import kotlinx.coroutines.flow.collectLatest

private const val ORION_STORE_URL = "https://rookieenough.github.io/Orion-Data/app/?id=iattend"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onLicenses: () -> Unit,
    onMoreApps: () -> Unit,
    viewModel: AboutViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isChecking by viewModel.isCheckingForUpdates.collectAsState()
    val showWhatsNew by viewModel.showWhatsNew.collectAsState()
    val updateAvailableInfo by viewModel.updateAvailableInfo.collectAsState()
    val autoCheckUpdates by viewModel.autoCheckUpdates.collectAsState()
    var showRatingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { event ->
            when (event) {
                is AboutUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun shareApp() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Track your attendance, manage schedules, and stay ahead with iAttend! 🎓\n\nGitHub: ${AppLinks.GITHUB_REPO_URL}\nOrion Store: $ORION_STORE_URL"
            )
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share iAttend"))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = {
                    SquircleIconButton(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // App Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_logo_icon),
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Text(
                    "iAttend",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                if (viewModel.currentVersionName.isNotBlank()) {
                    Text(
                        "Version ${viewModel.currentVersionName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Releases & Updates Section
            Column {
                ListItem(
                    headline = { Text("What's New") },
                    supporting = { Text("See latest features and changes in v${viewModel.currentVersionName}") },
                    leading = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Top.toShape(),
                    onClick = hapticClick { viewModel.showWhatsNew() }
                )
                ListItem(
                    headline = { Text("Check for updates") },
                    supporting = {
                        Text(if (isChecking) "Checking GitHub Releases..." else "Search for the latest iAttend release")
                    },
                    leading = {
                        if (isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        } else {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        }
                    },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Middle.toShape(),
                    onClick = hapticClick {
                        if (!isChecking) {
                            viewModel.checkForUpdates()
                        }
                    }
                )
                ListItem(
                    headline = { Text("Automatic update checks") },
                    supporting = { Text("Check on app launch and daily in background") },
                    leading = { Icon(Icons.Filled.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                    trailing = {
                        Switch(
                            checked = autoCheckUpdates,
                            onCheckedChange = { viewModel.setAutoCheckUpdates(it) },
                            thumbContent = {
                                Icon(
                                    imageVector = if (autoCheckUpdates) Icons.Default.Sync else Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    shape = ListItemPosition.Bottom.toShape(),
                    onClick = hapticClick { viewModel.setAutoCheckUpdates(!autoCheckUpdates) }
                )
            }

            // Replay tutorial
            LocalTutorialController.current?.let { tutorialController ->
                ListItem(
                    headline = { Text("Replay tutorial") },
                    supporting = { Text("Walk through the guided tour again") },
                    leading = { Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Single.toShape(),
                    onClick = hapticClick { tutorialController.restart(); onBack() }
                )
            }

            // Community & Support Section
            Column {
                ListItem(
                    headline = { Text("Developed by") },
                    supporting = { Text("shuaib-07") },
                    leading = { Icon(Icons.Filled.Person, contentDescription = null) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Top.toShape(),
                    onClick = hapticClick { openUrl(AppLinks.GITHUB_PROFILE_URL) }
                )
                ListItem(
                    headline = { Text("More from us") },
                    supporting = { Text("Explore other projects by the developer") },
                    leading = { Icon(Icons.Filled.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Middle.toShape(),
                    onClick = hapticClick(onMoreApps)
                )
                ListItem(
                    headline = { Text("Rate this app") },
                    supporting = { Text("Star on GitHub or review on Orion Store") },
                    leading = { Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFFB800)) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Middle.toShape(),
                    onClick = hapticClick { showRatingDialog = true }
                )
                ListItem(
                    headline = { Text("Share with friends") },
                    supporting = { Text("Recommend iAttend to classmates") },
                    leading = { Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Middle.toShape(),
                    onClick = hapticClick { shareApp() }
                )
                ListItem(
                    headline = { Text("Source code") },
                    supporting = { Text(AppLinks.GITHUB_REPO_URL.removePrefix("https://")) },
                    leading = { Icon(Icons.Filled.Code, contentDescription = null) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Middle.toShape(),
                    onClick = hapticClick { openUrl(AppLinks.GITHUB_REPO_URL) }
                )
                ListItem(
                    headline = { Text("Report a bug") },
                    supporting = { Text("Open an issue on GitHub") },
                    leading = { Icon(Icons.Filled.BugReport, contentDescription = null) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Middle.toShape(),
                    onClick = hapticClick { openUrl(AppLinks.REPORT_BUG_URL) }
                )
                ListItem(
                    headline = { Text("Licenses") },
                    supporting = { Text("Open-source software used in this app") },
                    leading = { Icon(Icons.Filled.Description, contentDescription = null) },
                    trailing = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = ListItemPosition.Bottom.toShape(),
                    onClick = hapticClick(onLicenses)
                )
            }
        }
    }

    if (showRatingDialog) {
        RatingModalDialog(
            onDismiss = { showRatingDialog = false },
            onStarGitHub = {
                openUrl(AppLinks.GITHUB_REPO_URL)
                showRatingDialog = false
            },
            onReviewOrion = {
                openUrl(ORION_STORE_URL)
                showRatingDialog = false
            },
            onFeedback = {
                openUrl(AppLinks.REPORT_BUG_URL)
                showRatingDialog = false
            }
        )
    }

    if (showWhatsNew) {
        WhatsNewModal(
            versionName = viewModel.currentVersionName,
            highlights = viewModel.builtInHighlights,
            onDismiss = { viewModel.dismissWhatsNew() }
        )
    }

    updateAvailableInfo?.let { releaseInfo ->
        UpdateAvailableModal(
            releaseInfo = releaseInfo,
            onDismiss = { viewModel.dismissUpdateAvailable() }
        )
    }
}

@Composable
private fun RatingModalDialog(
    onDismiss: () -> Unit,
    onStarGitHub: () -> Unit,
    onReviewOrion: () -> Unit,
    onFeedback: () -> Unit
) {
    var selectedRating by remember { mutableIntStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Enjoying iAttend?", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Tap a star to rate your experience:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        val isFilled = star <= selectedRating
                        Icon(
                            imageVector = if (isFilled) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Rate $star star",
                            tint = if (isFilled) Color(0xFFFFB800) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { selectedRating = star }
                                .padding(2.dp)
                        )
                    }
                }

                if (selectedRating >= 4) {
                    Text(
                        "Thank you! Since iAttend is free and open-source, your star on GitHub or rating on Orion Store helps more students discover it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                } else {
                    Text(
                        "We're always looking to improve. Let us know what we can do better by opening an issue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            if (selectedRating >= 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onReviewOrion) {
                        Text("Orion Store")
                    }
                    Button(onClick = onStarGitHub) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Star on GitHub")
                    }
                }
            } else {
                Button(onClick = onFeedback) {
                    Text("Send Feedback")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
