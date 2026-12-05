package app.mangafold.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.vector.ImageVector
import androidx.core.content.ContextCompat
import app.mangafold.R

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val fold by rememberFoldState(this)
            MangaFoldTheme {
                CompositionLocalProvider(LocalFold provides fold) {
                    NotificationPermissionRequest()
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        MangaFoldRoot(vm)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /** Share target: ACTION_SEND text/plain from the browser carries the manga URL. */
    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            vm.onSharedText(intent.getStringExtra(Intent.EXTRA_TEXT))
        }
    }
}

@Composable
private fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private data class TabSpec(val tab: Tab, val icon: ImageVector, val label: Int)

private val tabs = listOf(
    TabSpec(Tab.DOWNLOAD, Icons.Filled.Download, R.string.tab_download),
    TabSpec(Tab.LIBRARY, Icons.Filled.LibraryBooks, R.string.tab_library),
    TabSpec(Tab.ACTIVITY, Icons.Filled.History, R.string.tab_activity),
    TabSpec(Tab.READER, Icons.Filled.AutoStories, R.string.tab_reader),
    TabSpec(Tab.SETTINGS, Icons.Filled.Settings, R.string.tab_settings),
)

@Composable
fun MangaFoldRoot(vm: AppViewModel) {
    val current by vm.tab.collectAsState()
    val expanded = isExpandedWidth()
    NavigationSuiteScaffold(
        // cover screen (compact width): bottom bar; inner screen: navigation rail on the side
        layoutType = if (expanded) NavigationSuiteType.NavigationRail else NavigationSuiteType.NavigationBar,
        navigationSuiteItems = {
            tabs.forEach { t ->
                item(
                    selected = t.tab == current,
                    onClick = { vm.tab.value = t.tab },
                    icon = { Icon(t.icon, contentDescription = null) },
                    label = { Text(stringResource(t.label)) },
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            when (current) {
                Tab.DOWNLOAD -> DownloadScreen(vm, expanded)
                Tab.LIBRARY -> LibraryScreen(vm, expanded)
                Tab.ACTIVITY -> ActivityScreen(vm, expanded)
                Tab.READER -> ReaderHomeScreen(vm)
                Tab.SETTINGS -> SettingsScreen(vm)
            }
        }
    }
}
