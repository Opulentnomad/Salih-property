package app.mangafold.reader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.mangafold.ui.LocalFold
import app.mangafold.ui.MangaFoldTheme
import app.mangafold.ui.localized
import androidx.compose.runtime.CompositionLocalProvider
import app.mangafold.ui.rememberFoldState

/** Full-screen, immersive reader for `.cbz` and `.pdf`, tracking the fold state of the device. */
class ReaderActivity : ComponentActivity() {
    private val vm: ReaderViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val path = intent.getStringExtra(EXTRA_PATH)
        val uri: Uri? = intent.data
        vm.open(path, uri, uri?.let { displayName(it) })

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            val fold by rememberFoldState(this)
            MangaFoldTheme {
                CompositionLocalProvider(LocalFold provides fold) {
                    ReaderScreen(
                        vm = vm,
                        fold = fold,
                        onClose = { finish() },
                        onHudVisible = { visible ->
                            // immersive when the HUD is hidden
                            WindowCompat.setDecorFitsSystemWindows(window, false)
                            if (visible) controller.show(WindowInsetsCompat.Type.systemBars())
                            else controller.hide(WindowInsetsCompat.Type.systemBars())
                        },
                    )
                }
            }
        }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    companion object {
        const val EXTRA_PATH = "path"

        fun open(context: Context, path: String) = context.startActivity(
            Intent(context, ReaderActivity::class.java).putExtra(EXTRA_PATH, path),
        )

        fun open(context: Context, uri: Uri) = context.startActivity(
            Intent(context, ReaderActivity::class.java).setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        )
    }
}
