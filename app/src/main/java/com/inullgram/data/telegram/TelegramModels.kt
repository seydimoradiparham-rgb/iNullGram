package com.inullgram.data.telegram

data class TelegramUser(
    val id: Long,
    val firstName: String,
    val lastName: String = "",
    val username: String? = null,
    val phoneNumber: String? = null
)

data class TelegramChat(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val lastMessageDate: Long,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false
)

data class TelegramMessage(
    val id: Long,
    val chatId: Long,
    val text: String,
    val date: Long,
    val isOutgoing: Boolean,
    val isRead: Boolean = false
)

sealed interface TelegramAuthState {
    data object NotInitialized : TelegramAuthState
    data object WaitingForPhoneNumber : TelegramAuthState
    data class WaitingForCode(val phoneNumber: String) : TelegramAuthState
    data class WaitingForPassword(val hint: String) : TelegramAuthState
    data object Ready : TelegramAuthState
    data class Error(val message: String) : TelegramAuthState
}
