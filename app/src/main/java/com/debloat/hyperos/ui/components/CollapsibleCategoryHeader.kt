package com.debloat.hyperos.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.CategoryAccordionUi

@Composable
fun CollapsibleCategoryHeader(
    group: CategoryAccordionUi,
    onToggleExpand: () -> Unit,
    onSelectAllToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val chevronRotation by animateFloatAsState(
        targetValue = if (group.isExpanded) (if (isRtl) -90f else 90f) else 0f,
        label = "chevronRotation"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(start = 16.dp, end = 28.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(
                    if (group.isExpanded) R.string.cd_collapse_category else R.string.cd_expand_category
                ),
                tint = colors.onSurfaceSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(chevronRotation)
            )

            Text(
                text = group.category,
                color = colors.onSurfacePrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Surface(
                color = colors.neutralBadgeContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "${group.apps.size}/${group.totalInCategory}",
                    color = colors.neutralBadgeContent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onSelectAllToggle(!group.allSelected) }
        ) {
            Text(
                text = stringResource(R.string.select_all_short),
                color = colors.selectAllText,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(4.dp))
            Checkbox(
                checked = group.allSelected,
                onCheckedChange = onSelectAllToggle,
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
