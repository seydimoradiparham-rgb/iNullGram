package com.inullgram

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class AppTab(val label: String) {
    CHATS("Chats"), CONTACTS("Contacts"), CALLS("Calls"), SETTINGS("Settings")
}
private enum class ThemeChoice { SYSTEM, LIGHT, DARK }

private data class Chat(
    val name: String, val message: String, val time: String,
    val unread: Int = 0, val initials: String, val tint: Color
)

private val demoChats = listOf(
    Chat("Saved Messages", "Your personal cloud storage", "21:04", initials = "↗", tint = Color(0xFF4C9CE8)),
    Chat("Telegram", "Telegram service preview", "20:58", initials = "T", tint = Color(0xFF299BD6)),
    Chat("Design Team", "Mina: The new mockup is ready", "20:42", 3, "DT", Color(0xFF8B78D6)),
    Chat("Alex Morgan", "Sent a photo", "19:31", initials = "A", tint = Color(0xFFE49A70)),
    Chat("iNullGram Updates", "Welcome to the first build!", "18:12", 1, "iN", Color(0xFF4DAA91)),
    Chat("Family", "See you tomorrow ❤️", "Yesterday", initials = "F", tint = Color(0xFFCE7898))
)

private val demoArchivedChats = listOf(
    Chat("Weekend Plans", "You: Let's catch up soon", "Monday", initials = "W", tint = Color(0xFF8D9AA8)),
    Chat("Old Design Group", "This chat is archived", "Nov 12", initials = "OD", tint = Color(0xFF9A86C8))
)

private val Blue = Color(0xFF248BDA)
private val Context.dataStore by preferencesDataStore(name = "inullgram_settings")
private val themeKey = stringPreferencesKey("theme")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { INullGramApp() }
    }
}

