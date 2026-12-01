package com.debloat.hyperos

import android.content.res.Configuration
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.data.AppLanguage
import com.debloat.hyperos.data.SettingsRepository
import com.debloat.hyperos.shizuku.ShizukuManager
import com.debloat.hyperos.ui.screens.MainScreen
import com.debloat.hyperos.ui.theme.DebloatHyperOSTheme
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.ui.theme.ThemeOption
import com.debloat.hyperos.viewmodel.DebloatViewModelFactory
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DebloatApp
        val viewModelFactory = DebloatViewModelFactory(application, app.repository)

        setContent {
            val context = LocalContext.current
            val settingsRepo = remember { SettingsRepository(context) }
            val scope = rememberCoroutineScope()

            val rawTheme by settingsRepo.themeOption.collectAsState(initial = ThemeOption.AMOLED.name)
            val currentLanguage by settingsRepo.language.collectAsState(initial = AppLanguage.SYSTEM)

            var showExitDialog by remember { mutableStateOf(false) }

            val currentTheme = when (rawTheme) {
                ThemeOption.LIGHT.name -> ThemeOption.LIGHT
                ThemeOption.DARK.name -> ThemeOption.DARK
                ThemeOption.SYSTEM.name -> ThemeOption.SYSTEM
                else -> ThemeOption.AMOLED
            }

            val (locale, layoutDirection) = when (currentLanguage) {
                AppLanguage.ARABIC -> Locale("ar") to LayoutDirection.Rtl
                AppLanguage.ENGLISH -> Locale("en") to LayoutDirection.Ltr
                AppLanguage.SYSTEM -> {
                    val systemLocale = Locale.getDefault()
                    val isRtl = TextUtils.getLayoutDirectionFromLocale(systemLocale) == View.LAYOUT_DIRECTION_RTL
                    systemLocale to (if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
                }
            }

            val configuration = LocalConfiguration.current
            val localizedConfiguration = remember(configuration, locale) {
                Configuration(configuration).apply {
                    setLocale(locale)
                }
            }

            val localizedContext = remember(context, locale) {
                context.createConfigurationContext(localizedConfiguration)
            }

            CompositionLocalProvider(
                LocalConfiguration provides localizedConfiguration,
                LocalContext provides localizedContext,
                LocalLayoutDirection provides layoutDirection
            ) {
                DebloatHyperOSTheme(themeOption = currentTheme) {
                    val colors = DebloatTheme.colors
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = colors.background
                    ) {
                        BackHandler {
                            showExitDialog = true
                        }

                        MainScreen(
                            viewModelFactory = viewModelFactory,
                            currentTheme = currentTheme,
                            currentLanguage = currentLanguage,
                            onThemeChange = { newTheme ->
                                scope.launch { settingsRepo.setThemeMode(newTheme.name) }
                            },
                            onLanguageChange = { newLang ->
                                scope.launch { settingsRepo.setLanguage(newLang) }
                            }
                        )

                        if (showExitDialog) {
                            AlertDialog(
                                onDismissRequest = { showExitDialog = false },
                                title = {
                                    Text(
                                        text = localizedContext.getString(R.string.exit_dialog_title),
                                        color = colors.onSurfacePrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                text = {
                                    Text(
                                        text = localizedContext.getString(R.string.exit_dialog_message),
                                        color = colors.onSurfaceSecondary,
                                        fontSize = 14.sp
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showExitDialog = false
                                            finish()
                                        }
                                    ) {
                                        Text(
                                            text = localizedContext.getString(R.string.exit_dialog_confirm),
                                            color = colors.primaryAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showExitDialog = false }) {
                                        Text(
                                            text = localizedContext.getString(R.string.exit_dialog_cancel),
                                            color = colors.onSurfaceSecondary
                                        )
                                    }
                                },
                                containerColor = colors.surfaceContainer,
                                shape = RoundedCornerShape(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ShizukuManager.refreshConnectionState()
    }
}
