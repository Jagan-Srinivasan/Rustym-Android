package com.rustym.mobile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.viewModels
import com.rustym.mobile.data.LocalMusic
import androidx.compose.material.icons.filled.PhoneAndroid
import com.rustym.mobile.ui.LocalScreen
import com.rustym.mobile.ui.LoginScreen
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rustym.mobile.ui.Accent
import com.rustym.mobile.ui.Bg
import com.rustym.mobile.ui.HomeScreen
import com.rustym.mobile.ui.LibraryScreen
import com.rustym.mobile.ui.MiniPlayer
import com.rustym.mobile.ui.NowPlayingScreen
import com.rustym.mobile.ui.PlayerVM
import com.rustym.mobile.ui.RustymTheme
import com.rustym.mobile.ui.SearchScreen
import com.rustym.mobile.ui.SignInNoticeDialog
import com.rustym.mobile.ui.SettingsScreen
import com.rustym.mobile.ui.Surface2
import com.rustym.mobile.ui.Dim
import com.rustym.mobile.ui.AutoUpdateProgressDialog
import com.rustym.mobile.ui.UpdateAvailableDialog
import com.rustym.mobile.ui.WhatsNewDialog
import com.rustym.mobile.AutoUpdater
import com.rustym.mobile.Updater

class MainActivity : ComponentActivity() {
    private val player: PlayerVM by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RustymTheme { RustymRoot() } }
        if (savedInstanceState == null) handleIntent(intent)
        handleUpdateIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
        handleUpdateIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        AutoUpdater.onAppForeground(applicationContext)
    }

    override fun onDestroy() {
        // "Stop the music and close the app on exit": leaving the app ends playback too.
        if (isFinishing) {
            val prefs = getSharedPreferences("rustym_settings", android.content.Context.MODE_PRIVATE)
            if (prefs.getBoolean("stop_on_exit", false)) {
                runCatching { stopService(Intent(this, com.rustym.mobile.playback.PlaybackService::class.java)) }
            }
        }
        super.onDestroy()
    }

    /** Opens the update progress box when the status-bar notification is tapped. */
    private fun handleUpdateIntent(i: Intent?) {
        if (i?.getBooleanExtra(AutoUpdater.EXTRA_SHOW_DIALOG, false) == true) {
            AutoUpdater.openDialog()
            i.removeExtra(AutoUpdater.EXTRA_SHOW_DIALOG)
        }
    }

    /** "Open with Rustym" on an audio file from a file manager, browser or chat app. */
    private fun handleIntent(i: Intent?) {
        val uri = i?.data ?: return
        if (i.action != Intent.ACTION_VIEW) return
        player.playOne(LocalMusic.fromUri(this, uri))
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Filled.Home),
    Search("Search", Icons.Filled.Search),
    Local("Device", Icons.Filled.PhoneAndroid),
    Library("Library", Icons.Filled.LibraryMusic),
    Settings("Settings", Icons.Filled.Settings),
}

