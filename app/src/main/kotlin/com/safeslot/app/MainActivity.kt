package com.safeslot.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.safeslot.app.data.SimpleGenerator
import com.safeslot.app.data.SlotStore
import com.safeslot.app.model.PasswordSlot
import com.safeslot.app.model.SavedEntry
import com.safeslot.app.model.SlotCategory
import com.safeslot.app.ui.SafeSlotTheme
import java.util.UUID

private enum class Screen { LOCK, HOME, EDIT, GENERATOR, BACKUP }

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        val store = SlotStore(applicationContext)
        setContent {
            var darkTheme by remember { mutableStateOf(false) }
            SafeSlotTheme(darkTheme = darkTheme) {
                SafeSlotRoot(store = store, darkTheme = darkTheme, onToggleTheme = { darkTheme = !darkTheme })
            }
        }
    }
}

@Composable
private fun SafeSlotRoot(store: SlotStore, darkTheme: Boolean, onToggleTheme: () -> Unit) {
    var screen by remember { mutableStateOf(Screen.LOCK) }
    var activePassword by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<SavedEntry>>(emptyList()) }
    var editingEntry by remember { mutableStateOf<SavedEntry?>(null) }

    fun persist(updated: List<SavedEntry>) {
        entries = updated
        if (activePassword.isNotEmpty()) {
            store.save(activePassword, updated)
        }
    }

    when (screen) {
        Screen.LOCK -> LockScreen(
            hasExisting = store.hasPassword(),
            onCreate = { pw ->
                activePassword = pw
                entries = emptyList()
                store.setupAndSave(pw, entries)
                screen = Screen.HOME
            },
            onUnlock = { pw ->
                val loaded = store.load(pw)
                if (loaded != null) {
                    activePassword = pw
                    entries = loaded
                    screen = Screen.HOME
                    true
                } else false
            }
        )
        Screen.HOME -> HomeScreen(
            entries = entries,
            onToggleTheme = onToggleTheme,
            onLock = {
                activePassword = ""
                entries = emptyList()
                screen = Screen.LOCK
            },
            onOpenGenerator = { screen = Screen.GENERATOR },
            onOpenBackup = { screen = Screen.BACKUP },
            onAddNew = { category ->
                editingEntry = SavedEntry.starterFor(category)
                screen = Screen.EDIT
            },
            onEditEntry = { entry ->
                editingEntry = entry
                screen = Screen.EDIT
            },
            onToggleFavorite = { entry ->
                persist(entries.map { if (it.id == entry.id) it.copy(isFavorite = !it.isFavorite) else it })
            }
        )
        Screen.EDIT -> editingEntry?.let { current ->
            EditEntryScreen(
                initial = current,
                onBack = { screen = Screen.HOME },
                onSave = { saved ->
                    val exists = entries.any { it.id == saved.id }
                    val updated = if (exists) entries.map { if (it.id == saved.id) saved else it }
                    else listOf(saved) + entries
                    persist(updated)
                    screen = Screen.HOME
                },
                onDelete = { id ->
                    persist(entries.filterNot { it.id == id })
                    screen = Screen.HOME
                }
            )
        }
        Screen.GENERATOR -> GeneratorScreen(onBack = { screen = Screen.HOME })
        Screen.BACKUP -> BackupScreen(
            store = store,
            entries = entries,
            onRestored = { restored ->
                persist(restored)
                screen = Screen.HOME
            },
            onBack = { screen = Screen.HOME }
        )
    }
}

