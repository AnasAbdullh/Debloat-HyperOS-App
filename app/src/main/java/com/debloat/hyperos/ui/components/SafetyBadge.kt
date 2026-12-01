package com.debloat.hyperos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debloat.hyperos.R
import com.debloat.hyperos.core.safety.SafetyLevel
import com.debloat.hyperos.ui.theme.DebloatTheme

@Composable
fun SafetyPill(
    safetyLevel: SafetyLevel,
    isTracking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val (labelRes, containerColor, contentColor) = when {
        safetyLevel == SafetyLevel.UNSAFE -> Triple(
            R.string.safety_unsafe,
            colors.unsafeContainer,
            colors.unsafeContent
        )
        safetyLevel == SafetyLevel.EXPERT -> Triple(
            R.string.safety_expert,
            colors.expertContainer,
            colors.expertContent
        )
        safetyLevel == SafetyLevel.ADVANCED -> Triple(
            R.string.safety_caution,
            colors.cautionContainer,
            colors.cautionContent
        )
        safetyLevel == SafetyLevel.RECOMMENDED && isTracking -> Triple(
            R.string.safety_tracking,
            colors.cautionContainer,
            colors.cautionContent
        )
        safetyLevel == SafetyLevel.RECOMMENDED -> Triple(
            R.string.safety_safe,
            colors.safeContainer,
            colors.safeContent
        )
        else -> Triple(
            R.string.safety_unknown,
            colors.neutralBadgeContainer,
            colors.neutralBadgeContent
        )
    }

    TintedPill(
        text = stringResource(labelRes),
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier
    )
}

@Composable
fun PackageStatePill(
    isInstalled: Boolean,
    isDisabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    when {
        !isInstalled -> TintedPill(
            text = stringResource(R.string.state_removed),
            containerColor = colors.unsafeContainer,
            contentColor = colors.unsafeContent,
            modifier = modifier
        )
        isDisabled -> TintedPill(
            text = stringResource(R.string.state_disabled),
            containerColor = colors.neutralBadgeContainer,
            contentColor = colors.neutralBadgeContent,
            modifier = modifier
        )
    }
}

@Composable
fun TintedPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(contentColor)
                )
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun SafetyStatusBanner(
    safetyLevel: SafetyLevel,
    modifier: Modifier = Modifier
) {
    val colors = DebloatTheme.colors
    val (labelRes, containerColor, contentColor, icon) = when (safetyLevel) {
        SafetyLevel.RECOMMENDED -> Quad(
            R.string.safety_banner_recommended,
            colors.safeContainer,
            colors.safeContent,
            Icons.Rounded.CheckCircle
        )
        SafetyLevel.ADVANCED -> Quad(
            R.string.safety_banner_advanced,
            colors.cautionContainer,
            colors.cautionContent,
            Icons.Rounded.Info
        )
        SafetyLevel.EXPERT -> Quad(
            R.string.safety_banner_expert,
            colors.expertContainer,
            colors.expertContent,
            Icons.Rounded.Shield
        )
        SafetyLevel.UNSAFE -> Quad(
            R.string.safety_banner_unsafe,
            colors.unsafeContainer,
            colors.unsafeContent,
            Icons.Rounded.Warning
        )
        SafetyLevel.UNKNOWN -> Quad(
            R.string.safety_banner_unknown,
            colors.neutralBadgeContainer,
            colors.neutralBadgeContent,
            Icons.Rounded.Info
        )
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(labelRes),
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
