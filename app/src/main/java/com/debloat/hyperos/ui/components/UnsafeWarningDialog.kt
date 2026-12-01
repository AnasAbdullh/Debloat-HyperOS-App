package com.debloat.hyperos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.UnsafeConfirmationRequest

@Composable
fun UnsafeWarningDialog(
    request: UnsafeConfirmationRequest,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DebloatTheme.colors
    val isArabic = LocalConfiguration.current.locales[0].language == "ar"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = colors.unsafeContent
            )
        },
        title = {
            Text(
                text = stringResource(R.string.unsafe_dialog_title),
                color = colors.onSurfacePrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.unsafe_dialog_subtitle),
                    color = colors.onSurfaceSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                request.unsafePackages.forEach { pkg ->
                    Surface(
                        color = colors.unsafeContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = pkg.packageName,
                                color = colors.unsafeContent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(textDirection = TextDirection.Ltr)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val consequence = if (isArabic) {
                                pkg.unsafeConsequenceAr ?: pkg.descriptionAr
                            } else {
                                pkg.unsafeConsequenceEn ?: pkg.descriptionEn
                            }
                            Text(
                                text = consequence,
                                color = colors.onSurfacePrimary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.unsafeContent,
                    contentColor = colors.onPrimaryAccent
                )
            ) {
                Text(
                    text = stringResource(R.string.unsafe_dialog_confirm),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.dialog_cancel),
                    color = colors.onSurfaceSecondary
                )
            }
        }
    )
}
