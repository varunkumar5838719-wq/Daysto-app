package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import com.example.data.DisplayUnit
import com.example.data.WidgetSize
import com.example.data.WidgetThemeStyle
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SpaceGrotesk
import kotlin.math.roundToInt

@Composable
fun CountdownEditorialCard(
    entity: CountdownEntity,
    displayUnit: DisplayUnit,
    checklistDone: Int,
    checklistTotal: Int,
    onCardClick: () -> Unit,
    onCycleUnit: () -> Unit,
    onPreviewClick: () -> Unit,
    onShareClick: () -> Unit,
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = entity.parsedTheme
    val hasPhoto = !entity.photoPath.isNullOrBlank()
    val palette = remember(theme, hasPhoto) { theme.palette(hasPhoto) }
    val rawProgress = remember(entity) { DateUtils.computeProgress(entity) }
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "card_progress"
    )
    val (valueText, unitLabel) = remember(entity, displayUnit) {
        DateUtils.formattedValueAndUnit(entity, displayUnit)
    }
    val dateText = remember(entity) { DateUtils.formattedTargetDateTime(entity) }
    val timeBadge = remember(entity) {
        if (!entity.isCountUp) DateUtils.timeLeftBadge(entity) else null
    }
    val friends = entity.parsedSharedFriends
    val cardInteraction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current

    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(cardInteraction, pressedScale = 0.978f)
            .clip(shape)
            .border(1.dp, palette.borderColor, shape)
            .clickable(
                interactionSource = cardInteraction,
                indication = androidx.compose.material3.ripple(),
                onClick = onCardClick
            )
            .testTag("countdown_card_${entity.id}")
    ) {
        CountdownBackgroundLayer(
            theme = theme,
            photoPath = entity.photoPath,
            overlayAlpha = entity.overlayAlpha,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Top Row: Emoji Progress Ring + Title + Action Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProgressRing(
                    progress = progress,
                    trackColor = palette.progressTrack,
                    fillColor = palette.progressFill,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = entity.emoji, fontSize = 18.sp)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (entity.isCountUp) "Count up" else entity.parsedCategory.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText
                        )
                        if (entity.repeatYearly && !entity.isCountUp) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.badgeBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Repeat,
                                        contentDescription = null,
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Repeats Yearly",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                        color = palette.secondaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick action icons (48dp touch target)
                IconButton(
                    onClick = onPreviewClick,
                    modifier = Modifier.testTag("card_preview_button_${entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhoneAndroid,
                        contentDescription = "Preview widget on home screen",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.testTag("card_share_button_${entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share countdown story card",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Row: Tappable Big Bold Number (cycles Days / Weeks+Days / Hours)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleUnit()
                        }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .testTag("countdown_number_${entity.id}")
                ) {
                    AnimatedContent(
                        targetState = Triple(displayUnit, valueText, unitLabel),
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 3 })
                                .togetherWith(fadeOut() + slideOutVertically { -it / 3 })
                        },
                        label = "unit_cycle"
                    ) { (_, num, label) ->
                        if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FlipDigitDisplay(
                                    valueText = num,
                                    tileWidth = if (num.length > 4) 28.dp else 36.dp,
                                    tileHeight = 48.dp,
                                    fontSizeSp = if (num.length > 4) 19f else 26f
                                )
                                UnitSubtitleRow(label = label, color = palette.secondaryText)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = num,
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (num.length > 5) 34.sp else 46.sp,
                                    lineHeight = 46.sp,
                                    letterSpacing = (-1.8).sp,
                                    color = palette.primaryText,
                                    maxLines = 1
                                )
                                Column(modifier = Modifier.padding(bottom = 7.dp)) {
                                    UnitSubtitleRow(label = label, color = palette.secondaryText)
                                }
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = palette.primaryText.copy(alpha = 0.85f)
                    )
                    if (timeBadge != null) {
                        Text(
                            text = timeBadge,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.secondaryText
                        )
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = palette.secondaryText,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dot Matrix Grid (for DOT_MATRIX theme) OR sleek progress bar
            if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                DotMatrixGrid(
                    progress = progress,
                    columns = 18,
                    rows = 3,
                    filledColor = palette.progressFill,
                    emptyColor = palette.progressTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.progressTrack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.progressFill)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Micro Footer: Checklist progress + Shared Friends Avatar Cluster
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (checklistTotal > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.badgeBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$checklistDone/$checklistTotal prep",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText
                        )
                    }
                } else {
                    Text(
                        text = if (entity.isCountUp) "Since milestone" else "Tap for checklist",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryText.copy(alpha = 0.8f)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onInviteClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    if (friends.isNotEmpty()) {
                        SharedAvatarCluster(
                            friendNames = friends,
                            avatarSize = 20.dp,
                            textColor = palette.secondaryText,
                            borderColor = if (palette.isDark) Color(0xFF1C2029) else Color.White
                        )
                    } else {
                        Text(
                            text = "Invite friends",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitSubtitleRow(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = color,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = "Tap number to switch units",
            tint = color.copy(alpha = 0.7f),
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
fun CountdownCompactTile(
    entity: CountdownEntity,
    displayUnit: DisplayUnit,
    onCardClick: () -> Unit,
    onCycleUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = entity.parsedTheme
    val hasPhoto = !entity.photoPath.isNullOrBlank()
    val palette = remember(theme, hasPhoto) { theme.palette(hasPhoto) }
    val rawProgress = remember(entity) { DateUtils.computeProgress(entity) }
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tile_progress"
    )
    val (valueText, unitLabel) = remember(entity, displayUnit) {
        DateUtils.formattedValueAndUnit(entity, displayUnit)
    }
    val tileInteraction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .springPressScale(tileInteraction, pressedScale = 0.96f)
            .clip(shape)
            .border(1.dp, palette.borderColor, shape)
            .clickable(
                interactionSource = tileInteraction,
                indication = androidx.compose.material3.ripple(),
                onClick = onCardClick
            )
            .testTag("countdown_grid_card_${entity.id}")
    ) {
        CountdownBackgroundLayer(
            theme = theme,
            photoPath = entity.photoPath,
            overlayAlpha = entity.overlayAlpha,
            modifier = Modifier.matchParentSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProgressRing(
                    progress = progress,
                    trackColor = palette.progressTrack,
                    fillColor = palette.progressFill,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Text(text = entity.emoji, fontSize = 15.sp)
                }
                if (entity.repeatYearly && !entity.isCountUp) {
                    Icon(
                        imageVector = Icons.Rounded.Loop,
                        contentDescription = "Repeats yearly",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleUnit)
            ) {
                if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
                    FlipDigitDisplay(
                        valueText = valueText,
                        tileWidth = 24.dp,
                        tileHeight = 32.dp,
                        fontSizeSp = 16f
                    )
                } else {
                    Text(
                        text = valueText,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (valueText.length > 4) 24.sp else 34.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-1.2).sp,
                        color = palette.primaryText,
                        maxLines = 1
                    )
                }
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondaryText,
                    maxLines = 1
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                    DotMatrixGrid(
                        progress = progress,
                        columns = 10,
                        rows = 2,
                        filledColor = palette.progressFill,
                        emptyColor = palette.progressTrack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.progressTrack)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(palette.progressFill)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CountdownPreviewWidget(
    entity: CountdownEntity,
    size: WidgetSize,
    displayUnit: DisplayUnit = DisplayUnit.DAYS,
    modifier: Modifier = Modifier
) {
    val theme = entity.parsedTheme
    val hasPhoto = !entity.photoPath.isNullOrBlank()
    val palette = remember(theme, hasPhoto) { theme.palette(hasPhoto) }
    val progress = remember(entity) { DateUtils.computeProgress(entity) }
    val (valueText, unitLabel) = remember(entity, displayUnit) {
        DateUtils.formattedValueAndUnit(entity, displayUnit)
    }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, palette.borderColor, shape)
    ) {
        CountdownBackgroundLayer(
            theme = theme,
            photoPath = entity.photoPath,
            overlayAlpha = entity.overlayAlpha,
            modifier = Modifier.matchParentSize()
        )

        when (size) {
            WidgetSize.SMALL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProgressRing(
                            progress = progress,
                            trackColor = palette.progressTrack,
                            fillColor = palette.progressFill,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Text(text = entity.emoji, fontSize = 14.sp)
                        }
                        Text(
                            text = "${(progress * 100).roundToInt()}%",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = palette.secondaryText
                        )
                    }
                    Column {
                        if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
                            FlipDigitDisplay(
                                valueText = valueText,
                                tileWidth = 24.dp,
                                tileHeight = 32.dp,
                                fontSizeSp = 17f
                            )
                        } else {
                            Text(
                                text = valueText,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (valueText.length > 4) 24.sp else 32.sp,
                                lineHeight = 32.sp,
                                color = palette.primaryText,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            WidgetSize.MEDIUM -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = entity.emoji, fontSize = 20.sp)
                            Text(
                                text = entity.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = DateUtils.formattedTargetDateTime(entity),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = palette.secondaryText,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                            DotMatrixGrid(
                                progress = progress,
                                columns = 14,
                                rows = 2,
                                filledColor = palette.progressFill,
                                emptyColor = palette.progressTrack,
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .height(18.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(palette.progressTrack)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(palette.progressFill)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
                            FlipDigitDisplay(
                                valueText = valueText,
                                tileWidth = 26.dp,
                                tileHeight = 36.dp,
                                fontSizeSp = 18f
                            )
                        } else {
                            Text(
                                text = valueText,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (valueText.length > 4) 26.sp else 38.sp,
                                lineHeight = 38.sp,
                                color = palette.primaryText,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText,
                            maxLines = 1
                        )
                    }
                }
            }

            WidgetSize.LARGE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.badgeBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (entity.isCountUp) "COUNT UP" else entity.parsedCategory.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        }
                        Text(
                            text = "${(progress * 100).roundToInt()}%",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.secondaryText
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ProgressRing(
                            progress = progress,
                            trackColor = palette.progressTrack,
                            fillColor = palette.progressFill,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Text(text = entity.emoji, fontSize = 26.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
                            FlipDigitDisplay(
                                valueText = valueText,
                                tileWidth = 34.dp,
                                tileHeight = 46.dp,
                                fontSizeSp = 24f
                            )
                        } else {
                            Text(
                                text = valueText,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (valueText.length > 4) 36.sp else 54.sp,
                                lineHeight = 54.sp,
                                color = palette.primaryText,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = entity.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DateUtils.formattedTargetDateTime(entity),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryText,
                            maxLines = 1
                        )
                        if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                            DotMatrixGrid(
                                progress = progress,
                                columns = 12,
                                rows = 3,
                                filledColor = palette.progressFill,
                                emptyColor = palette.progressTrack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.progressTrack)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.progressFill)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
