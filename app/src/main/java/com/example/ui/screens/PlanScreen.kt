package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.GiftReminder
import com.example.data.GroupContribution
import com.example.data.GroupGift
import com.example.data.RecipientProfile
import com.example.data.formatMoney
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ProcessStepHeader
import com.example.ui.components.shareText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlanScreen(
    currency: String,
    reminders: List<GiftReminder>,
    groups: List<GroupGift>,
    recipients: List<RecipientProfile>,
    selectedGroupContributions: List<GroupContribution>,
    prefillGroupGiftTitle: String,
    prefillGroupUrl: String,
    onClearGroupPrefill: () -> Unit,
    onSaveReminder: (title: String, recipient: String, occasion: String, dateMillis: Long, budget: Double, notes: String, notifyDays: Int, onSaved: (String) -> Unit) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onCreateGroup: (title: String, recipient: String, occasion: String, giftTitle: String, giftUrl: String, target: Double, dateMillis: Long?) -> Unit,
    onContributeGroup: (GroupGift, Double, String) -> Unit,
    onMarkGroupPurchased: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onLoadContributions: (String) -> Unit,
    onSaveRecipient: (name: String, rel: String, interests: String, avoids: String, min: Double, max: Double, note: String) -> Unit,
    onDeleteRecipient: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddReminder by remember { mutableStateOf(false) }
    var showAddGroup by remember { mutableStateOf(false) }
    var showAddRecipient by remember { mutableStateOf(false) }
    var contributingGroup by remember { mutableStateOf<GroupGift?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onNotify("Reminder notifications enabled!")
        else onNotify("Notifications permission denied. In-app reminders remain active.")
    }

    LaunchedEffect(prefillGroupGiftTitle) {
        if (prefillGroupGiftTitle.isNotBlank()) {
            activeTab = 1
            showAddGroup = true
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gifting Plan", style = MaterialTheme.typography.headlineMedium)
            Text("Reminders, shared group gifts & recipient profiles.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ProcessStepHeader(
                steps = listOf("Remind", "Group Gift", "People"),
                activeStep = activeTab
            )
        }

        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Reminders (${reminders.size})") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Groups (${groups.size})") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("People (${recipients.size})") })
        }

        when (activeTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddReminder = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("add_reminder_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Reminder")
                        }
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderNotificationHelper.showNotification(
                                        context,
                                        999,
                                        "GIFTY Reminder Ready",
                                        "You'll receive timely alerts before upcoming birthdays and occasions."
                                    )
                                    onNotify("Test alert sent!")
                                }
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = "Test notification", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (reminders.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Event,
                            title = "No reminders yet",
                            subtitle = "Never miss a birthday, anniversary, or thank-you moment."
                        )
                    }
                } else {
                    items(reminders, key = { it.id }) { rem ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rem.completed,
                                    onCheckedChange = { onToggleReminder(rem.id, it) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rem.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (rem.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${rem.recipientName} · ${rem.occasion} · ${dateFormatter.format(Date(rem.dateEpochMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Alert ${rem.notifyDaysBefore}d before · Budget ${formatMoney(rem.budget, rem.currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = { showAddGroup = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("create_group_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start Group Gift Pool")
                    }
                }
                if (groups.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Group,
                            title = "No group gifts yet",
                            subtitle = "Pool funds with friends & track contributions in real time."
                        )
                    }
                } else {
                    items(groups, key = { it.id }) { group ->
                        val progress = (group.collectedAmount / group.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(group.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                                        Text(group.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${group.giftTitle} for ${group.recipientName} · Code ${group.shareCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        shareText(
                                            context,
                                            group.title,
                                            "Join our GIFTY group gift \"${group.title}\" for ${group.recipientName}!\nTarget: ${formatMoney(group.targetAmount, group.currency)}\nShare Code: ${group.shareCode}"
                                        )
                                    }) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share group code")
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(100.dp)),
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${formatMoney(group.collectedAmount, group.currency)} raised", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("Goal ${formatMoney(group.targetAmount, group.currency)}", style = MaterialTheme.typography.labelMedium)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (group.status != "purchased") {
                                        Button(
                                            onClick = {
                                                onLoadContributions(group.id)
                                                contributingGroup = group
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Contribute")
                                        }
                                        OutlinedButton(
                                            onClick = { onMarkGroupPurchased(group.id) },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Mark purchased", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    IconButton(onClick = { onDeleteGroup(group.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete group", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = { showAddRecipient = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_recipient_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Recipient Profile")
                    }
                }
                if (recipients.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Person,
                            title = "No recipient profiles yet",
                            subtitle = "Save interests & budgets for loved ones to personalize every AI search."
                        )
                    }
                } else {
                    items(recipients, key = { it.id }) { rec ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("${rec.name} · ${rec.relationship}", style = MaterialTheme.typography.titleSmall)
                                    Text("Loves: ${rec.interests}", style = MaterialTheme.typography.bodySmall)
                                    if (rec.avoids.isNotBlank()) {
                                        Text("Avoid: ${rec.avoids}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                    }
                                    Text(
                                        "Budget ${formatMoney(rec.budgetMin, currency)} – ${formatMoney(rec.budgetMax, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { onDeleteRecipient(rec.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete recipient", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddReminder) {
        AddReminderDialog(
            currency = currency,
            onDismiss = { showAddReminder = false },
            onSave = { title, rec, occ, daysAhead, budget, notes, notifyDays ->
                val dateMillis = System.currentTimeMillis() + daysAhead * 86_400_000L
                onSaveReminder(title, rec, occ, dateMillis, budget, notes, notifyDays) { remId ->
                    val trigger = dateMillis - notifyDays * 86_400_000L
                    ReminderNotificationHelper.scheduleReminderAlarm(
                        context = context,
                        reminderId = remId,
                        title = "Upcoming: $title",
                        body = "$rec's $occ is in $notifyDays day(s)!",
                        triggerAtMillis = trigger
                    )
                }
                showAddReminder = false
            }
        )
    }

    if (showAddGroup) {
        AddGroupDialog(
            currency = currency,
            initialGiftTitle = prefillGroupGiftTitle,
            initialGiftUrl = prefillGroupUrl,
            onDismiss = {
                showAddGroup = false
                onClearGroupPrefill()
            },
            onCreate = { title, rec, occ, giftTitle, giftUrl, target ->
                onCreateGroup(title, rec, occ, giftTitle, giftUrl, target, null)
                showAddGroup = false
                onClearGroupPrefill()
            }
        )
    }

    if (showAddRecipient) {
        AddRecipientDialog(
            currency = currency,
            onDismiss = { showAddRecipient = false },
            onSave = { name, rel, interests, avoids, min, max, note ->
                onSaveRecipient(name, rel, interests, avoids, min, max, note)
                showAddRecipient = false
            }
        )
    }

    contributingGroup?.let { group ->
        ContributeGroupDialog(
            group = group,
            contributions = selectedGroupContributions,
            onDismiss = { contributingGroup = null },
            onSubmit = { amount, message ->
                onContributeGroup(group, amount, message)
                contributingGroup = null
            }
        )
    }
}

@Composable
private fun AddReminderDialog(
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Double, String, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var occasion by remember { mutableStateOf("Birthday") }
    var daysAhead by remember { mutableIntStateOf(7) }
    var budget by remember { mutableStateOf("60") }
    var notifyDays by remember { mutableIntStateOf(2) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Gift Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(recipient, { recipient = it }, label = { Text("Recipient") }, singleLine = true)
                OutlinedTextField(occasion, { occasion = it }, label = { Text("Occasion") }, singleLine = true)
                Text("In how many days?", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 7, 14, 30).forEach { d ->
                        FilterChip(selected = daysAhead == d, onClick = { daysAhead = d }, label = { Text("${d}d") })
                    }
                }
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Budget ($currency)") },
                    singleLine = true
                )
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, maxLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    title.ifBlank { "${recipient.ifBlank { "Friend" }}'s $occasion" },
                    recipient.ifBlank { "Friend" },
                    occasion.ifBlank { "Special Day" },
                    daysAhead,
                    budget.toDoubleOrNull() ?: 50.0,
                    notes,
                    notifyDays.coerceAtMost(daysAhead)
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddGroupDialog(
    currency: String,
    initialGiftTitle: String,
    initialGiftUrl: String,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, Double) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var occasion by remember { mutableStateOf("Birthday") }
    var giftTitle by remember { mutableStateOf(initialGiftTitle) }
    var giftUrl by remember { mutableStateOf(initialGiftUrl) }
    var target by remember { mutableStateOf("150") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Group Gift") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Campaign title") }, singleLine = true)
                OutlinedTextField(recipient, { recipient = it }, label = { Text("Recipient") }, singleLine = true)
                OutlinedTextField(occasion, { occasion = it }, label = { Text("Occasion") }, singleLine = true)
                OutlinedTextField(giftTitle, { giftTitle = it }, label = { Text("Gift item") }, singleLine = true)
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Target goal ($currency)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onCreate(
                    title.ifBlank { "${recipient.ifBlank { "Team" }}'s Group Gift" },
                    recipient.ifBlank { "Friend" },
                    occasion.ifBlank { "Celebration" },
                    giftTitle.ifBlank { "Shared Gift" },
                    giftUrl,
                    target.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0
                )
            }) { Text("Create Pool") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddRecipientDialog(
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Sister") }
    var interests by remember { mutableStateOf("") }
    var avoids by remember { mutableStateOf("") }
    var budgetMin by remember { mutableStateOf("30") }
    var budgetMax by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recipient Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(relationship, { relationship = it }, label = { Text("Relationship") }, singleLine = true)
                OutlinedTextField(interests, { interests = it }, label = { Text("Interests / likes") }, maxLines = 2)
                OutlinedTextField(avoids, { avoids = it }, label = { Text("Avoids / allergies") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        budgetMin, { budgetMin = it.filter { c -> c.isDigit() } },
                        label = { Text("Min $currency") }, singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        budgetMax, { budgetMax = it.filter { c -> c.isDigit() } },
                        label = { Text("Max $currency") }, singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val minV = budgetMin.toDoubleOrNull() ?: 25.0
                val maxV = (budgetMax.toDoubleOrNull() ?: 100.0).coerceAtLeast(minV)
                onSave(name.ifBlank { "Friend" }, relationship.ifBlank { "Friend" }, interests, avoids, minV, maxV, "")
            }) { Text("Save Profile") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ContributeGroupDialog(
    group: GroupGift,
    contributions: List<GroupContribution>,
    onDismiss: () -> Unit,
    onSubmit: (Double, String) -> Unit,
) {
    var amount by remember { mutableStateOf("25") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contribute to ${group.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${formatMoney(group.collectedAmount, group.currency)} of ${formatMoney(group.targetAmount, group.currency)} raised",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (${group.currency})") },
                    singleLine = true
                )
                OutlinedTextField(note, { note = it }, label = { Text("Message (optional)") }, singleLine = true)
                if (contributions.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Recent contributions:", style = MaterialTheme.typography.labelMedium)
                    contributions.take(4).forEach { c ->
                        Text(
                            "• ${c.contributorName}: ${formatMoney(c.amount, group.currency)}${if (c.message.isNotBlank()) " — \"${c.message}\"" else ""}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val valAmt = amount.toDoubleOrNull() ?: 0.0
                if (valAmt > 0.0) onSubmit(valAmt, note)
            }) { Text("Chip In") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
