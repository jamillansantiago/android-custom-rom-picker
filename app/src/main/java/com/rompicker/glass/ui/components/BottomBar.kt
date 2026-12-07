package com.rompicker.glass.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.annotation.StringRes
import com.rompicker.glass.R
import com.rompicker.glass.ui.theme.ActiveGreen
import com.rompicker.glass.ui.theme.Hairline
import com.rompicker.glass.ui.theme.OnActiveGreen
import com.rompicker.glass.ui.theme.SurfaceElevated
import com.rompicker.glass.ui.theme.TextSecondary
import com.rompicker.glass.ui.theme.Warning

data class BottomTab(
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

val bottomTabs = listOf(
    BottomTab(R.string.tab_explore, Icons.Rounded.Home),
    BottomTab(R.string.tab_downloads, Icons.Rounded.Download),
    BottomTab(R.string.tab_settings, Icons.Rounded.Tune)
)

@Composable
fun AppBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    downloadCount: Int,
    hasActiveDownloads: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = context.resources.configuration
    val isTablet = configuration.screenWidthDp >= 600

    Box(
        modifier = if (isTablet) {
            Modifier.width(400.dp)
        } else {
            modifier.fillMaxWidth()
        }
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(SurfaceElevated)
                .border(1.dp, Hairline, RoundedCornerShape(30.dp))
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomTabs.forEachIndexed { index, tab ->
                val active = index == selected
                val label = stringResource(tab.labelRes)
                val tint by animateColorAsState(
                    targetValue = if (active) OnActiveGreen else TextSecondary,
                    label = "tab-tint"
                )
                val scale by animateFloatAsState(
                    targetValue = if (active) 1f else 0.94f,
                    label = "tab-scale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .then(
                            if (active) Modifier.background(ActiveGreen) else Modifier
                        )
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size((19 * scale).dp)
                            )
                            if (index == 1 && (hasActiveDownloads || downloadCount > 0)) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(if (hasActiveDownloads) 7.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (hasActiveDownloads) Warning else Color.White)
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = active,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            Row {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = label,
                                    color = tint,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