@Composable
private fun LockScreen(
    hasExisting: Boolean,
    onCreate: (String) -> Unit,
    onUnlock: (String) -> Boolean
) {
    var pw by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("SafeSlot", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                if (hasExisting) "Enter your password to open your saved slots"
                else "Pick a simple password to lock all your saved items",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = pw,
                onValueChange = { pw = it; error = null },
                label = { Text(if (hasExisting) "Your Password" else "Create Password (min 4 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (!hasExisting) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    if (hasExisting) {
                        if (!onUnlock(pw)) error = "Wrong password. Please try again."
                    } else {
                        when {
                            pw.length < 4 -> error = "Use at least 4 characters."
                            pw != confirm -> error = "Passwords do not match."
                            else -> onCreate(pw)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (hasExisting) "Unlock" else "Start Saving Passwords")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    entries: List<SavedEntry>,
    onToggleTheme: () -> Unit,
    onLock: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenBackup: () -> Unit,
    onAddNew: (SlotCategory) -> Unit,
    onEditEntry: (SavedEntry) -> Unit,
    onToggleFavorite: (SavedEntry) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<SlotCategory?>(null) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    val filtered = entries.filter { item ->
        val matchesText = search.isBlank() ||
            item.name.contains(search, true) ||
            item.slots.any { it.label.contains(search, true) || it.value.contains(search, true) }
        val matchesCat = selectedCat == null || item.category == selectedCat
        matchesText && matchesCat
    }.sortedByDescending { it.isFavorite }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SafeSlot (${entries.size})") },
                actions = {
                    IconButton(onClick = onOpenGenerator) { Icon(Icons.Default.Password, contentDescription = "Generator") }
                    IconButton(onClick = onOpenBackup) { Icon(Icons.Default.Save, contentDescription = "Backup") }
                    IconButton(onClick = onToggleTheme) { Icon(Icons.Default.DarkMode, contentDescription = "Theme") }
                    IconButton(onClick = onLock) { Icon(Icons.Default.Lock, contentDescription = "Lock") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCategoryPicker = !showCategoryPicker }) {
                Icon(Icons.Default.Add, contentDescription = "Add New")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search any app, bank, Wi-Fi, or slot...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (showCategoryPicker) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Choose a slot template:", style = MaterialTheme.typography.titleSmall)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SlotCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = false,
                                    onClick = { showCategoryPicker = false; onAddNew(cat) },
                                    label = { Text(cat.title) }
                                )
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCat == null, onClick = { selectedCat = null }, label = { Text("All") })
                SlotCategory.entries.forEach { cat ->
                    FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat.title) })
                }
            }
            if (filtered.isEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No saved items yet", style = MaterialTheme.typography.titleMedium)
                    Text("Tap + to pick a slot template and save anything.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        Card(modifier = Modifier.fillMaxWidth().clickable { onEditEntry(item) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name.ifBlank { item.category.title }, style = MaterialTheme.typography.titleMedium)
                                    Text("${item.category.title} • ${item.slots.size} slots", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { onToggleFavorite(item) }) {
                                    Icon(if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "Favorite")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditEntryScreen(
    initial: SavedEntry,
    onBack: () -> Unit,
    onSave: (SavedEntry) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial.name) }
    val slots = remember { mutableStateListOf<PasswordSlot>().apply { addAll(initial.slots) } }
    var newSlotLabel by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(initial.category.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { onDelete(initial.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Item Name (e.g. Instagram, SBI Bank, Home Wi-Fi)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            slots.forEachIndexed { index, slot ->
                var reveal by remember(slot.id) { mutableStateOf(!slot.isSecret) }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(slot.label, style = MaterialTheme.typography.labelLarge)
                            Row {
                                if (slot.isSecret) {
                                    IconButton(onClick = { reveal = !reveal }) {
                                        Icon(if (reveal) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Show/Hide")
                                    }
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(slot.label, slot.value))
                                    Toast.makeText(context, "${slot.label} copied", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                                }
                                IconButton(onClick = { slots.removeAt(index) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove slot")
                                }
                            }
                        }
                        OutlinedTextField(
                            value = slot.value,
                            onValueChange = { slots[index] = slot.copy(value = it) },
                            visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Add ANY custom slot flexibly
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newSlotLabel,
                    onValueChange = { newSlotLabel = it },
                    label = { Text("New slot name (e.g. Recovery Email)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedButton(
                    onClick = {
                        if (newSlotLabel.isNotBlank()) {
                            slots.add(PasswordSlot(id = UUID.randomUUID().toString(), label = newSlotLabel.trim(), isSecret = true))
                            newSlotLabel = ""
                        }
                    }
                ) { Text("+ Add") }
            }

            Button(
                onClick = {
                    onSave(initial.copy(name = name.trim().ifBlank { initial.category.title }, slots = slots.toList(), updatedAtMillis = System.currentTimeMillis()))
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save All Slots")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneratorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var length by remember { mutableStateOf(14f) }
    var symbols by remember { mutableStateOf(true) }
    var value by remember { mutableStateOf(SimpleGenerator.generate(14, true)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Password Generator") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(value, modifier = Modifier.padding(16.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleLarge)
            }
            Text("Length: ${length.toInt()}")
            Slider(value = length, onValueChange = { length = it; value = SimpleGenerator.generate(it.toInt(), symbols) }, valueRange = 6f..32f)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Include symbols (!@#$%)")
                Switch(checked = symbols, onCheckedChange = { symbols = it; value = SimpleGenerator.generate(length.toInt(), it) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { value = SimpleGenerator.generate(length.toInt(), symbols) }, modifier = Modifier.weight(1f)) { Text("New Password") }
                OutlinedButton(onClick = { value = SimpleGenerator.generatePin(6) }, modifier = Modifier.weight(1f)) { Text("6-Digit PIN") }
            }
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Generated Password", value))
                    Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Copy") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupScreen(
    store: SlotStore,
    entries: List<SavedEntry>,
    onRestored: (List<SavedEntry>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var backupPw by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && backupPw.length >= 4) {
            val bytes = store.exportBackup(entries, backupPw)
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            message = "Backup saved!"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && backupPw.length >= 4) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            val loaded = bytes?.let { store.importBackup(it, backupPw) }
            if (loaded != null) onRestored(loaded) else message = "Wrong password or invalid backup file."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Save a copy of all your slots or restore them on a new phone.")
            OutlinedTextField(
                value = backupPw,
                onValueChange = { backupPw = it },
                label = { Text("Backup Password (min 4 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Button(
                onClick = { exportLauncher.launch("safeslot-backup.ssbkp") },
                enabled = backupPw.length >= 4,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Backup File") }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                enabled = backupPw.length >= 4,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Restore From Backup") }
            message?.let { TextButton(onClick = { message = null }) { Text(it) } }
        }
    }
}
