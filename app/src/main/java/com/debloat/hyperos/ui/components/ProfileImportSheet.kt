package com.debloat.hyperos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.ui.theme.DebloatTheme

data class ProfileImportItemUi(
    val packageName: String,
    val appLabel: String,
    val actionType: String,
    val isUnsafe: Boolean,
    val defaultSelected: Boolean
)

data class ProfileImportPreviewUiState(
    val readyItems: List<ProfileImportItemUi> = emptyList(),
    val alreadyTargetItems: List<Pair<String, String>> = emptyList(),
    val missingItems: List<String> = emptyList(),
    val hasUnsafe: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileImportSheet(
    previewState: ProfileImportPreviewUiState,
    onApply: (selectedPackages: Map<String, Boolean>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DebloatTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectionMap = remember(previewState) {
        mutableStateMapOf<String, Boolean>().apply {
            previewState.readyItems.forEach { item ->
                put(item.packageName, item.defaultSelected)
            }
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
                text = stringResource(R.string.profile_import_title),
                color = colors.onSurfacePrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (previewState.hasUnsafe) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.unsafeContainer, RoundedCornerShape(12.dp))
                        .border(1.dp, colors.unsafeContent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.unsafeContent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.profile_import_unsafe_warning),
                        color = colors.unsafeContent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (previewState.readyItems.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.profile_import_ready_section, previewState.readyItems.size),
                    color = colors.primaryAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                previewState.readyItems.forEach { item ->
                    val isChecked = selectionMap[item.packageName] ?: false
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectionMap[item.packageName] = !isChecked }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked -> selectionMap[item.packageName] = checked },
                            colors = CheckboxDefaults.colors(
                                checkedColor = if (item.isUnsafe) colors.unsafeContent else colors.primaryAccent,
                                checkmarkColor = colors.onPrimaryAccent
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.appLabel,
                                    color = colors.onSurfacePrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (item.isUnsafe) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.safety_unsafe),
                                        color = colors.unsafeContent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .background(colors.unsafeContainer, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${item.packageName} • ${formatActionName(item.actionType)}",
                                color = colors.onSurfaceSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (previewState.alreadyTargetItems.isNotEmpty()) {
                HorizontalDivider(color = colors.dividerSubtle)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.profile_import_already_section, previewState.alreadyTargetItems.size),
                    color = colors.onSurfaceSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                previewState.alreadyTargetItems.forEach { (pkg, label) ->
                    Text(
                        text = "• $label ($pkg)",
                        color = colors.onSurfaceSecondary.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (previewState.missingItems.isNotEmpty()) {
                HorizontalDivider(color = colors.dividerSubtle)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.profile_import_missing_section, previewState.missingItems.size),
                    color = colors.onSurfaceSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                previewState.missingItems.forEach { pkg ->
                    Text(
                        text = "• $pkg",
                        color = colors.onSurfaceSecondary.copy(alpha = 0.5f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Button(
                onClick = { onApply(selectionMap.toMap()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.onPrimaryAccent
                ),
                enabled = selectionMap.values.any { it }
            ) {
                Text(
                    text = stringResource(R.string.profile_import_apply_button),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun formatActionName(actionType: String): String = when (actionType) {
    "UNINSTALL_USER_0" -> "Uninstall"
    "DISABLE_USER_0" -> "Disable"
    "ENABLE" -> "Enable"
    "RESTORE_EXISTING" -> "Restore"
    else -> actionType
}
