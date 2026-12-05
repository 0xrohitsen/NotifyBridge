package com.notifybridge.app.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class TelegramResponse<T>(
    val ok: Boolean,
    val result: T? = null,
    @Json(name = "error_code") val errorCode: Int? = null,
    val description: String? = null,
    val parameters: TelegramErrorParameters? = null
)

@JsonClass(generateAdapter = true)
data class TelegramErrorParameters(
    @Json(name = "retry_after") val retryAfter: Int? = null,
    @Json(name = "migrate_to_chat_id") val migrateToChatId: Long? = null
)

@JsonClass(generateAdapter = true)
data class TelegramUser(
    val id: Long,
    @Json(name = "is_bot") val isBot: Boolean = true,
    @Json(name = "first_name") val firstName: String = "",
    val username: String? = null
)

@JsonClass(generateAdapter = true)
data class TelegramChat(
    val id: Long,
    val type: String = "",
    val title: String? = null,
    val username: String? = null,
    @Json(name = "first_name") val firstName: String? = null
)

@JsonClass(generateAdapter = true)
data class TelegramMessageResult(
    @Json(name = "message_id") val messageId: Long
)

@JsonClass(generateAdapter = true)
data class SendMessageRequest(
    @Json(name = "chat_id") val chatId: String,
    val text: String,
    @Json(name = "message_thread_id") val messageThreadId: Int? = null,
    @Json(name = "disable_web_page_preview") val disableWebPagePreview: Boolean = true
)

interface TelegramApiService {

    @GET("/bot{token}/getMe")
    suspend fun getMe(
        @Path(value = "token", encoded = true) token: String
    ): Response<TelegramResponse<TelegramUser>>

    @GET("/bot{token}/getChat")
    suspend fun getChat(
        @Path(value = "token", encoded = true) token: String,
        @Query("chat_id") chatId: String
    ): Response<TelegramResponse<TelegramChat>>

    @POST("/bot{token}/sendMessage")
    suspend fun sendMessage(
        @Path(value = "token", encoded = true) token: String,
        @Body request: SendMessageRequest
    ): Response<TelegramResponse<TelegramMessageResult>>
}
