package kr.co.donghyun.flamelauncher.data.auth

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kr.co.donghyun.flamelauncher.domain.model.DeviceCode
import kr.co.donghyun.flamelauncher.domain.model.DevicePoll
import kr.co.donghyun.flamelauncher.domain.model.LoginException
import kr.co.donghyun.flamelauncher.domain.model.LoginFailure
import kr.co.donghyun.flamelauncher.domain.model.LoginStep
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

data class AuthSession(
    val username: String,
    val uuid: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long  // System.currentTimeMillis() + expires_in * 1000
)

/**
 * Microsoft → Xbox Live → XSTS → Minecraft 토큰 체인.
 *
 * ⚠️ 응답 본문과 토큰을 로그에 남기지 않는다. 예전에는 갱신 토큰까지 logcat 에 찍혀서,
 *    사용자가 로그를 보내 주면 계정을 통째로 넘기는 셈이었다. 단계와 상태 코드만 남긴다.
 */
object MicrosoftAuthManager {
    const val CLIENT_ID = "00000000402b5328"  // Xbox 공식 Client ID
    const val REDIRECT_URI = "https://login.live.com/oauth20_desktop.srf"
    const val SCOPE = "XboxLive.signin offline_access"

    private const val TAG = "FLAME_LAUNCHER"
    private const val PREFS_NAME = "ms_auth"
    private const val KEY_SESSION = "session"
    private const val TOKEN_URL = "https://login.live.com/oauth20_token.srf"

    private val client = OkHttpClient()
    private val gson = Gson()

    // ── 저장 ────────────────────────────────────────────────────────────

