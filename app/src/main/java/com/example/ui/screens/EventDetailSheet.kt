package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiChecklistState
import com.example.ai.AiWishState
import com.example.ai.WishTone
import com.example.data.ChecklistItemEntity
import com.example.data.CountdownEntity
import com.example.data.DateUtils
import com.example.data.DisplayUnit
import com.example.data.JournalEntryEntity
import com.example.data.WidgetThemeStyle
import com.example.export.BackupAndCalendarHelper
import com.example.reminders.ReminderScheduler
import com.example.ui.components.AiAssistantSection
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.CountdownBackgroundLayer
import com.example.ui.components.DotMatrixGrid
import com.example.ui.components.FlipDigitDisplay
import com.example.ui.components.JournalSection
import com.example.ui.components.ProgressRing
import com.example.ui.components.SharedAvatarCluster
import com.example.ui.components.palette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SpaceGrotesk
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailSheet(
    entity: CountdownEntity,
    checklist: List<ChecklistItemEntity>,
    journalEntries: List<JournalEntryEntity>,
    aiChecklistState: AiChecklistState,
    aiWishState: AiWishState,
    selectedWishTone: WishTone,
    displayUnit: DisplayUnit,
    onCycleUnit: () -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (Long, Boolean) -> Unit,
    onDeleteChecklistItem: (Long) -> Unit,
    onAddJournalEntry: (String, Uri?) -> Unit,
    onDeleteJournalEntry: (Long) -> Unit,
    onSelectWishTone: (WishTone) -> Unit,
    onGenerateAiChecklist: () -> Unit,
    onAddAiChecklistItems: (List<String>) -> Unit,
    onGenerateAiWish: () -> Unit,
    onTogglePin: () -> Unit,
    onSetArchived: (Boolean) -> Unit,
    onConvertToCountUp: () -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onShareCardClick: () -> Unit,
    onInviteClick: () -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var newTaskText by remember { mutableStateOf("") }
    var confettiBurst by remember { mutableIntStateOf(0) }
    var wishCopied by remember { mutableStateOf(false) }
    var pendingTestAlert by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingTestAlert) {
                ReminderScheduler.sendTestNotification(context, entity)
                onMessage("Test milestone alert sent")
            } else {
                onSetRemindersEnabled(true)
            }
        } else {
            onMessage("Notifications permission denied — enable it in Settings for alerts")
        }
        pendingTestAlert = false
    }

    val theme = entity.parsedTheme
    val hasPhoto = !entity.photoPath.isNullOrBlank()
    val palette = remember(theme, hasPhoto) { theme.palette(hasPhoto) }
    val progress = remember(entity) { DateUtils.computeProgress(entity) }
    val diffDays = remember(entity) { DateUtils.daysDifference(entity) }
    val (valueText, unitLabel) = remember(entity, displayUnit) {
        DateUtils.formattedValueAndUnit(entity, displayUnit)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Sheet header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (entity.isCountUp) "Memory Details" else "Event Details",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!entity.isArchived) {
                            IconButton(
                                onClick = onTogglePin,
                                modifier = Modifier.testTag("detail_pin_button")
                            ) {
                                Icon(
                                    imageVector = if (entity.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (entity.isPinned) "Unpin spotlight" else "Pin to top",
                                    tint = if (entity.isPinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.testTag("detail_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit countdown",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onShareCardClick,
                            modifier = Modifier.testTag("detail_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Export story card",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("detail_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Hero themed preview card
                val heroShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .border(1.dp, palette.borderColor, heroShape)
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
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProgressRing(
                                progress = progress,
                                trackColor = palette.progressTrack,
                                fillColor = palette.progressFill,
                                strokeWidth = 3.5.dp,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Text(text = entity.emoji, fontSize = 22.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entity.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.primaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateUtils.formattedTargetDateTime(entity),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryText
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onCycleUnit)
                                .padding(vertical = 4.dp)
                                .testTag("detail_unit_cycle")
                        ) {
                            if (theme == WidgetThemeStyle.RETRO_FLIP_CLOCK && !hasPhoto) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    FlipDigitDisplay(
                                        valueText = valueText,
                                        tileWidth = 34.dp,
                                        tileHeight = 46.dp,
                                        fontSizeSp = 24f
                                    )
                                    Column(modifier = Modifier.padding(bottom = 4.dp)) {
                                        Text(
                                            text = "$unitLabel ${DateUtils.modeHeadlinePhrase(entity)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Tap to switch unit",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryText.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = valueText,
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 48.sp,
                                        lineHeight = 48.sp,
                                        letterSpacing = (-1.8).sp,
                                        color = palette.primaryText
                                    )
                                    Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = unitLabel,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.secondaryText
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.SwapVert,
                                                contentDescription = "Switch unit",
                                                tint = palette.secondaryText,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = DateUtils.modeHeadlinePhrase(entity),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.secondaryText.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (theme == WidgetThemeStyle.DOT_MATRIX && !hasPhoto) {
                            DotMatrixGrid(
                                progress = progress,
                                columns = 18,
                                rows = 3,
                                filledColor = palette.progressFill,
                                emptyColor = palette.progressTrack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                            )
                        }
                    }
                }

                // Celebration & WhatsApp Wish Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            confettiBurst += 1
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_celebration_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Celebration,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Celebrate",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            val wish = DateUtils.generateWishMessage(entity)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("DaysTo Wish", wish))
                            wishCopied = true
                            onMessage("WhatsApp wish copied to clipboard")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("copy_wish_button")
                    ) {
                        Icon(
                            imageVector = if (wishCopied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (wishCopied) "Wish Copied!" else "Copy WhatsApp Wish",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Quick Utility Row: Calendar Export + Archive / Restore
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = BackupAndCalendarHelper.buildCalendarInsertIntent(entity)
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                onMessage("No calendar app found on this device")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_add_calendar_button")
                    ) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Calendar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { onSetArchived(!entity.isArchived) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("detail_archive_button")
                    ) {
                        Icon(
                            if (entity.isArchived) Icons.Outlined.Restore else Icons.Outlined.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (entity.isArchived) "Restore" else "Archive", maxLines = 1)
                    }
                }

                // Prompt to convert finished countdown into a Count-Up memory
                if (!entity.isCountUp && !entity.repeatYearly && diffDays < 0) {
                    FilledTonalButton(
                        onClick = onConvertToCountUp,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_convert_countup_button")
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Convert to Count Up Memory")
                    }
                }

                // Smart Milestone Reminders Card
                if (!entity.isCountUp && !entity.isArchived) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Milestone Reminders",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Local alerts at 30d, 7d, 1d & event day",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = entity.remindersEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        pendingTestAlert = false
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetRemindersEnabled(checked)
                                    }
                                },
                                modifier = Modifier.testTag("detail_reminders_switch")
                            )
                        }
                        if (entity.remindersEnabled) {
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        pendingTestAlert = true
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val sent = ReminderScheduler.sendTestNotification(context, entity)
                                        onMessage(
                                            if (sent) "Test milestone alert sent"
                                            else "Enable notifications in system settings"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("detail_test_alert_button")
                            ) {
                                Text("Send Test Milestone Alert")
                            }
                        }
                    }
                }

                // Auto-highlighted Milestone Badges
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (entity.isCountUp) "Milestones Reached" else "Milestone Alerts",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val milestones = if (entity.isCountUp) listOf(1, 7, 30, 100, 365) else listOf(100, 30, 7, 1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        milestones.forEach { target ->
                            val reached = if (entity.isCountUp) {
                                diffDays >= target
                            } else {
                                diffDays <= target
                            }
                            val isNextUp = if (entity.isCountUp) {
                                !reached && milestones.firstOrNull { diffDays < it } == target
                            } else {
                                !reached && milestones.lastOrNull { diffDays > it } == target
                            }
                            val bgColor = when {
                                reached -> MaterialTheme.colorScheme.tertiary
                                isNextUp -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val fgColor = when {
                                reached -> MaterialTheme.colorScheme.onTertiary
                                isNextUp -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val borderColor = when {
                                reached -> MaterialTheme.colorScheme.tertiary
                                isNextUp -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.outline
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${target}d",
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = fgColor
                                    )
                                    Text(
                                        text = when {
                                            reached -> "Done"
                                            isNextUp -> "Next"
                                            else -> if (entity.isCountUp) "${target - abs(diffDays)}d" else "${abs(diffDays) - target}d"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                        color = fgColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Shared Countdown Link Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .clickable(onClick = onInviteClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("detail_invite_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Invite Friends to Sync",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (entity.parsedSharedFriends.isNotEmpty()) {
                            SharedAvatarCluster(friendNames = entity.parsedSharedFriends)
                        } else {
                            Text(
                                text = "Generate share code & link",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GroupAdd,
                            contentDescription = "Invite friends",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Prep Checklist Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val doneCount = checklist.count { it.isDone }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Prep Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (checklist.isNotEmpty()) {
                            Text(
                                text = "$doneCount / ${checklist.size} completed",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Add new checklist item row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTaskText,
                            onValueChange = { newTaskText = it },
                            placeholder = { Text("Add task (e.g. Buy gift, Book tickets)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newTaskText.isNotBlank()) {
                                        onAddChecklistItem(newTaskText)
                                        newTaskText = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("checklist_input")
                        )
                        Button(
                            onClick = {
                                if (newTaskText.isNotBlank()) {
                                    onAddChecklistItem(newTaskText)
                                    newTaskText = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("checklist_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add checklist item")
                        }
                    }

                    if (checklist.isEmpty()) {
                        Text(
                            text = "No prep items yet. Add small steps so nothing slips by.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        ) {
                            checklist.forEachIndexed { idx, item ->
                                val rowBg by animateColorAsState(
                                    targetValue = if (item.isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Color.Transparent,
                                    label = "task_bg"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleChecklistItem(item.id, !item.isDone)
                                        }
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                        .testTag("checklist_item_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleChecklistItem(item.id, !item.isDone)
                                        }
                                    ) {
                                        if (item.isDone) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.tertiary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Mark incomplete",
                                                    tint = MaterialTheme.colorScheme.onTertiary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Mark complete",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onDeleteChecklistItem(item.id) },
                                        modifier = Modifier.testTag("checklist_delete_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete task",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                if (idx < checklist.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                }
                            }
                        }
                    }
                }

                // AI Smart Event Ideas (Checklists & Wishes via Firebase AI Logic)
                AiAssistantSection(
                    checklistState = aiChecklistState,
                    wishState = aiWishState,
                    selectedTone = selectedWishTone,
                    onSelectTone = onSelectWishTone,
                    onGenerateChecklist = onGenerateAiChecklist,
                    onAddChecklistItems = onAddAiChecklistItems,
                    onGenerateWish = onGenerateAiWish,
                    onMessage = onMessage
                )

                // Milestone Journal & Photos Timeline
                JournalSection(
                    entries = journalEntries,
                    isCountUp = entity.isCountUp,
                    onAddEntry = onAddJournalEntry,
                    onDeleteEntry = onDeleteJournalEntry
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Full-sheet Confetti Overlay
            ConfettiOverlay(
                triggerCount = confettiBurst,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
