package com.debloat.hyperos.ui.components

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.data.AppLanguage
import com.debloat.hyperos.data.AppUpdateInfo
import com.debloat.hyperos.data.UpdateChecker
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.ui.theme.ThemeOption
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    currentTheme: ThemeOption,
    currentLanguage: AppLanguage,
    onThemeChange: (ThemeOption) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onExportProfileClick: () -> Unit,
    onImportProfileClick: () -> Unit,
    onOpenHistoryClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DebloatTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateInfoDialog by remember { mutableStateOf<AppUpdateInfo?>(null) }

    fun isNetworkAvailable(ctx: Context): Boolean {
        return try {
            val connectivityManager = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = connectivityManager?.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                color = colors.onSurfacePrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.theme_section),
                color = colors.primaryAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            ThemeOptionItem(stringResource(R.string.theme_amoled), currentTheme == ThemeOption.AMOLED) {
                onThemeChange(ThemeOption.AMOLED)
            }
            ThemeOptionItem(stringResource(R.string.theme_dark), currentTheme == ThemeOption.DARK) {
                onThemeChange(ThemeOption.DARK)
            }
            ThemeOptionItem(stringResource(R.string.theme_light), currentTheme == ThemeOption.LIGHT) {
                onThemeChange(ThemeOption.LIGHT)
            }
            ThemeOptionItem(stringResource(R.string.theme_system), currentTheme == ThemeOption.SYSTEM) {
                onThemeChange(ThemeOption.SYSTEM)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.lang_section),
                color = colors.primaryAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            ThemeOptionItem(stringResource(R.string.lang_system), currentLanguage == AppLanguage.SYSTEM) {
                onLanguageChange(AppLanguage.SYSTEM)
            }
            ThemeOptionItem(stringResource(R.string.lang_ar), currentLanguage == AppLanguage.ARABIC) {
                onLanguageChange(AppLanguage.ARABIC)
            }
            ThemeOptionItem(stringResource(R.string.lang_en), currentLanguage == AppLanguage.ENGLISH) {
                onLanguageChange(AppLanguage.ENGLISH)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.dividerSubtle)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.profile_section),
                color = colors.primaryAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportProfileClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Upload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.onSurfacePrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.profile_export),
                        color = colors.onSurfacePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedButton(
                    onClick = onImportProfileClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.onSurfacePrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.profile_import),
                        color = colors.onSurfacePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onOpenHistoryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.primaryAccent
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.history_title),
                    color = colors.primaryAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.dividerSubtle)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.settings_about_section),
                color = colors.primaryAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.settings_version_label),
                color = colors.onSurfacePrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(R.string.settings_developer_label),
                color = colors.onSurfaceSecondary,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        try {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/AnasAbdullh/Debloat-HyperOS-App")
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_open_link_error),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_github),
                        color = colors.onSurfacePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Button(
                    onClick = {
                        if (!isNetworkAvailable(context)) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_no_internet),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }

                        scope.launch {
                            isCheckingUpdates = true
                            try {
                                val (hasUpdate, info) = UpdateChecker.checkForUpdates(context)
                                if (hasUpdate && info != null) {
                                    updateInfoDialog = info
                                } else {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.settings_latest_version),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } catch (e: Exception) {
                                Log.e("UpdateChecker", "Error checking update", e)
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_update_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } finally {
                                isCheckingUpdates = false
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    enabled = !isCheckingUpdates
                ) {
                    if (isCheckingUpdates) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = colors.onPrimaryAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.settings_updates),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    updateInfoDialog?.let { updateInfo ->
        AlertDialog(
            onDismissRequest = { updateInfoDialog = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surfaceContainer,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colors.primaryAccent
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_new_update, updateInfo.latestVersionName),
                    color = colors.onSurfacePrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = updateInfo.releaseNotes,
                    color = colors.onSurfaceSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.downloadUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_open_link_error),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        updateInfoDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    )
                ) {
                    Text(stringResource(R.string.settings_download))
                }
            },
            dismissButton = {
                TextButton(onClick = { updateInfoDialog = null }) {
                    Text(
                        text = stringResource(R.string.settings_later),
                        color = colors.onSurfaceSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun ThemeOptionItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = DebloatTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = colors.primaryAccent)
        )
        Text(
            text = label,
            color = colors.onSurfacePrimary,
            fontSize = 15.sp,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