    fun loadSession(context: Context): AuthSession? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_SESSION, null) ?: return null
        return try {
            gson.fromJson(json, AuthSession::class.java)
        } catch (_: Exception) { null }
    }

    fun saveSession(context: Context, session: AuthSession) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_SESSION, gson.toJson(session)).apply()
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().remove(KEY_SESSION).apply()
    }

    fun isSessionValid(session: AuthSession): Boolean {
        return System.currentTimeMillis() < session.expiresAt - 60_000
    }

    // ── 코드 로그인 ──────────────────────────────────────────────────────

    fun requestDeviceCode(): DeviceCode {
        val reply = form(
            "https://login.live.com/oauth20_connect.srf",
            "client_id" to CLIENT_ID, "scope" to SCOPE, "response_type" to "device_code",
        )
        return DeviceCode(
            userCode = reply.require("user_code"),
            deviceCode = reply.require("device_code"),
            verificationUri = reply.require("verification_uri"),
            intervalSeconds = reply.long("interval")?.toInt() ?: 5,
            expiresAt = System.currentTimeMillis() + (reply.long("expires_in") ?: 900) * 1000,
        )
    }

    /** 브라우저에서 승인할 때까지 기다렸다가 로그인을 마친다. */
    suspend fun loginWithDeviceCode(code: DeviceCode, onStep: (LoginStep) -> Unit): AuthSession {
        var interval = code.intervalSeconds.coerceAtLeast(1)
        while (System.currentTimeMillis() < code.expiresAt) {
            delay(interval * 1000L)
            val reply = try {
                form(
                    TOKEN_URL,
                    "client_id" to CLIENT_ID,
                    "scope" to SCOPE,
                    "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                    "device_code" to code.deviceCode,
                )
            } catch (e: IOException) {
                // ⚠️ 브라우저에 가 있는 동안 시스템이 우리 연결을 끊을 수 있다. 코드는 그대로
                //    유효하므로 실패로 치지 않고 계속 기다린다.
                Log.d(TAG, "로그인 확인 재시도: ${e.javaClass.simpleName}")
                continue
            }
            if (reply.ok) return completeChain(reply, onStep)
            when (val poll = DevicePoll.classify(
                reply.status, reply.string("error"), reply.string("error_description"))) {
                DevicePoll.Pending -> Unit
                DevicePoll.SlowDown -> interval += 5
                DevicePoll.Declined -> throw LoginException(LoginFailure.DECLINED)
                DevicePoll.Expired -> throw LoginException(LoginFailure.CODE_EXPIRED)
                is DevicePoll.Failed -> throw LoginException(LoginFailure.SERVER, "Microsoft: ${poll.detail}")
            }
        }
        throw LoginException(LoginFailure.CODE_EXPIRED)
    }

    // ── 웹뷰 로그인(보조) ────────────────────────────────────────────────

    fun getAuthUrl(): String {
        return "https://login.live.com/oauth20_authorize.srf" +
                "?client_id=$CLIENT_ID" +
                "&response_type=code" +
                "&redirect_uri=$REDIRECT_URI" +
                "&scope=XboxLive.signin%20offline_access" +
                "&prompt=select_account"
    }

    suspend fun loginWithCode(code: String, onStep: (LoginStep) -> Unit): AuthSession {
        onStep(LoginStep.MICROSOFT)
        val reply = form(
            TOKEN_URL,
            "client_id" to CLIENT_ID,
            "scope" to SCOPE,
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to REDIRECT_URI,
        )
        return completeChain(reply, onStep)
    }

    // ── 갱신 ────────────────────────────────────────────────────────────

    suspend fun refreshSession(refreshToken: String): AuthSession {
        val fields = arrayOf(
            "client_id" to CLIENT_ID,
            "scope" to SCOPE,
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
        )
        var reply = form(TOKEN_URL, *fields, "redirect_uri" to REDIRECT_URI)
        // 코드 로그인으로 받은 토큰에는 리디렉션 주소가 없다. 그 이유로 거절된 것이면
        // 주소 없이 한 번 더 — 여기서 포기하면 하루 만에 다시 로그인해야 한다.
        if (reply.status in 400..499) reply = form(TOKEN_URL, *fields)
        val session = completeChain(reply) {}
        return if (session.refreshToken.isEmpty()) session.copy(refreshToken = refreshToken) else session
    }

    // ── 토큰 체인 ────────────────────────────────────────────────────────

    private suspend fun completeChain(msToken: Reply, onStep: (LoginStep) -> Unit): AuthSession {
        val msAccess = msToken.require("access_token")

        enter(LoginStep.XBOX, onStep)
        // ⚠️ `XboxLive.signin` 스코프의 토큰은 반드시 `d=` 접두사를 붙여야 한다.
        val xbl = json(
            "https://user.auth.xboxlive.com/user/authenticate",
            mapOf(
                "Properties" to mapOf(
                    "AuthMethod" to "RPS",
                    "SiteName" to "user.auth.xboxlive.com",
                    "RpsTicket" to "d=$msAccess",
                ),
                "RelyingParty" to "http://auth.xboxlive.com",
                "TokenType" to "JWT",
            ),
        )
        val xblToken = xbl.require("Token")
        val uhs = xbl.userHash() ?: throw LoginException(LoginFailure.SERVER, "Xbox Live: uhs")

        val xsts = json(
            "https://xsts.auth.xboxlive.com/xsts/authorize",
            mapOf(
                "Properties" to mapOf("SandboxId" to "RETAIL", "UserTokens" to listOf(xblToken)),
                "RelyingParty" to "rp://api.minecraftservices.com/",
                "TokenType" to "JWT",
            ),
        )
        xsts.long("XErr")?.let { throw LoginException(LoginFailure.fromXErr(it), "XErr $it") }

        enter(LoginStep.MINECRAFT, onStep)
        val mc = json(
            "https://api.minecraftservices.com/authentication/login_with_xbox",
            mapOf("identityToken" to "XBL3.0 x=$uhs;${xsts.require("Token")}"),
        )
        val mcAccess = mc.require("access_token")

        enter(LoginStep.PROFILE, onStep)
        val profile = send(
            Request.Builder()
                .url("https://api.minecraftservices.com/minecraft/profile")
                .header("Authorization", "Bearer $mcAccess")
                .build()
        )
        // 자바 에디션을 안 산 계정은 프로필이 아예 없다(404). 가장 흔한 실패라 따로 안내한다.
        if (profile.status == 404) throw LoginException(LoginFailure.NO_GAME)

        return AuthSession(
            username = profile.require("name"),
            uuid = profile.require("id"),
            accessToken = mcAccess,
            refreshToken = msToken.string("refresh_token") ?: "",
            expiresAt = System.currentTimeMillis() + (mc.long("expires_in") ?: 86_400) * 1000,
        )
    }

    private suspend fun enter(step: LoginStep, onStep: (LoginStep) -> Unit) {
        currentCoroutineContext().ensureActive()
        Log.d(TAG, "로그인 단계: $step")
        onStep(step)
    }

    // ── HTTP ────────────────────────────────────────────────────────────

    private class Reply(val host: String, val status: Int, private val body: JsonObject?) {
        val ok get() = status in 200..299

        private fun primitive(key: String) =
            body?.get(key)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive

        fun string(key: String): String? = primitive(key)?.asString
        fun long(key: String): Long? = primitive(key)?.asString?.toLongOrNull()

        fun userHash(): String? = runCatching {
            body!!.getAsJsonObject("DisplayClaims").getAsJsonArray("xui")[0]
                .asJsonObject.get("uhs").asString
        }.getOrNull()

        /** 꼭 있어야 하는 값. 없으면 서버가 준 설명을 담아 실패시킨다(본문 전체는 담지 않는다). */
        fun require(key: String): String = string(key)?.takeIf { it.isNotEmpty() }
            ?: throw LoginException(
                LoginFailure.SERVER,
                "$host HTTP $status" +
                    (string("error_description") ?: string("errorMessage") ?: string("error"))
                        ?.let { ": $it" }.orEmpty(),
            )
    }

    private fun form(url: String, vararg fields: Pair<String, String>): Reply {
        val body = FormBody.Builder().apply { fields.forEach { (k, v) -> add(k, v) } }.build()
        return send(Request.Builder().url(url).post(body).build())
    }

    private fun json(url: String, body: Map<String, Any>): Reply = send(
        Request.Builder()
            .url(url)
            .post(gson.toJson(body).toRequestBody("application/json".toMediaTypeOrNull()))
            .header("Accept", "application/json")
            .build()
    )

    private fun send(request: Request): Reply = client.newCall(request).execute().use { response ->
        val text = response.body?.string().orEmpty()
        val parsed = runCatching { JsonParser.parseString(text) as? JsonObject }.getOrNull()
        Reply(request.url.host, response.code, parsed)
    }
}
