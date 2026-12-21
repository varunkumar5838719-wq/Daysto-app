package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CountdownEntity
import com.example.data.DisplayUnit
import com.example.data.WidgetSize
import com.example.ui.DaysToUiState
import com.example.ui.components.CountdownPreviewWidget

@Composable
fun HomePreviewScreen(
    state: DaysToUiState,
    onSelectCountdown: (Long) -> Unit,
    onSelectSize: (WidgetSize) -> Unit,
    onCycleWallpaper: () -> Unit,
    onEditClick: (CountdownEntity) -> Unit,
    onShareClick: (Long) -> Unit,
    onPinWidget: (WidgetSize, Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val selected = state.previewCountdown
    val displayUnit = selected?.let { state.displayUnits[it.id] } ?: DisplayUnit.DAYS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.title_home_preview),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.subtitle_home_preview),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onCycleWallpaper,
                modifier = Modifier.testTag("switch_wallpaper_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wallpaper,
                    contentDescription = stringResource(R.string.cd_wallpaper_switch),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Widget Size Toggle Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WidgetSize.entries.forEach { size ->
                val isSelected = state.previewWidgetSize == size
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { onSelectSize(size) }
                        .testTag("widget_size_${size.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = size.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = size.spec,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Realistic Phone Home Screen Mockup
        val phoneDarkText = state.previewWallpaperIndex == 0
        val statusInk = if (phoneDarkText) Color(0xFF1E2226) else Color.White
        val appTileBg = if (phoneDarkText) Color(0x99FFFFFF) else Color(0x38FFFFFF)
        val dockBg = if (phoneDarkText) Color(0x9EFFFFFF) else Color(0x30FFFFFF)

        Box(
            modifier = Modifier
                .width(292.dp)
                .height(548.dp)
                .clip(RoundedCornerShape(42.dp))
                .background(Color(0xFF16181D))
                .border(8.dp, Color(0xFF23262E), RoundedCornerShape(42.dp))
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(34.dp))
            ) {
                // Wallpaper Background
                when (state.previewWallpaperIndex) {
                    0 -> Image(
                        painter = painterResource(id = R.drawable.img_home_wallpaper_1797829388003),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    1 -> Image(
                        painter = painterResource(id = R.drawable.img_goa_sunset_1797829388004),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    else -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1B2230), Color(0xFF11141B))
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Phone Status Bar + Dynamic Camera Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "9:41",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusInk,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 16.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0E0F13))
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = statusInk,
                                modifier = Modifier.size(12.dp)
                            )
                            Icon(
                                Icons.Rounded.BatteryFull,
                                contentDescription = null,
                                tint = statusInk,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Active Widget + Subtle App Icon Grid
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (selected != null) {
                            AnimatedContent(
                                targetState = Pair(selected, state.previewWidgetSize),
                                transitionSpec = {
                                    (fadeIn() + scaleIn(initialScale = 0.94f))
                                        .togetherWith(fadeOut())
                                },
                                label = "widget_size_preview"
                            ) { (entity, widgetSize) ->
                                when (widgetSize) {
                                    WidgetSize.SMALL -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            CountdownPreviewWidget(
                                                entity = entity,
                                                size = WidgetSize.SMALL,
                                                displayUnit = displayUnit,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(126.dp)
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(14.dp)
                                            ) {
                                                AppPlaceholderRow(appTileBg)
                                                AppPlaceholderRow(appTileBg)
                                            }
                                        }
                                    }

                                    WidgetSize.MEDIUM -> {
                                        CountdownPreviewWidget(
                                            entity = entity,
                                            size = WidgetSize.MEDIUM,
                                            displayUnit = displayUnit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(124.dp)
                                        )
                                    }

                                    WidgetSize.LARGE -> {
                                        CountdownPreviewWidget(
                                            entity = entity,
                                            size = WidgetSize.LARGE,
                                            displayUnit = displayUnit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(268.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Remaining minimalist app icon rows
                        when (state.previewWidgetSize) {
                            WidgetSize.SMALL -> {
                                AppIconGridRow(appTileBg)
                                AppIconGridRow(appTileBg)
                            }
                            WidgetSize.MEDIUM -> {
                                AppIconGridRow(appTileBg)
                                AppIconGridRow(appTileBg)
                            }
                            WidgetSize.LARGE -> {
                                AppIconGridRow(appTileBg)
                            }
                        }
                    }

                    // Bottom Dock Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(dockBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (phoneDarkText) Color(0xAAFFFFFF) else Color(0x45FFFFFF))
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Switch Countdown Selector Strip
        val previewOptions = state.activeCountdowns.ifEmpty { state.allCountdowns }
        if (previewOptions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                previewOptions.forEach { entity ->
                    val isSelected = selected?.id == entity.id
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                            .clickable { onSelectCountdown(entity.id) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${entity.emoji}  ${entity.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions for Selected Preview Countdown
        if (selected != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onPinWidget(state.previewWidgetSize, selected.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("preview_pin_widget_button")
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pin ${state.previewWidgetSize.spec} Widget to Home Screen")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onEditClick(selected) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_edit_button")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Theme")
                    }
                    OutlinedButton(
                        onClick = { onShareClick(selected.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Card")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPlaceholderRow(tileColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        repeat(2) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tileColor)
            )
        }
    }
}

@Composable
private fun AppIconGridRow(tileColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        repeat(4) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tileColor)
                )
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(tileColor.copy(alpha = 0.65f))
                )
            }
        }
    }
}
