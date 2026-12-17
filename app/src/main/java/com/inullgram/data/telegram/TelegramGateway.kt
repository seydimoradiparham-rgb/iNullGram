package com.inullgram.data.telegram

import kotlinx.coroutines.flow.Flow

/**
 * Boundary between the Compose UI and the Telegram client implementation.
 * The production implementation will be backed by the official TDLib JNI library.
 */
interface TelegramGateway {
    val authState: Flow<TelegramAuthState>
    val currentUser: Flow<TelegramUser?>

    fun observeChats(): Flow<List<TelegramChat>>
    fun observeMessages(chatId: Long): Flow<List<TelegramMessage>>

    suspend fun initialize(databaseDirectory: String, encryptionKey: ByteArray)
    suspend fun setPhoneNumber(phoneNumber: String)
    suspend fun checkAuthenticationCode(code: String)
    suspend fun checkAuthenticationPassword(password: String)
    suspend fun sendTextMessage(chatId: Long, text: String)
    suspend fun close()
}

/**
 * Safe placeholder used until TDLib's generated Java API and native binaries
 * are packaged for the supported Android ABIs.
 */
class UnavailableTelegramGateway : TelegramGateway {
    override val authState: Flow<TelegramAuthState>
        get() = kotlinx.coroutines.flow.flowOf(TelegramAuthState.NotInitialized)
    override val currentUser: Flow<TelegramUser?>
        get() = kotlinx.coroutines.flow.flowOf(null)

    override fun observeChats(): Flow<List<TelegramChat>> =
        kotlinx.coroutines.flow.flowOf(emptyList())

    override fun observeMessages(chatId: Long): Flow<List<TelegramMessage>> =
        kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun initialize(databaseDirectory: String, encryptionKey: ByteArray) {
        throw UnsupportedOperationException("TDLib native runtime is not packaged yet")
    }

    override suspend fun setPhoneNumber(phoneNumber: String) {
        throw UnsupportedOperationException("TDLib native runtime is not packaged yet")
    }

    override suspend fun checkAuthenticationCode(code: String) {
        throw UnsupportedOperationException("TDLib native runtime is not packaged yet")
    }

    override suspend fun checkAuthenticationPassword(password: String) {
        throw UnsupportedOperationException("TDLib native runtime is not packaged yet")
    }

    override suspend fun sendTextMessage(chatId: Long, text: String) {
        throw UnsupportedOperationException("TDLib native runtime is not packaged yet")
    }

    override suspend fun close() = Unit
}
