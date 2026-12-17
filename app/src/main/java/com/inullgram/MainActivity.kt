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
    Chat("Telegram", "Login code: 48291", "20:58", initials = "T", tint = Color(0xFF299BD6)),
    Chat("Design Team", "Mina: The new mockup is ready", "20:42", 3, "DT", Color(0xFF8B78D6)),
    Chat("Alex Morgan", "Sent a photo", "19:31", initials = "A", tint = Color(0xFFE49A70)),
    Chat("iNullGram Updates", "Welcome to the first build!", "18:12", 1, "iN", Color(0xFF4DAA91)),
    Chat("Family", "See you tomorrow ❤️", "Yesterday", initials = "F", tint = Color(0xFFCE7898))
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
                targetState = selectedChat,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen"
            ) { chat ->
                if (chat != null) {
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
                            }
                        },
                        onChat = { selectedChat = it }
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
    onChat: (Chat) -> Unit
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
            AppTab.SETTINGS -> SettingsScreen(Modifier.padding(padding), themeChoice, onTheme)
            AppTab.CONTACTS -> PlaceholderScreen(Modifier.padding(padding), "Contacts", Icons.Default.People)
            AppTab.CALLS -> PlaceholderScreen(Modifier.padding(padding), "Calls", Icons.Default.Call)
        }
    }
}

@Composable
private fun ChatsScreen(modifier: Modifier = Modifier, onChat: (Chat) -> Unit) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Edit", color = MaterialTheme.colorScheme.primary, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Text("Chats", fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
            Text("Search", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text("All Chats", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("Archived", color = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
        LazyColumn {
            items(demoChats) { chat ->
                ChatRow(chat, onClick = { onChat(chat) })
                HorizontalDivider(
                    Modifier.padding(start = 82.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .35f)
                )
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

@Composable
private fun ConversationScreen(chat: Chat, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹  Chats", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(chat.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("last seen recently", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Call, null, tint = MaterialTheme.colorScheme.primary)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("Your messages will appear here", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.AttachFile, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = "", onValueChange = {}, placeholder = { Text("Message") },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp),
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.Mic, null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SettingsScreen(modifier: Modifier = Modifier, choice: ThemeChoice, onChoice: (ThemeChoice) -> Unit) {
    Column(modifier.fillMaxSize()) {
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
            Text("iNullGram", fontWeight = FontWeight.SemiBold)
            Text("Version 0.1.0 · UI prototype", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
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
