package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WidgetThemeStyle
import com.example.ui.components.DotMatrixGrid
import com.example.ui.components.FlipDigitDisplay
import com.example.ui.components.ProgressRing
import com.example.ui.components.SharedAvatarCluster
import com.example.ui.components.palette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SpaceGrotesk
import kotlinx.coroutines.launch

@Composable
fun TutorialScreen(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val isLastPage = pagerState.currentPage == 3

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Skip Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Quick Tour",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onFinish,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tutorial_skip_button")
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Swipeable Pages
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (page) {
                    0 -> TutorialPageTrackUnits()
                    1 -> TutorialPageThemes()
                    2 -> TutorialPageChecklistMilestones()
                    else -> TutorialPagePreviewExport()
                }
            }
        }

        // Bottom Animated Indicator + Next / Get Started CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 26.dp else 8.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "pager_dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isLastPage) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                pagerState.currentPage + 1,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("tutorial_next_button")
            ) {
                Text(
                    text = if (isLastPage) "Get Started" else "Next",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TutorialPageTrackUnits() {
    var unitIndex by remember { mutableIntStateOf(0) }
    val samples = listOf("26" to "days left", "3w 5d" to "left", "624" to "hrs left")
    val (value, label) = samples[unitIndex]
    val haptics = LocalHapticFeedback.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        val pastel = WidgetThemeStyle.SOFT_PASTEL.palette()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(pastel.gradientColors))
                .border(1.dp, pastel.borderColor, RoundedCornerShape(28.dp))
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    unitIndex = (unitIndex + 1) % samples.size
                }
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProgressRing(
                        progress = 0.78f,
                        trackColor = pastel.progressTrack,
                        fillColor = pastel.progressFill,
                        strokeWidth = 3.5.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Text(text = "🎂", fontSize = 20.sp)
                    }
                    Column {
                        Text(
                            text = "Adam's Birthday",
                            style = MaterialTheme.typography.titleLarge,
                            color = pastel.primaryText
                        )
                        Text(
                            text = "Tap card to cycle units",
                            style = MaterialTheme.typography.labelMedium,
                            color = pastel.secondaryText
                        )
                    }
                }

                AnimatedContent(
                    targetState = value to label,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 })
                            .togetherWith(fadeOut() + slideOutVertically { -it / 3 })
                    },
                    label = "tutorial_unit_anim"
                ) { (num, lbl) ->
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = num,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 48.sp,
                            lineHeight = 48.sp,
                            color = pastel.primaryText
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.titleMedium,
                                color = pastel.secondaryText
                            )
                            Icon(
                                Icons.Rounded.SwapVert,
                                contentDescription = null,
                                tint = pastel.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        TutorialCopyBlock(
            stepTag = "STEP 1 OF 4",
            title = "Count down or up, your way",
            body = "Track upcoming trips, birthdays, and exams — or count up from meaningful days. Tap any big number to switch between Days, Weeks + Days, and Hours."
        )
    }
}

@Composable
private fun TutorialPageThemes() {
    var activeTheme by remember { mutableStateOf(WidgetThemeStyle.DOT_MATRIX) }
    val palette = activeTheme.palette()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(palette.gradientColors))
                .border(1.dp, palette.borderColor, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = activeTheme.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.secondaryText
                )
                if (activeTheme == WidgetThemeStyle.RETRO_FLIP_CLOCK) {
                    FlipDigitDisplay(valueText = "10", tileWidth = 42.dp, tileHeight = 56.dp, fontSizeSp = 30f)
                } else {
                    Text(
                        text = "42",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 52.sp,
                        lineHeight = 52.sp,
                        color = palette.primaryText
                    )
                }
                if (activeTheme == WidgetThemeStyle.DOT_MATRIX) {
                    DotMatrixGrid(
                        progress = 0.68f,
                        columns = 16,
                        rows = 2,
                        filledColor = palette.progressFill,
                        emptyColor = palette.progressTrack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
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
                                .fillMaxWidth(0.68f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(palette.progressFill)
                        )
                    }
                }
            }
        }

        // Interactive Theme Picker Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                WidgetThemeStyle.DOT_MATRIX,
                WidgetThemeStyle.RETRO_FLIP_CLOCK,
                WidgetThemeStyle.WARM_SUNSET,
                WidgetThemeStyle.SOFT_PASTEL
            ).forEach { style ->
                val selected = activeTheme == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            CircleShape
                        )
                        .clickable { activeTheme = style },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = style.shortLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        TutorialCopyBlock(
            stepTag = "STEP 2 OF 4",
            title = "6 curated widget themes",
            body = "Style every event with Minimal White Glass, Midnight Dark, Warm Sunset, Retro Flip-Clock, Soft Pastel, Dot Matrix — or your own background photo."
        )
    }
}

@Composable
private fun TutorialPageChecklistMilestones() {
    val checkedStates = remember { mutableStateListOf(true, false, false) }
    val items = listOf("Order custom cake", "Pick up gift & wrap", "Share invite link")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(26.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("100d", "30d", "7d", "1d").forEachIndexed { idx, label ->
                    val reached = idx <= 1
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (reached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (reached) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items.forEachIndexed { index, text ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { checkedStates[index] = !checkedStates[index] }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (checkedStates[index]) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            SharedAvatarCluster(friendNames = listOf("Maya", "Leo", "Sam"))
        }

        TutorialCopyBlock(
            stepTag = "STEP 3 OF 4",
            title = "Stay ready & celebrate",
            body = "Tap any countdown card to manage prep checklists, track milestone badges, burst confetti, copy WhatsApp wishes, and invite friends."
        )
    }
}

@Composable
private fun TutorialPagePreviewExport() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        val sunset = WidgetThemeStyle.WARM_SUNSET.palette()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini 2x2 widget preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(148.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(sunset.gradientColors))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "✈️", fontSize = 20.sp)
                    Column {
                        Text(
                            text = "42",
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            color = sunset.primaryText
                        )
                        Text(
                            text = "days left",
                            style = MaterialTheme.typography.labelMedium,
                            color = sunset.secondaryText
                        )
                    }
                    Text(
                        text = "Goa Trip · 2×2",
                        style = MaterialTheme.typography.labelSmall,
                        color = sunset.secondaryText
                    )
                }
            }

            // Mini 9:16 Story Card preview
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(184.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(WidgetThemeStyle.MIDNIGHT_DARK.palette().gradientColors))
                    .border(1.dp, WidgetThemeStyle.MIDNIGHT_DARK.palette().borderColor, RoundedCornerShape(20.dp))
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "STORY", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9DA6B8))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🎆", fontSize = 22.sp)
                        Text(
                            text = "10",
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = Color.White
                        )
                        Text(
                            text = "days left",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = Color(0xFF9DA6B8)
                        )
                    }
                    Text(
                        text = "DaysTo",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9DA6B8)
                    )
                }
            }
        }

        TutorialCopyBlock(
            stepTag = "STEP 4 OF 4",
            title = "Preview widgets & share stories",
            body = "Test Small (2×2), Medium (4×2), and Large (4×4) sizes on a phone mockup, then export crisp 1080×1920 vertical story cards anytime."
        )
    }
}

@Composable
private fun TutorialCopyBlock(
    stepTag: String,
    title: String,
    body: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        Text(
            text = stepTag,
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            letterSpacing = 1.sp
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
