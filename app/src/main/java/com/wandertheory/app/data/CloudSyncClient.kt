package com.wandertheory.app.data

import com.wandertheory.app.model.CloudAccountState
import com.wandertheory.app.model.TravelPlan
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AuthResponse(
    val ok: Boolean,
    val email: String = "",
    val token: String = "",
    val error: String = ""
)

data class SimpleApiResponse(
    val ok: Boolean,
    val error: String = ""
)

sealed interface SyncOutcome {
    data class Success(
        val mergedLivePlans: List<TravelPlan>,
        val mergedTombstones: List<TravelPlan>,
        val latestSeq: Long
    ) : SyncOutcome

    data class Failure(
        val message: String,
        val authExpired: Boolean = false
    ) : SyncOutcome
}

object CloudSyncClient {

    const val DEFAULT_SERVER_DISPLAY = "8.210.1.152:8766"
    const val DEFAULT_SERVER_URL = "http://8.210.1.152:8766"

    private val sha256Regex = Regex("^[0-9a-f]{64}$")

    private val ipv4PrefixRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")

    fun normalizeServerUrl(raw: String): String {
        var u = raw.trim().trimEnd('/')
        if (u.isNotEmpty() && !u.startsWith("http://") && !u.startsWith("https://")) {
            val useHttp = ipv4PrefixRegex.matches(u) ||
                u.startsWith("localhost", ignoreCase = true) ||
                u.substringBefore('/').contains(':')
            u = if (useHttp) "http://$u" else "https://$u"
        }
        return u
    }

