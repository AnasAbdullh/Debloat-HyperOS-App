package com.debloat.hyperos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.MainTab
import com.debloat.hyperos.viewmodel.PackageAction

@Composable
fun FloatingSelectionBar(
    activeTab: MainTab,
    selectedCount: Int,
    batchInProgress: Boolean,
    batchLabel: String,
    batchCompleted: Int,
    batchTotal: Int,
    onClearSelection: () -> Unit,
    onActionClick: (PackageAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val visible = selectedCount > 0 || batchInProgress

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                color = colors.surfaceContainer,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, colors.outlineSubtle),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (batchInProgress) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primaryAccent
                        )
                        Text(
                            text = if (batchTotal > 0) {
                                "$batchLabel ($batchCompleted/$batchTotal)"
                            } else {
                                batchLabel
                            },
                            color = colors.onSurfacePrimary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onClearSelection)
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.selected_count, selectedCount),
                                color = colors.selectedCountText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_selection),
                                tint = colors.onSurfaceSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (activeTab) {
                                MainTab.INSTALLED -> {
                                    SecondaryPillButton(
                                        label = stringResource(R.string.action_disable),
                                        onClick = { onActionClick(PackageAction.DISABLE) }
                                    )
                                    PrimaryPillButton(
                                        label = stringResource(R.string.action_uninstall),
                                        onClick = { onActionClick(PackageAction.UNINSTALL) }
                                    )
                                }
                                MainTab.DISABLED -> {
                                    SecondaryPillButton(
                                        label = stringResource(R.string.action_uninstall),
                                        onClick = { onActionClick(PackageAction.UNINSTALL) }
                                    )
                                    PrimaryPillButton(
                                        label = stringResource(R.string.action_enable),
                                        onClick = { onActionClick(PackageAction.ENABLE) }
                                    )
                                }
                                MainTab.REMOVED -> {
                                    PrimaryPillButton(
                                        label = stringResource(R.string.action_restore),
                                        onClick = { onActionClick(PackageAction.RESTORE) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrimaryPillButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = DebloatTheme.colors
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primaryAccent,
            contentColor = colors.onPrimaryAccent
        ),
        modifier = Modifier.height(40.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SecondaryPillButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = DebloatTheme.colors
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.outlineSubtle,
            contentColor = colors.onSurfacePrimary
        ),
        modifier = Modifier.height(40.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}
