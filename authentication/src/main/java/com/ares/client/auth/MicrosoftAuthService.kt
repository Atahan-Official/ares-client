package com.ares.client.auth

import android.content.Context
import android.net.Uri
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class MinecraftAccount(
    val uuid: String,
    val username: String,
    val mcAccessToken: String,
    val msRefreshToken: String,
    val expiresAtEpochMs: Long,
    val ownsMinecraft: Boolean
)

class MicrosoftAuthService(
    context: Context,
    private val clientId: String = "00000000402b5328",
    private val redirectUri: String = "https://login.live.com/oauth20_desktop.srf",
    private val http: OkHttpClient = OkHttpClient()
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "ares_auth_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val _account = MutableStateFlow<MinecraftAccount?>(loadStoredAccount())
    val account: StateFlow<MinecraftAccount?> = _account.asStateFlow()

    fun buildAuthorizeUrl(): String = Uri.Builder()
        .scheme("https")
        .authority("login.live.com")
        .path("oauth20_authorize.srf")
        .appendQueryParameter("client_id", clientId)
        .appendQueryParameter("response_type", "code")
        .appendQueryParameter("redirect_uri", redirectUri)
        .appendQueryParameter("scope", "service::user.auth.xboxlive.com::MBI_SSL")
        .appendQueryParameter("display", "touch")
        .build()
        .toString()

    suspend fun signInWithAuthCode(authCode: String): Result<MinecraftAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val tokenBody = FormBody.Builder()
                .add("client_id", clientId)
                .add("code", authCode)
                .add("grant_type", "authorization_code")
                .add("redirect_uri", redirectUri)
                .build()
            completeMicrosoftChain(tokenBody)
        }
    }

    suspend fun refreshSession(): Result<MinecraftAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val current = _account.value ?: error("No signed-in account")
            val tokenBody = FormBody.Builder()
                .add("client_id", clientId)
                .add("refresh_token", current.msRefreshToken)
                .add("grant_type", "refresh_token")
                .add("redirect_uri", redirectUri)
                .build()
            completeMicrosoftChain(tokenBody)
        }
    }

    fun logout() {
        prefs.edit().remove("mc_account_json").apply()
        _account.value = null
    }

    private fun completeMicrosoftChain(tokenForm: FormBody): MinecraftAccount {
        // 1. Exchange code/refresh_token for Microsoft OAuth token
        val msResp = postForm("https://login.live.com/oauth20_token.srf", tokenForm)
        val msAccess = msResp["access_token"]!!.jsonPrimitive.content
        val msRefresh = msResp["refresh_token"]!!.jsonPrimitive.content

        // 2. Authenticate with Xbox Live
        val xblPayload = """
            {
              "Properties": {
                "AuthMethod": "RPS",
                "SiteName": "user.auth.xboxlive.com",
                "RpsTicket": "$msAccess"
              },
              "RelyingParty": "http://auth.xboxlive.com",
              "TokenType": "JWT"
            }
        """.trimIndent()
        val xblResp = postJson("https://user.auth.xboxlive.com/user/authenticate", xblPayload)
        val xblToken = xblResp["Token"]!!.jsonPrimitive.content
        val userHash = xblResp["DisplayClaims"]!!.jsonObject["xui"]!!
            .jsonArray[0].jsonObject["uhs"]!!.jsonPrimitive.content

        // 3. Exchange XBL token for XSTS token
        val xstsPayload = """
            {
              "Properties": {
                "SandboxId": "RETAIL",
                "UserTokens": ["$xblToken"]
              },
              "RelyingParty": "rp://api.minecraftservices.com/",
              "TokenType": "JWT"
            }
        """.trimIndent()
        val xstsResp = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsPayload)
        val xstsToken = xstsResp["Token"]!!.jsonPrimitive.content

        // 4. Authenticate with Minecraft Services
        val mcAuthPayload = """{"identityToken":"XBL3.0 x=$userHash;$xstsToken"}"""
        val mcAuthResp = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mcAuthPayload)
        val mcAccessToken = mcAuthResp["access_token"]!!.jsonPrimitive.content
        val expiresInSec = mcAuthResp["expires_in"]!!.jsonPrimitive.content.toLong()

        // 5. Verify Minecraft ownership entitlements
        val entitlements = getJson("https://api.minecraftservices.com/entitlements/mcstore", mcAccessToken)
        val ownsMc = entitlements["items"]?.jsonArray?.isNotEmpty() == true
        if (!ownsMc) {
            error("This Microsoft account does not own Minecraft: Java Edition.")
        }

        // 6. Fetch Minecraft profile (UUID & username)
        val profile = getJson("https://api.minecraftservices.com/minecraft/profile", mcAccessToken)
        val uuid = profile["id"]!!.jsonPrimitive.content
        val username = profile["name"]!!.jsonPrimitive.content

        val account = MinecraftAccount(
            uuid = uuid,
            username = username,
            mcAccessToken = mcAccessToken,
            msRefreshToken = msRefresh,
            expiresAtEpochMs = System.currentTimeMillis() + expiresInSec * 1000L,
            ownsMinecraft = true
        )
        prefs.edit().putString("mc_account_json", json.encodeToString(account)).apply()
        _account.value = account
        return account
    }

    private fun postForm(url: String, body: FormBody) =
        executeJsonRequest(Request.Builder().url(url).post(body).build())

    private fun postJson(url: String, payload: String) =
        executeJsonRequest(
            Request.Builder()
                .url(url)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .addHeader("Accept", "application/json")
                .build()
        )

    private fun getJson(url: String, bearer: String) =
        executeJsonRequest(
            Request.Builder()
                .url(url)
                .get()
                .addHeader("Authorization", "Bearer $bearer")
                .addHeader("Accept", "application/json")
                .build()
        )

    private fun executeJsonRequest(request: Request) =
        http.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Auth HTTP ${resp.code}: $raw")
            json.parseToJsonElement(raw).jsonObject
        }

    private fun loadStoredAccount(): MinecraftAccount? {
        val raw = prefs.getString("mc_account_json", null) ?: return null
        return runCatching { json.decodeFromString<MinecraftAccount>(raw) }.getOrNull()
    }
}
