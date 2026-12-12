package com.example.data.remote

import com.example.data.model.AuthSession
import com.example.data.model.SupabaseAuthResponseDto
import com.example.data.model.SupabaseAuthUserDto
import com.example.data.prefs.AppPreferences
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

object SupabaseConfig {
    const val SUPABASE_URL = "https://jwqjtzmafjrsgszksekc.supabase.co"
    const val SUPABASE_KEY = "sb_publishable_AcEvoHJvZhNSNsFdgOpAIw_6u5I8KhJ"
}

class SupabaseException(
    val statusCode: Int,
    override val message: String,
    val rawBody: String = "",
) : Exception(message)

class SupabaseClient(private val prefs: AppPreferences) {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val http = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 25_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 25_000
        }
    }

    private val refreshMutex = Mutex()

    suspend fun currentSession(): AuthSession? = prefs.getSession()

    private fun extractUserMeta(user: SupabaseAuthUserDto?): Pair<String, String> {
        val meta = user?.userMetadata.orEmpty()
        val fullName = meta["full_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val mobile = meta["mobile_number"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return fullName to mobile
    }

    private suspend fun persistAuthResponse(bodyText: String): AuthSession? {
        val parsed = json.decodeFromString<SupabaseAuthResponseDto>(bodyText)
        val accessToken = parsed.accessToken ?: parsed.session?.accessToken
        val refreshToken = parsed.refreshToken ?: parsed.session?.refreshToken
        val user = parsed.user ?: parsed.session?.user
        if (accessToken.isNullOrBlank() || user == null || user.id.isBlank()) {
            return null
        }
        val (fullName, mobile) = extractUserMeta(user)
        val session = AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken.orEmpty(),
            userId = user.id,
            email = user.email.orEmpty(),
            fullName = fullName,
            mobileNumber = mobile,
        )
        prefs.saveSession(session)
        return session
    }

    private fun parseErrorMessage(statusCode: Int, rawBody: String): String {
        return try {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            obj["error_description"]?.jsonPrimitive?.contentOrNull
                ?: obj["msg"]?.jsonPrimitive?.contentOrNull
                ?: obj["message"]?.jsonPrimitive?.contentOrNull
                ?: obj["error"]?.jsonPrimitive?.contentOrNull
                ?: "Request failed ($statusCode)"
        } catch (_: Exception) {
            rawBody.ifBlank { "Request failed ($statusCode)" }
        }
    }

    private suspend fun ensureSuccess(response: HttpResponse): String {
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw SupabaseException(
                statusCode = response.status.value,
                message = parseErrorMessage(response.status.value, text),
                rawBody = text,
            )
        }
        return text
    }

    // Auth endpoints
    suspend fun signInWithPassword(email: String, password: String): AuthSession {
        val payload = buildJsonObject {
            put("email", email)
            put("password", password)
        }.toString()
        val response = http.post("${SupabaseConfig.SUPABASE_URL}/auth/v1/token?grant_type=password") {
            header("apikey", SupabaseConfig.SUPABASE_KEY)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        val text = ensureSuccess(response)
        return persistAuthResponse(text)
            ?: throw SupabaseException(401, "Session could not be created.")
    }

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        mobileNumber: String,
    ): AuthSession? {
        val payload = buildJsonObject {
            put("email", email)
            put("password", password)
            put("data", buildJsonObject {
                put("full_name", fullName)
                put("mobile_number", mobileNumber)
            })
        }.toString()
        val response = http.post("${SupabaseConfig.SUPABASE_URL}/auth/v1/signup") {
            header("apikey", SupabaseConfig.SUPABASE_KEY)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        val text = ensureSuccess(response)
        return persistAuthResponse(text)
    }

    suspend fun resendSignupEmail(email: String) {
        val payload = buildJsonObject {
            put("type", "signup")
            put("email", email)
        }.toString()
        val response = http.post("${SupabaseConfig.SUPABASE_URL}/auth/v1/resend") {
            header("apikey", SupabaseConfig.SUPABASE_KEY)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        ensureSuccess(response)
    }

    suspend fun recoverPassword(email: String) {
        val payload = buildJsonObject {
            put("email", email)
        }.toString()
        val response = http.post("${SupabaseConfig.SUPABASE_URL}/auth/v1/recover") {
            header("apikey", SupabaseConfig.SUPABASE_KEY)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        ensureSuccess(response)
    }

    suspend fun refreshSession(): AuthSession? = refreshMutex.withLock {
        val current = prefs.getSession() ?: return@withLock null
        if (current.refreshToken.isBlank()) {
            prefs.clearSession()
            return@withLock null
        }
        val payload = buildJsonObject {
            put("refresh_token", current.refreshToken)
        }.toString()
        val response = http.post("${SupabaseConfig.SUPABASE_URL}/auth/v1/token?grant_type=refresh_token") {
            header("apikey", SupabaseConfig.SUPABASE_KEY)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        if (!response.status.isSuccess()) {
            if (response.status.value in listOf(400, 401, 403)) {
                prefs.clearSession()
            }
            return@withLock null
        }
        val text = response.bodyAsText()
        persistAuthResponse(text)
    }

    suspend fun validateSession(): AuthSession? {
        val current = prefs.getSession() ?: return null
        val response = http.get("${SupabaseConfig.SUPABASE_URL}/auth/v1/user") {
            header("apikey", SupabaseConfig.SUPABASE_KEY)
            header("Authorization", "Bearer ${current.accessToken}")
        }
        if (response.status.isSuccess()) {
            return current
        }
        return refreshSession()
    }

    suspend fun updateUser(
        password: String? = null,
        fullName: String? = null,
        mobileNumber: String? = null,
    ) {
        val body = buildJsonObject {
            if (password != null) put("password", password)
            if (fullName != null || mobileNumber != null) {
                put("data", buildJsonObject {
                    if (fullName != null) put("full_name", fullName)
                    if (mobileNumber != null) put("mobile_number", mobileNumber)
                })
            }
        }.toString()

        executeAuthorized { token ->
            http.put("${SupabaseConfig.SUPABASE_URL}/auth/v1/user") {
                header("apikey", SupabaseConfig.SUPABASE_KEY)
                header("Authorization", "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    suspend fun signOut() {
        val session = prefs.getSession()
        if (session != null) {
            runCatching {
                http.post("${SupabaseConfig.SUPABASE_URL}/auth/v1/logout") {
                    header("apikey", SupabaseConfig.SUPABASE_KEY)
                    header("Authorization", "Bearer ${session.accessToken}")
                }
            }
        }
        prefs.clearSession()
    }

    private suspend fun executeAuthorized(
        block: suspend (token: String) -> HttpResponse,
    ): String {
        val session = prefs.getSession()
        val token = session?.accessToken ?: SupabaseConfig.SUPABASE_KEY
        var response = block(token)
        if (response.status.value == 401 && session != null) {
            val refreshed = refreshSession()
            if (refreshed != null) {
                response = block(refreshed.accessToken)
            }
        }
        return ensureSuccess(response)
    }

    suspend fun restGet(tableAndQuery: String): String {
        return executeAuthorized { token ->
            http.get("${SupabaseConfig.SUPABASE_URL}/rest/v1/$tableAndQuery") {
                header("apikey", SupabaseConfig.SUPABASE_KEY)
                header("Authorization", "Bearer $token")
            }
        }
    }

    suspend fun restPost(
        table: String,
        bodyJson: String,
        prefer: String = "return=representation",
        onConflict: String? = null,
    ): String {
        val suffix = if (onConflict != null) "?on_conflict=$onConflict" else ""
        return executeAuthorized { token ->
            http.post("${SupabaseConfig.SUPABASE_URL}/rest/v1/$table$suffix") {
                header("apikey", SupabaseConfig.SUPABASE_KEY)
                header("Authorization", "Bearer $token")
                header("Prefer", prefer)
                contentType(ContentType.Application.Json)
                setBody(bodyJson)
            }
        }
    }

    suspend fun restPatch(
        tableAndFilter: String,
        bodyJson: String,
        prefer: String = "return=representation",
    ): String {
        return executeAuthorized { token ->
            http.patch("${SupabaseConfig.SUPABASE_URL}/rest/v1/$tableAndFilter") {
                header("apikey", SupabaseConfig.SUPABASE_KEY)
                header("Authorization", "Bearer $token")
                header("Prefer", prefer)
                contentType(ContentType.Application.Json)
                setBody(bodyJson)
            }
        }
    }

    suspend fun restDelete(tableAndFilter: String): String {
        return executeAuthorized { token ->
            http.delete("${SupabaseConfig.SUPABASE_URL}/rest/v1/$tableAndFilter") {
                header("apikey", SupabaseConfig.SUPABASE_KEY)
                header("Authorization", "Bearer $token")
            }
        }
    }

    suspend fun rpc(functionName: String, params: JsonObject? = null): JsonElement {
        val body = (params ?: buildJsonObject {}).toString()
        val text = executeAuthorized { token ->
            http.post("${SupabaseConfig.SUPABASE_URL}/rest/v1/rpc/$functionName") {
                header("apikey", SupabaseConfig.SUPABASE_KEY)
                header("Authorization", "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
        return if (text.isBlank()) JsonPrimitive("") else json.parseToJsonElement(text)
    }

    inline fun <reified T> decodeList(raw: String): List<T> {
        if (raw.isBlank()) return emptyList()
        return json.decodeFromString(raw)
    }

    companion object {
        fun inFilter(ids: Collection<String>): String {
            val joined = ids.joinToString(",") { it }
            return "in.($joined)"
        }
    }
}
