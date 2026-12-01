package com.debloat.hyperos.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.shizuku.ShizukuManager
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.ShizukuStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShizukuGuideSheet(
    status: ShizukuStatus,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DebloatTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 4.dp)
            ) {
                Surface(
                    color = colors.checkboxUnchecked,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.matchParentSize()
                ) {}
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.shizuku_guide_title),
                color = colors.onSurfacePrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            val statusDescription = when (status) {
                ShizukuStatus.CONNECTED -> R.string.shizuku_status_connected_desc
                ShizukuStatus.GRANT_REQUIRED -> R.string.shizuku_status_grant_desc
                ShizukuStatus.STOPPED -> R.string.shizuku_status_stopped_desc
                ShizukuStatus.NOT_INSTALLED -> R.string.shizuku_status_missing_desc
            }
            Text(
                text = stringResource(statusDescription),
                color = colors.onSurfaceSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            if (status == ShizukuStatus.STOPPED || status == ShizukuStatus.NOT_INSTALLED) {
                Surface(
                    color = colors.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shizuku_guide_step1),
                            color = colors.onSurfacePrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = stringResource(R.string.shizuku_guide_step2),
                            color = colors.onSurfacePrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = stringResource(R.string.shizuku_guide_step3),
                            color = colors.onSurfacePrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            when (status) {
                ShizukuStatus.GRANT_REQUIRED -> {
                    Button(
                        onClick = {
                            onRequestPermission()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shizuku_grant_action),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                ShizukuStatus.STOPPED -> {
                    Button(
                        onClick = {
                            val launch = context.packageManager.getLaunchIntentForPackage(
                                ShizukuManager.SHIZUKU_PACKAGE_NAME
                            )
                            if (launch != null) {
                                context.startActivity(launch)
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_open_link_error),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shizuku_open_app),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                ShizukuStatus.NOT_INSTALLED -> {
                    Button(
                        onClick = {
                            try {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://shizuku.rikka.app/")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_open_link_error),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shizuku_get_app),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                ShizukuStatus.CONNECTED -> Unit
            }
        }
    }
}