    fun sendCode(serverUrl: String, email: String, purpose: String): SimpleApiResponse {
        val base = normalizeServerUrl(serverUrl)
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("purpose", purpose)
        }
        val (code, obj) = postJson("$base/api/auth/send-code", payload, token = null)
        return if (code in 200..299 && obj.optBoolean("ok", false)) {
            SimpleApiResponse(ok = true)
        } else {
            SimpleApiResponse(ok = false, error = obj.optString("error", "HTTP $code"))
        }
    }

    fun register(serverUrl: String, email: String, code: String, password: String): AuthResponse {
        val base = normalizeServerUrl(serverUrl)
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("code", code.trim())
            put("password", password)
        }
        return doAuthRequest("$base/api/auth/register", payload)
    }

    fun loginWithPassword(serverUrl: String, email: String, password: String): AuthResponse {
        val base = normalizeServerUrl(serverUrl)
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
        }
        return doAuthRequest("$base/api/auth/login-password", payload)
    }

    fun loginWithCode(serverUrl: String, email: String, code: String): AuthResponse {
        val base = normalizeServerUrl(serverUrl)
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("code", code.trim())
        }
        return doAuthRequest("$base/api/auth/login-code", payload)
    }

    fun resetPassword(serverUrl: String, email: String, code: String, newPassword: String): AuthResponse {
        val base = normalizeServerUrl(serverUrl)
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("code", code.trim())
            put("password", newPassword)
        }
        return doAuthRequest("$base/api/auth/reset-password", payload)
    }

    fun logout(serverUrl: String, token: String) {
        val base = normalizeServerUrl(serverUrl)
        runCatching { postJson("$base/api/auth/logout", JSONObject(), token = token) }
    }

    fun downloadCloudExportZip(serverUrl: String, token: String, outputStream: OutputStream): SimpleApiResponse {
        val base = normalizeServerUrl(serverUrl)
        return try {
            val conn = (URL("$base/api/export.zip").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 30_000
                setRequestProperty("Authorization", "Bearer $token")
            }
            val status = conn.responseCode
            if (status in 200..299) {
                conn.inputStream.use { input -> input.copyTo(outputStream) }
                conn.disconnect()
                SimpleApiResponse(ok = true)
            } else {
                val errText = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                conn.disconnect()
                SimpleApiResponse(ok = false, error = parseErrorMessage(errText, "HTTP $status"))
            }
        } catch (e: Exception) {
            SimpleApiResponse(ok = false, error = e.message ?: "Network error")
        }
    }

    fun performTwoWaySync(
        account: CloudAccountState,
        localLivePlans: List<TravelPlan>,
        localTombstones: List<TravelPlan>,
        imagesDir: File
    ): SyncOutcome {
        if (!account.isLoggedIn) {
            return SyncOutcome.Failure("Not logged in", authExpired = true)
        }
        val base = normalizeServerUrl(account.serverUrl)
        val token = account.authToken
        if (!imagesDir.exists()) imagesDir.mkdirs()

        return try {
            val isFirstSync = account.lastSyncSeq == 0L

            // 1. Normalize local image filenames to SHA-256 content hashes for plans we will push
            val normalizedLive = localLivePlans.map { plan ->
                if (isFirstSync || plan.id in account.dirtyPlanIds) {
                    val mappedImages = plan.imageFiles.mapNotNull { fname ->
                        ensureContentHashedLocalFile(imagesDir, fname)
                    }
                    if (mappedImages != plan.imageFiles) plan.copy(imageFiles = mappedImages) else plan
                } else {
                    plan
                }
            }

            // 2. Build outgoing changes (first login merges ALL live plans including visited + tombstones)
            val outgoingLive = if (isFirstSync) {
                normalizedLive
            } else {
                normalizedLive.filter { it.id in account.dirtyPlanIds }
            }
            val outgoingTombstones = if (isFirstSync) {
                localTombstones
            } else {
                localTombstones.filter { it.id in account.dirtyPlanIds }
            }
            val outgoingAll = outgoingLive + outgoingTombstones

            // 3. Check & upload any missing images to server (deduplicated by SHA-256)
            val referencedFiles = outgoingLive.flatMap { it.imageFiles }.distinct()
            val fileBySha = HashMap<String, File>()
            val hashesArr = JSONArray()
            referencedFiles.forEach { fname ->
                val sha = fname.substringBefore('.').lowercase()
                val f = File(imagesDir, fname)
                if (sha256Regex.matches(sha) && f.exists()) {
                    fileBySha[sha] = f
                    hashesArr.put(sha)
                }
            }

            if (hashesArr.length() > 0) {
                val (checkCode, checkResp) = postJson(
                    "$base/api/images/check",
                    JSONObject().put("hashes", hashesArr),
                    token
                )
                if (checkCode == 401) {
                    return SyncOutcome.Failure("登录已过期，请重新登录", authExpired = true)
                }
                if (checkCode !in 200..299) {
                    return SyncOutcome.Failure(checkResp.optString("error", "Image check failed ($checkCode)"))
                }
                val missingArr = checkResp.optJSONArray("missing")
                if (missingArr != null) {
                    for (i in 0 until missingArr.length()) {
                        val sha = missingArr.optString(i).lowercase()
                        val file = fileBySha[sha] ?: continue
                        val upRes = uploadImageBytes("$base/api/images/${file.name}", token, file.readBytes())
                        if (!upRes.ok) {
                            return SyncOutcome.Failure("Image upload failed: ${upRes.error}")
                        }
                    }
                }
            }

            // 4. Send incremental two-way sync payload
            val changesJson = JSONArray().apply {
                outgoingAll.forEach { put(PlanJsonSerializer.planToJson(it)) }
            }
            val syncPayload = JSONObject().apply {
                put("lastSyncSeq", account.lastSyncSeq)
                put("changes", changesJson)
            }
            val (syncCode, syncResp) = postJson("$base/api/sync", syncPayload, token)
            if (syncCode == 401) {
                return SyncOutcome.Failure("登录已过期，请重新登录", authExpired = true)
            }
            if (syncCode !in 200..299 || !syncResp.optBoolean("ok", false)) {
                return SyncOutcome.Failure(syncResp.optString("error", "Sync failed ($syncCode)"))
            }

            val latestSeq = syncResp.optLong("latestSeq", account.lastSyncSeq)
            val remoteArr = syncResp.optJSONArray("changes") ?: JSONArray()
            val remotePlans = List(remoteArr.length()) { idx ->
                PlanJsonSerializer.jsonToPlan(remoteArr.getJSONObject(idx))
            }

            // 5. Merge remote changes into local state with Last-Write-Wins (updatedAt)
            val liveMap = LinkedHashMap<String, TravelPlan>().apply {
                normalizedLive.forEach { put(it.id, it) }
            }
            val tombMap = LinkedHashMap<String, TravelPlan>().apply {
                localTombstones.forEach { put(it.id, it) }
            }

            remotePlans.forEach { remote ->
                val localLive = liveMap[remote.id]
                val localTomb = tombMap[remote.id]
                val localLatestUpdated = maxOf(localLive?.updatedAt ?: -1L, localTomb?.updatedAt ?: -1L)

                if (remote.updatedAt >= localLatestUpdated) {
                    if (remote.deletedAt != null) {
                        liveMap.remove(remote.id)
                        tombMap[remote.id] = remote
                    } else {
                        tombMap.remove(remote.id)
                        liveMap[remote.id] = remote
                    }
                }
            }

            val mergedLive = liveMap.values.sortedByDescending { it.updatedAt }
            val mergedTombstones = tombMap.values.toList()

            // 6. Download any images referenced by merged live plans that are missing locally
            val neededImages = mergedLive.flatMap { it.imageFiles }.distinct()
            neededImages.forEach { fname ->
                val localFile = File(imagesDir, fname)
                val sha = fname.substringBefore('.').lowercase()
                if (!localFile.exists() && sha256Regex.matches(sha)) {
                    val bytes = downloadImageBytes("$base/api/images/$sha", token)
                    if (bytes != null) {
                        localFile.writeBytes(bytes)
                    }
                }
            }

            SyncOutcome.Success(
                mergedLivePlans = mergedLive,
                mergedTombstones = mergedTombstones,
                latestSeq = latestSeq
            )
        } catch (e: Exception) {
            SyncOutcome.Failure(e.message ?: "无法连接到同步服务器")
        }
    }

    private fun ensureContentHashedLocalFile(imagesDir: File, fileName: String): String? {
        val leaf = fileName.substringAfterLast('/').substringAfterLast('\\')
        if (leaf.isBlank()) return null
        val srcFile = File(imagesDir, leaf)
        if (!srcFile.exists()) return leaf
        val stem = leaf.substringBefore('.').lowercase()
        if (sha256Regex.matches(stem)) return leaf

        val bytes = srcFile.readBytes()
        val sha = sha256Hex(bytes)
        val ext = leaf.substringAfterLast('.', "jpg").lowercase().takeIf { it in setOf("jpg", "jpeg", "png", "webp") } ?: "jpg"
        val hashedName = "$sha.$ext"
        val destFile = File(imagesDir, hashedName)
        if (!destFile.exists()) {
            destFile.writeBytes(bytes)
        }
        return hashedName
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun doAuthRequest(urlStr: String, payload: JSONObject): AuthResponse {
        val (code, obj) = postJson(urlStr, payload, token = null)
        return if (code in 200..299 && obj.optBoolean("ok", false)) {
            AuthResponse(
                ok = true,
                email = obj.optString("email", ""),
                token = obj.optString("token", "")
            )
        } else {
            AuthResponse(ok = false, error = obj.optString("error", "HTTP $code"))
        }
    }

    private fun postJson(urlStr: String, payload: JSONObject, token: String?): Pair<Int, JSONObject> {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
            conn.disconnect()
            val json = runCatching { JSONObject(text) }.getOrElse {
                JSONObject().put("error", text.ifBlank { "HTTP $status" })
            }
            status to json
        } catch (e: Exception) {
            0 to JSONObject().put("error", e.message ?: "网络连接失败")
        }
    }

    private fun uploadImageBytes(urlStr: String, token: String, bytes: ByteArray): SimpleApiResponse {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/octet-stream")
            }
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val status = conn.responseCode
            val err = if (status !in 200..299) {
                runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
            } else ""
            conn.disconnect()
            if (status in 200..299) SimpleApiResponse(ok = true)
            else SimpleApiResponse(ok = false, error = parseErrorMessage(err, "HTTP $status"))
        } catch (e: Exception) {
            SimpleApiResponse(ok = false, error = e.message ?: "Upload failed")
        }
    }

    private fun downloadImageBytes(urlStr: String, token: String): ByteArray? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 25_000
                setRequestProperty("Authorization", "Bearer $token")
            }
            val status = conn.responseCode
            val bytes = if (status in 200..299) {
                conn.inputStream.use { it.readBytes() }
            } else null
            conn.disconnect()
            bytes
        } catch (_: Exception) {
            null
        }
    }

    private fun parseErrorMessage(raw: String, fallback: String): String {
        return runCatching { JSONObject(raw).optString("error").ifBlank { fallback } }.getOrDefault(fallback)
    }
}
