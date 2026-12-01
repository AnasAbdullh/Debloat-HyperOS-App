package com.debloat.hyperos.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.PackageItemUi

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PackageListCard(
    item: PackageItemUi,
    onCardClick: () -> Unit,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val contentAlpha = if (!item.isInstalled || item.isDisabled) 0.78f else 1f
    val shape = RoundedCornerShape(16.dp)

    Surface(
        color = colors.surfaceContainerLow,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(shape)
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = { onSelectedChange(!item.isSelected) }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppSquircleIcon(
                packageName = item.packageName,
                contentDescription = item.name,
                versionCode = item.versionCode,
                size = 44.dp,
                cornerRadius = 12.dp
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.name,
                        color = colors.onSurfacePrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    SafetyPill(
                        safetyLevel = item.safetyLevel,
                        isTracking = item.isTracking
                    )

                    if (!item.isInstalled || item.isDisabled) {
                        PackageStatePill(
                            isInstalled = item.isInstalled,
                            isDisabled = item.isDisabled
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = item.packageName,
                    color = colors.onSurfaceSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
            }

            Checkbox(
                checked = item.isSelected,
                onCheckedChange = onSelectedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.primaryAccent,
                    checkmarkColor = colors.onPrimaryAccent,
                    uncheckedColor = colors.checkboxUnchecked
                ),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
