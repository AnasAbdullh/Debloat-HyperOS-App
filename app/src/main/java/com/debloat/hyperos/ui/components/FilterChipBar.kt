package com.debloat.hyperos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.ui.theme.DebloatTheme
import com.debloat.hyperos.viewmodel.FilterChipType

@Composable
fun FilterChipBar(
    selectedChip: FilterChipType,
    onChipSelected: (FilterChipType) -> Unit,
    modifier: Modifier = Modifier
) {
    val chips = listOf(
        FilterChipType.ALL to R.string.chip_all,
        FilterChipType.SAFE to R.string.chip_safe,
        FilterChipType.TRACKING to R.string.chip_tracking,
        FilterChipType.XIAOMI to R.string.chip_xiaomi,
        FilterChipType.GOOGLE to R.string.chip_google,
        FilterChipType.USER to R.string.chip_user,
        FilterChipType.UNSAFE to R.string.chip_unsafe
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(chips, key = { it.first.name }) { (chip, labelRes) ->
            FilterPillChip(
                label = stringResource(labelRes),
                selected = selectedChip == chip,
                onClick = { onChipSelected(chip) }
            )
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = DebloatTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val fillColor = if (selected) colors.primaryAccentContainer else Color.Transparent
    val borderColor = if (selected) colors.primaryAccent else colors.outlineSubtle
    val textColor = if (selected) colors.primaryAccentText else colors.filterChipUnselectedText

    Surface(
        color = fillColor,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(34.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