@Composable
private fun RustymRoot(vm: PlayerVM = viewModel()) {
    // rememberSaveable keeps the open tab and dialogs across rotation / activity recreation.
    val tabs = Tab.entries
    var tabIndex by rememberSaveable { mutableIntStateOf(vm.startTab.coerceIn(0, tabs.lastIndex)) }
    val tab = tabs[tabIndex.coerceIn(0, tabs.lastIndex)]
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var showLogin by rememberSaveable { mutableStateOf(false) }
    var showSignInNotice by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    // ---- app update: auto-check at startup + "What's new" after an update ----
    var updateRelease by remember { mutableStateOf<Updater.Release?>(null) }
    var whatsNew by remember { mutableStateOf<Pair<String, Updater.Release?>?>(null) }
    var updateCheckTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull() ?: return@LaunchedEffect
        val verCode = info.longVersionCode.toInt()
        val verName = info.versionName.orEmpty()
        val prefs = context.getSharedPreferences("rustym_settings", android.content.Context.MODE_PRIVATE)
        val seen = prefs.getInt("whatsnew_seen_vc", -1)
        AutoUpdater.init(context)
        AutoUpdater.recordCheck(context)
        val releases = Updater.releases()
        if (seen < 0) {
            // First run of the update-check feature itself. Distinguish a genuine
            // update from a fresh install: an app that was installed before and
            // replaced shows firstInstallTime != lastUpdateTime.
            val wasUpdated = info.firstInstallTime != info.lastUpdateTime
            if (wasUpdated) whatsNew = verName to Updater.forVersion(releases, verName)
            prefs.edit().putInt("whatsnew_seen_vc", verCode).apply()
        } else if (verCode > seen) {
            // First launch after an update: show the release notes for this version once.
            whatsNew = verName to Updater.forVersion(releases, verName)
            prefs.edit().putInt("whatsnew_seen_vc", verCode).apply()
        }
        releases.firstOrNull()?.let { latest ->
            if (Updater.isNewer(latest.tag, verName)) {
                if (AutoUpdater.enabled) {
                    // Auto-update mode: show the progress message box, not the release prompt.
                    updateRelease = null
                    if (!AutoUpdater.busy) AutoUpdater.run(context)
                } else {
                    updateRelease = latest
                }
            }
        }
    }
    // If the app stays open for days, check again when it returns to the screen (once a day).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && AutoUpdater.claimDailyCheck(context)) {
                updateCheckTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(updateCheckTick) {
        if (updateCheckTick == 0) return@LaunchedEffect
        val verName = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }.getOrNull() ?: return@LaunchedEffect
        val latest = Updater.releases(1).firstOrNull() ?: return@LaunchedEffect
        if (!Updater.isNewer(latest.tag, verName)) return@LaunchedEffect
        if (AutoUpdater.enabled) {
            updateRelease = null
            if (!AutoUpdater.busy) AutoUpdater.run(context)
        } else if (updateRelease == null) {
            updateRelease = latest
        }
    }

    // Android 13+: notification permission is needed to show the playback controls.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // The whole app wears the colour of the last played song, from the very first frame.
    LaunchedEffect(Unit) {
        vm.applyLastPlayedArtworkColor(vm.recent.firstOrNull()?.thumb)
    }
    LaunchedEffect(vm.message) {
        vm.message?.let { snackbar.showSnackbar(it); vm.message = null }
    }

    BackHandler(enabled = showLogin) { showLogin = false }
    BackHandler(enabled = showPlayer && !showLogin) { showPlayer = false }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Bg,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                Column {
                    MiniPlayer(vm) { showPlayer = true }
                    RustymNavBar(tab) { tabIndex = it.ordinal }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad)) {
                when (tab) {
                    Tab.Home -> HomeScreen(
                        vm,
                        onLogin = { showSignInNotice = true },
                        onOpenSettings = { tabIndex = Tab.Settings.ordinal },
                    )
                    Tab.Search -> SearchScreen(vm)
                    Tab.Local -> LocalScreen(vm)
                    Tab.Library -> LibraryScreen(vm)
                    Tab.Settings -> SettingsScreen(vm) { showSignInNotice = true }
                }
            }
        }
        if (showPlayer) NowPlayingScreen(vm) { showPlayer = false }
        whatsNew?.let { (ver, release) ->
            WhatsNewDialog(release, ver) { whatsNew = null }
        }
        if (AutoUpdater.showDialog) {
            AutoUpdateProgressDialog { AutoUpdater.hideDialog() }
        }
        updateRelease?.let { release ->
            UpdateAvailableDialog(
                release = release,
                onOpen = {
                    updateRelease = null
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(release.url.ifBlank { "https://github.com/Jagan-Srinivasan/Rustym-Android/releases/latest" }))) }
                },
                onDismiss = { updateRelease = null },
            )
        }
        if (showSignInNotice) {
            SignInNoticeDialog(
                onProceed = { showSignInNotice = false; showLogin = true },
                onDismiss = { showSignInNotice = false },
            )
        }
        if (showLogin) LoginScreen(vm) { showLogin = false }
    }
}

/** Floating pill nav bar: each tab is an icon in a soft pill (accent when selected) + label. */
@Composable
private fun RustymNavBar(tab: Tab, onSelect: (Tab) -> Unit) {
    Surface(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(28.dp),
        color = Surface2,
        tonalElevation = 2.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Tab.entries.forEach { t ->
                val selected = tab == t
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(t) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Accent.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        Icon(t.icon, t.label, tint = if (selected) Accent else Dim, modifier = Modifier.size(24.dp))
                    }
                    Text(
                        t.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Accent else Dim,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }
    }
}