@Composable
private fun INullGramApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedTheme by context.dataStore.data.map { it[themeKey] ?: "system" }.collectAsState(initial = "system")
    val choice = when (savedTheme) {
        "light" -> ThemeChoice.LIGHT
        "dark" -> ThemeChoice.DARK
        else -> ThemeChoice.SYSTEM
    }
    var tab by remember { mutableStateOf(AppTab.CHATS) }
    var selectedChat by remember { mutableStateOf<Chat?>(null) }
    var showTelegramLogin by remember { mutableStateOf(false) }
    val dark = when (choice) {
        ThemeChoice.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    val colors = if (dark) darkColorScheme(
        primary = Color(0xFF62B5F6), background = Color(0xFF000000),
        surface = Color(0xFF1C1C1E), surfaceVariant = Color(0xFF2C2C2E)
    ) else lightColorScheme(
        primary = Blue, background = Color(0xFFF7F7F9),
        surface = Color.White, surfaceVariant = Color(0xFFF0F0F3)
    )

    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = selectedChat to showTelegramLogin,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen"
            ) { screen ->
                val (chat, login) = screen
                if (login) {
                    TelegramLoginScreen(onBack = { showTelegramLogin = false })
                } else if (chat != null) {
                    ConversationScreen(chat = chat, onBack = { selectedChat = null })
                } else {
                    MainShell(
                        tab = tab,
                        onTab = { tab = it },
                        themeChoice = choice,
                        onTheme = { selected ->
                            scope.launch {
                                context.dataStore.edit { preferences ->
                                    preferences[themeKey] = selected.name.lowercase()
                                }
                                context.getSharedPreferences("inull_keyboard", Context.MODE_PRIVATE)
                                    .edit().putString("keyboard_theme", selected.name.lowercase()).apply()
                            }
                        },
                        onChat = { selectedChat = it },
                        onTelegramLogin = { showTelegramLogin = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainShell(
    tab: AppTab, onTab: (AppTab) -> Unit,
    themeChoice: ThemeChoice, onTheme: (ThemeChoice) -> Unit,
    onChat: (Chat) -> Unit,
    onTelegramLogin: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { item ->
                    val icon = when (item) {
                        AppTab.CHATS -> Icons.Default.ChatBubble
                        AppTab.CONTACTS -> Icons.Default.People
                        AppTab.CALLS -> Icons.Default.Call
                        AppTab.SETTINGS -> Icons.Default.Settings
                    }
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { onTab(item) },
                        icon = { Icon(icon, contentDescription = item.label) },
                        label = { Text(item.label, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            AppTab.CHATS -> ChatsScreen(Modifier.padding(padding), onChat)
            AppTab.SETTINGS -> SettingsScreen(Modifier.padding(padding), themeChoice, onTheme, onTelegramLogin)
            AppTab.CONTACTS -> ContactsScreen(Modifier.padding(padding), onChat)
            AppTab.CALLS -> CallsScreen(Modifier.padding(padding), onChat)
        }
    }
}

@Composable
private fun ChatsScreen(modifier: Modifier = Modifier, onChat: (Chat) -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var chatFilter by remember { mutableStateOf("All") }
    val sourceChats = if (showArchived) demoArchivedChats else demoChats
    val visibleChats = remember(searchQuery, showArchived, chatFilter) {
        val filtered = when (chatFilter) {
            "Unread" -> sourceChats.filter { it.unread > 0 }
            "Groups" -> sourceChats.filter {
                it.name.contains("team", true) || it.name.contains("family", true) || it.name.contains("group", true)
            }
            "Personal" -> sourceChats.filter {
                !(it.name.contains("team", true) || it.name.contains("family", true) || it.name.contains("group", true))
            }
            else -> sourceChats
        }
        if (searchQuery.isBlank()) filtered
        else filtered.filter { it.name.contains(searchQuery, ignoreCase = true) || it.message.contains(searchQuery, ignoreCase = true) }
    }
    Column(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 5.dp, bottom = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            INullDynamicIsland()
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Edit", color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Text(if (showArchived) "Archived Chats" else "Chats", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary)
        }
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            androidx.compose.material3.TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(
                "All Chats",
                color = if (!showArchived) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (!showArchived) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clickable { showArchived = false }
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (showArchived) "Back to Chats" else "Archived",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { showArchived = !showArchived }
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Unread", "Personal", "Groups").forEach { filter ->
                FilterChip(
                    selected = chatFilter == filter,
                    onClick = { chatFilter = filter },
                    label = { Text(filter) },
                    leadingIcon = if (chatFilter == filter) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
        LazyColumn {
            if (visibleChats.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 54.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.SearchOff,
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (showArchived) "No archived chats" else "No chats found",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (searchQuery.isBlank()) "Archived conversations will appear here."
                            else "Try another name or keyword.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(visibleChats) { chat ->
                    ChatRow(chat, onClick = { onChat(chat) })
                    HorizontalDivider(
                        Modifier.padding(start = 82.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun INullDynamicIsland() {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val islandWidth by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (expanded) 226.dp else 112.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "islandWidth"
    )
    val islandHeight by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (expanded) 66.dp else 32.dp,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy
        ),
        label = "islandHeight"
    )
    Surface(
        modifier = Modifier.width(islandWidth).height(islandHeight)
            .clip(RoundedCornerShape(24.dp))
            .clickable { expanded = !expanded },
        color = Color.Black,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 5.dp
    ) {
        if (expanded) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF43D18A)))
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("iNullGram", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Keyboard ready  ·  Android", color = Color(0xFFB8BBC2), fontSize = 9.sp)
                    Text("Tap keyboard icon to switch", color = Color(0xFF8E929B), fontSize = 8.sp)
                }
                IconButton(
                    onClick = {
                        val manager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                        manager.showInputMethodPicker()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Default.Keyboard, contentDescription = "Switch keyboard",
                        tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF43D18A)))
                Spacer(Modifier.width(7.dp))
                Text("iNullGram", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ChatRow(chat: Chat, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(54.dp).clip(CircleShape).background(chat.tint),
            contentAlignment = Alignment.Center
        ) {
            Text(chat.initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(chat.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(chat.message, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(chat.time, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (chat.unread > 0) {
                Spacer(Modifier.height(5.dp))
                Box(Modifier.clip(CircleShape).background(Blue).padding(horizontal = 7.dp, vertical = 2.dp)) {
                    Text(chat.unread.toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private data class LocalMessage(
    val id: Long,
    val text: String,
    val time: String,
    val outgoing: Boolean = true
)

private val localChatMessages = mutableStateMapOf<String, List<LocalMessage>>()

private fun readLocalMessages(context: Context, chatName: String): List<LocalMessage> {
    return try {
        val raw = context.getSharedPreferences("inull_chat_history", Context.MODE_PRIVATE)
            .getString(chatName, "[]") ?: "[]"
        val array = org.json.JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(LocalMessage(
                    id = item.optLong("id", System.currentTimeMillis() + index),
                    text = item.optString("text"),
                    time = item.optString("time"),
                    outgoing = item.optBoolean("outgoing", true)
                ))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveLocalMessages(context: Context, chatName: String, messages: List<LocalMessage>) {
    val array = org.json.JSONArray()
    messages.forEach { message ->
        array.put(org.json.JSONObject().apply {
            put("id", message.id)
            put("text", message.text)
            put("time", message.time)
            put("outgoing", message.outgoing)
        })
    }
    context.getSharedPreferences("inull_chat_history", Context.MODE_PRIVATE)
        .edit().putString(chatName, array.toString()).apply()
}

@Composable
private fun ConversationScreen(chat: Chat, onBack: () -> Unit) {
    val context = LocalContext.current
    var historyLoaded by remember(chat.name) { mutableStateOf(false) }
    var draft by remember(chat.name) { mutableStateOf("") }
    var searchOpen by remember(chat.name) { mutableStateOf(false) }
    var searchQuery by remember(chat.name) { mutableStateOf("") }
    var showProfile by remember(chat.name) { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showAttach by remember { mutableStateOf(false) }
    LaunchedEffect(chat.name) {
        if (!historyLoaded) {
            localChatMessages[chat.name] = readLocalMessages(context, chat.name)
            historyLoaded = true
        }
    }
    val messages = localChatMessages[chat.name] ?: emptyList()
    val visibleMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) messages else messages.filter {
            it.text.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹", color = MaterialTheme.colorScheme.primary, fontSize = 29.sp,
                modifier = Modifier.clickable { onBack() }.padding(horizontal = 7.dp))
            Box(Modifier.size(38.dp).clip(CircleShape).background(chat.tint),
                contentAlignment = Alignment.Center) {
                Text(chat.initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f).clickable { showProfile = true }) {
                Text(chat.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                Text("last seen recently", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { searchOpen = !searchOpen; searchQuery = "" }) {
                Icon(Icons.Default.Search, contentDescription = "Search in chat",
                    tint = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(onClick = { showMore = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More",
                        tint = MaterialTheme.colorScheme.primary)
                }
                DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                    DropdownMenuItem(
                        text = { Text("Contact info") },
                        leadingIcon = { Icon(Icons.Default.Person, null) },
                        onClick = { showMore = false; showProfile = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Clear local chat") },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, null) },
                        onClick = {
                            localChatMessages[chat.name] = emptyList()
                            saveLocalMessages(context, chat.name, emptyList())
                            showMore = false
                        }
                    )
                }
            }
        }
        if (searchOpen) {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchQuery, onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f), singleLine = true,
                    placeholder = { Text("Search messages") },
                    shape = RoundedCornerShape(18.dp)
                )
                IconButton(onClick = { searchOpen = false; searchQuery = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Close search")
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (visibleMessages.isEmpty()) {
                Column(Modifier.align(Alignment.Center).padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (searchQuery.isBlank()) Icons.Default.Forum else Icons.Default.SearchOff,
                        contentDescription = null, modifier = Modifier.size(38.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(if (searchQuery.isBlank()) "No messages yet" else "No matching messages",
                        fontWeight = FontWeight.SemiBold)
                    Text(if (searchQuery.isBlank()) "Send a message to start this local conversation."
                        else "Try another word or phrase.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 13.dp),
                    reverseLayout = true,
                    contentPadding = PaddingValues(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(visibleMessages.reversed(), key = { it.id }) { message ->
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.widthIn(max = 300.dp)
                                    .clip(RoundedCornerShape(
                                        topStart = 17.dp, topEnd = 17.dp,
                                        bottomStart = if (message.outgoing) 17.dp else 5.dp,
                                        bottomEnd = if (message.outgoing) 5.dp else 17.dp
                                    ))
                                    .background(if (message.outgoing) Color(0xFF248BDA)
                                        else MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 5.dp)
                            ) {
                                Text(message.text,
                                    color = if (message.outgoing) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp, lineHeight = 20.sp)
                                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                                    Text(message.time, fontSize = 10.sp,
                                        color = if (message.outgoing) Color.White.copy(alpha = .75f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (message.outgoing) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Default.DoneAll, contentDescription = "Local sent",
                                            modifier = Modifier.size(13.dp), tint = Color.White.copy(alpha = .8f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box {
                IconButton(onClick = { showAttach = true }) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Attachments",
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                }
                DropdownMenu(expanded = showAttach, onDismissRequest = { showAttach = false }) {
                    DropdownMenuItem(
                        text = { Text("Photo / video") }, leadingIcon = { Icon(Icons.Default.Image, null) },
                        onClick = {
                            showAttach = false
                            android.widget.Toast.makeText(context, "Media picker will be enabled in a later build.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("File") }, leadingIcon = { Icon(Icons.Default.InsertDriveFile, null) },
                        onClick = {
                            showAttach = false
                            android.widget.Toast.makeText(context, "File sharing will be enabled in a later build.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Location") }, leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                        onClick = {
                            showAttach = false
                            android.widget.Toast.makeText(context, "Location sharing is not available in this preview.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Message") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(22.dp),
                maxLines = 5,
                minLines = 1
            )
            Spacer(Modifier.width(5.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                        val updated = messages + LocalMessage(
                            id = System.currentTimeMillis(), text = draft.trim(), time = now
                        )
                        localChatMessages[chat.name] = updated
                        saveLocalMessages(context, chat.name, updated)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank()
            ) {
                Icon(if (draft.isBlank()) Icons.Default.Mic else Icons.Default.Send,
                    contentDescription = if (draft.isBlank()) "Voice message preview" else "Send",
                    tint = MaterialTheme.colorScheme.primary)
            }
        }
        Text("Local preview · Messages are stored only in this app session",
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(start = 16.dp, end = 16.dp, bottom = 5.dp),
            fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (showProfile) {
        AlertDialog(
            onDismissRequest = { showProfile = false },
            confirmButton = { TextButton(onClick = { showProfile = false }) { Text("Done") } },
            icon = {
                Box(Modifier.size(64.dp).clip(CircleShape).background(chat.tint),
                    contentAlignment = Alignment.Center) {
                    Text(chat.initials, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
            },
            title = { Text(chat.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("last seen recently", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    Text("Chat details", fontWeight = FontWeight.SemiBold)
                    Text("This is a local contact preview. Telegram profile data is not connected.",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier, choice: ThemeChoice, onChoice: (ThemeChoice) -> Unit, onTelegramLogin: () -> Unit) {
    val context = LocalContext.current
    val keyboardPrefs = remember { context.getSharedPreferences("inull_keyboard", Context.MODE_PRIVATE) }
    var hapticsEnabled by remember { mutableStateOf(keyboardPrefs.getBoolean("haptics_enabled", true)) }
    var persianLayout by remember { mutableStateOf(keyboardPrefs.getBoolean("persian_layout", false)) }
    var keyboardTestText by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            "Settings", Modifier.fillMaxWidth().statusBarsPadding().padding(18.dp),
            fontSize = 22.sp, fontWeight = FontWeight.Bold
        )
        Column(
            Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface).padding(16.dp)
        ) {
            Text("Appearance", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Spacer(Modifier.height(12.dp))
            Text("Theme", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            ThemeChoice.entries.forEach { option ->
                Row(
                    Modifier.fillMaxWidth().clickable { onChoice(option) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when (option) {
                            ThemeChoice.SYSTEM -> "System"
                            ThemeChoice.LIGHT -> "Light"
                            ThemeChoice.DARK -> "Dark"
                        },
                        Modifier.weight(1f), fontSize = 16.sp
                    )
                    RadioButton(selected = choice == option, onClick = { onChoice(option) })
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface).padding(16.dp)
        ) {
            Text("Telegram Account", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text("Connect your Telegram account when the official TDLib runtime is added.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onTelegramLogin, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Telegram sign in")
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface).padding(16.dp)
        ) {
            Text("Keyboard", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            val inputManager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            val keyboardEnabled = inputManager.enabledInputMethodList.any { it.packageName == context.packageName }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (keyboardEnabled) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (keyboardEnabled) Color(0xFF35A76B) else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (keyboardEnabled) "iNull Keyboard is enabled" else "iNull Keyboard is not enabled yet",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(
                            if (keyboardEnabled) "You can select it from the keyboard switcher."
                            else "Enable it in Android settings, then return here.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (keyboardEnabled) "READY" else "SETUP",
                        color = if (keyboardEnabled) Color(0xFF35A76B) else MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.height(6.dp))
            Text("Use the dedicated English and Persian iNull Keyboard layouts.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Key vibration", fontWeight = FontWeight.Medium)
                    Text("Haptic feedback when typing", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = hapticsEnabled,
                    onCheckedChange = {
                        hapticsEnabled = it
                        keyboardPrefs.edit().putBoolean("haptics_enabled", it).apply()
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("Keyboard language", fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        persianLayout = false
                        keyboardPrefs.edit().putBoolean("persian_layout", false).apply()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = persianLayout
                ) { Text("English") }
                Button(
                    onClick = {
                        persianLayout = true
                        keyboardPrefs.edit().putBoolean("persian_layout", true).apply()
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !persianLayout
                ) { Text("فارسی") }
            }
            Spacer(Modifier.height(14.dp))
            Text("Try your keyboard", fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = keyboardTestText,
                onValueChange = { keyboardTestText = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Type something here…") },
                minLines = 2,
                maxLines = 4,
                trailingIcon = {
                    IconButton(onClick = { keyboardTestText = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear test text")
                    }
                }
            )
            Text("Use this field to check language switching, suggestions and punctuation.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Tip: hold the globe key to open Android keyboard selection. Use the ‹ and › controls to move the cursor.",
                fontSize = 12.sp, lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Tune, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Enable iNull Keyboard")
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val manager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                manager.showInputMethodPicker()
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Keyboard, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Choose keyboard")
            }
            Spacer(Modifier.height(18.dp))
            Text("iNullGram", fontWeight = FontWeight.SemiBold)
            Text("Version 0.1.0 · UI prototype", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
    }
}


private data class Contact(val name: String, val status: String, val initials: String, val tint: Color)
private val demoContacts = listOf(
    Contact("Alex Morgan", "last seen recently", "A", Color(0xFFE49A70)),
    Contact("Mina Rahimi", "online", "M", Color(0xFF8B78D6)),
    Contact("Daniel Kim", "last seen today", "D", Color(0xFF4DAA91)),
    Contact("Sara Wilson", "last seen this week", "S", Color(0xFFCE7898)),
    Contact("Design Team", "3 members", "DT", Color(0xFF4C9CE8))
)

@Composable
private fun ContactsScreen(modifier: Modifier = Modifier, onChat: (Chat) -> Unit) {
    var query by remember { mutableStateOf("") }
    val contacts = remember(query) { demoContacts.filter { it.name.contains(query, ignoreCase = true) } }
    Column(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text("Contacts", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Sample contacts · Telegram not connected", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            TextField(value = query, onValueChange = { query = it }, placeholder = { Text("Search contacts") },
                singleLine = true, modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PersonAdd, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text("Invite Friends", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
        HorizontalDivider()
        LazyColumn {
            items(contacts) { person ->
                Row(Modifier.fillMaxWidth().clickable {
                    onChat(
                        Chat(
                            name = person.name,
                            message = person.status,
                            time = "",
                            initials = person.initials,
                            tint = person.tint
                        )
                    )
                }.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(person.tint),
                        contentAlignment = Alignment.Center) {
                        Text(person.initials, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(person.name, fontWeight = FontWeight.SemiBold)
                        Text(person.status, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(Modifier.padding(start = 76.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f))
            }
        }
    }
}

@Composable
private fun CallsScreen(modifier: Modifier = Modifier, onChat: (Chat) -> Unit) {
    Column(modifier.fillMaxSize()) {
        Text("Calls", Modifier.fillMaxWidth().statusBarsPadding().padding(18.dp),
            fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Create Call Link", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Text("Share a link to start a voice chat", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider()
        Text("Recent", Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        val recent = listOf(
            Contact("Mina Rahimi", "Today, 18:42 · Incoming", "M", Color(0xFF8B78D6)),
            Contact("Alex Morgan", "Yesterday · Outgoing", "A", Color(0xFFE49A70)),
            Contact("Daniel Kim", "Monday · Missed", "D", Color(0xFF4DAA91))
        )
        LazyColumn {
            items(recent) { person ->
                Row(Modifier.fillMaxWidth().clickable {
                    onChat(
                        Chat(
                            name = person.name,
                            message = person.status,
                            time = "",
                            initials = person.initials,
                            tint = person.tint
                        )
                    )
                }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(person.tint),
                        contentAlignment = Alignment.Center) {
                        Text(person.initials, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(person.name, fontWeight = FontWeight.SemiBold)
                        Text(person.status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.Call, null, tint = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(Modifier.padding(start = 76.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f))
            }
        }
        Spacer(Modifier.weight(1f))
        Text("Call history is a local preview until Telegram services are connected.",
            Modifier.fillMaxWidth().padding(16.dp), fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PlaceholderScreen(modifier: Modifier, title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("Coming in a later build", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


@Composable
private fun TelegramLoginScreen(onBack: () -> Unit) {
    var phone by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹  Settings", color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onBack))
            Spacer(Modifier.weight(1f))
            Text("Telegram", fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(52.dp))
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(Color(0xFF248BDA)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Send, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Sign in to Telegram", fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Enter your phone number to connect your Telegram account to iNullGram.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
            Spacer(Modifier.height(28.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Phone number") },
                placeholder = { Text("+1 234 567 890") },
                singleLine = true
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { },
                enabled = false,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Continue")
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Sign-in is a preview only. The official TDLib Android library and its native files are not included yet, so no phone number or verification code is sent.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
