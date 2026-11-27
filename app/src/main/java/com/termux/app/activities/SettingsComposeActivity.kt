package com.termux.app.activities

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import com.termux.R
import com.termux.shared.logger.Logger
import com.termux.shared.termux.settings.preferences.TermuxAppSharedPreferences
import com.termux.terminal.compose.TerminalFontCatalog
import com.termux.terminal.compose.TerminalFontImporter
import com.termux.terminal.compose.TerminalFontLoader
import com.termux.terminal.compose.TermuxExpressiveTheme
import com.termux.terminal.compose.settings.SettingsScreen
import com.termux.terminal.compose.settings.SettingsViewModel
import com.termux.terminal.compose.settings.X11SettingsViewModel

/**
 * Compose replacement for {@link SettingsActivity}.
 *
 * Hosts the adaptive settings shell (spec 034); the shell owns navigation
 * between categories, About, Licenses and X11. This activity only supplies the
 * font picker and the finish callback.
 */
class SettingsComposeActivity : ComponentActivity() {

    companion object {
        private const val LOG_TAG = "SettingsComposeActivity"
    }

    private lateinit var mViewModel: SettingsViewModel
    private lateinit var mX11ViewModel: X11SettingsViewModel
    private lateinit var mPreferences: TermuxAppSharedPreferences

    /**
     * Incremented on every resume. Reading it from composition makes the app UI font
     * reload when returning from the system font picker (font import).
     */
    private var mFontRevision by mutableIntStateOf(0)

    /** System file picker for importing a font from shared storage into ~/.termux/font.ttf. */
    private val mFontPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            val error = TerminalFontImporter.importFont(this, uri)
            if (error != null) {
                Logger.logErrorExtended(LOG_TAG, "Font import failed\n" + error)
                Toast.makeText(this, R.string.font_import_failed, Toast.LENGTH_LONG).show()
            } else {
                mViewModel.setTerminalFont(TerminalFontCatalog.CUSTOM_FONT_ID)
                Toast.makeText(this, R.string.font_import_ok, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mViewModel = ViewModelProvider(this)[SettingsViewModel::class.java]
        mX11ViewModel = ViewModelProvider(this)[X11SettingsViewModel::class.java]
        mPreferences = TermuxAppSharedPreferences.build(this, true)

        setContent {
            // The whole settings UI mirrors the terminal font. Keyed on revision + font id so
            // only a real font change (or resume bump) reloads the Typeface from disk.
            val fontId = mPreferences.getTerminalFont()
            val terminalTypeface = remember(mFontRevision, fontId) {
                TerminalFontLoader.resolve(this@SettingsComposeActivity, fontId)
            }
            val settingsState by mViewModel.uiState.collectAsState()
            TermuxExpressiveTheme(
                themeId = settingsState.themeId,
                terminalTypeface = terminalTypeface
            ) {
                SettingsScreen(
                    viewModel = mViewModel,
                    x11ViewModel = mX11ViewModel,
                    onNavigateUp = { finish() },
                    onImportFont = {
                        mFontPickerLauncher.launch(TerminalFontImporter.PICKER_MIME_TYPES)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mViewModel.reload()
        mX11ViewModel.reload()
        mFontRevision++
    }
}
