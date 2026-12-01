package com.debloat.hyperos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.ShizukuStatus

@Composable
fun CompactTopBar(
    shizukuStatus: ShizukuStatus,
    onStatusPillClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val isNarrow = LocalConfiguration.current.screenWidthDp < 360

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = colors.onSurfacePrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!isNarrow) {
                    ShizukuStatusPill(
                        status = shizukuStatus,
                        onClick = onStatusPillClick
                    )
                }
            }

            IconButton(
                onClick = onHistoryClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = stringResource(R.string.cd_history),
                    tint = colors.onSurfaceSecondary
                )
            }

            IconButton(
                onClick = onRefreshClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = colors.onSurfaceSecondary
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    tint = colors.onSurfaceSecondary
                )
            }
        }

        if (isNarrow) {
            ShizukuStatusPill(
                status = shizukuStatus,
                onClick = onStatusPillClick,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun ShizukuStatusPill(
    status: ShizukuStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val (labelRes, containerColor, contentColor) = when (status) {
        ShizukuStatus.CONNECTED -> Triple(
            R.string.shizuku_connected,
            colors.safeContainer,
            colors.safeContent
        )
        ShizukuStatus.GRANT_REQUIRED -> Triple(
            R.string.shizuku_grant,
            colors.primaryAccentContainer,
            colors.primaryAccentText
        )
        ShizukuStatus.STOPPED -> Triple(
            R.string.shizuku_stopped,
            colors.cautionContainer,
            colors.cautionContent
        )
        ShizukuStatus.NOT_INSTALLED -> Triple(
            R.string.shizuku_install,
            colors.unsafeContainer,
            colors.unsafeContent
        )
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(contentColor)
            )
            Text(
                text = stringResource(labelRes),
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
