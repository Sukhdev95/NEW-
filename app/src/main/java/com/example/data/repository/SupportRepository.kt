package com.example.data.repository

import com.example.data.model.SupportCategory
import com.example.data.model.SupportFeedbackDto
import com.example.data.model.SupportFeedbackItem
import com.example.data.model.SupportHistoryBundle
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupportBackendUnavailableException : IllegalStateException(
    "Support feedback table is not deployed on Supabase yet."
)

class SupportRepository(private val client: SupabaseClient) {

    suspend fun loadMyFeedback(): SupportHistoryBundle {
        val session = client.currentSession()
            ?: throw IllegalStateException("Please login again.")

        val result = runCatching {
            val raw = client.restGet(
                "support_feedback?select=id,user_id,category,subject,message,screen_context,status,created_at" +
                    "&user_id=eq.${session.userId}&order=created_at.desc"
            )
            client.decodeList<SupportFeedbackDto>(raw).map { dto ->
                SupportFeedbackItem(
                    id = dto.id,
                    category = SupportCategory.fromApi(dto.category),
                    subject = dto.subject,
                    message = dto.message,
                    status = dto.status,
                    createdAt = dto.createdAt,
                )
            }
        }

        val items = result.getOrNull()
        if (items != null) {
            return SupportHistoryBundle(items = items, isBackendReady = true)
        }

        val err = result.exceptionOrNull()
        if (isTableMissingError(err)) {
            return SupportHistoryBundle(items = emptyList(), isBackendReady = false)
        }
        throw err ?: IllegalStateException("Could not load support history.")
    }

    suspend fun submitFeedback(
        category: SupportCategory,
        subject: String,
        message: String,
        screenContext: String = "home_dashboard",
    ): SupportFeedbackItem {
        val session = client.currentSession()
            ?: throw IllegalStateException("Please login again.")

        val payload = buildJsonObject {
            put("user_id", session.userId)
            put("category", category.apiValue)
            put("subject", subject.trim())
            put("message", message.trim())
            put("screen_context", screenContext)
        }.toString()

        val result = runCatching {
            val raw = client.restPost("support_feedback", payload)
            val created = client.decodeList<SupportFeedbackDto>(raw).firstOrNull()
            SupportFeedbackItem(
                id = created?.id.orEmpty(),
                category = category,
                subject = created?.subject ?: subject.trim(),
                message = created?.message ?: message.trim(),
                status = created?.status ?: "open",
                createdAt = created?.createdAt,
            )
        }

        val item = result.getOrNull()
        if (item != null) return item

        val err = result.exceptionOrNull()
        if (isTableMissingError(err)) {
            throw SupportBackendUnavailableException()
        }
        throw err ?: IllegalStateException("Could not submit feedback.")
    }

    private fun isTableMissingError(err: Throwable?): Boolean {
        return err is SupabaseException &&
            (err.statusCode == 404 || err.rawBody.contains("PGRST205") || err.rawBody.contains("42P01"))
    }
}
