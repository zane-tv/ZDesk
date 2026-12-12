package io.github.lengsukq.opaldesk.diagnostics

import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class FeedbackBatchSyncResult {
    data class Success(
        val items: Map<String, FeedbackRemoteItem>,
        val generatedAt: String,
    ) : FeedbackBatchSyncResult()

    data class Failure(
        val reason: String,
        val httpStatus: Int? = null,
    ) : FeedbackBatchSyncResult()
}

sealed class FeedbackLookupSyncResult {
    data class Found(val item: FeedbackRemoteItem) : FeedbackLookupSyncResult()
    data object NotFound : FeedbackLookupSyncResult()
    data class Failure(
        val reason: String,
        val httpStatus: Int? = null,
    ) : FeedbackLookupSyncResult()
}

/**
 * Pure JVM-testable read-only HTTPS client for querying feedback resolution status and
 * developer notes from the OpalDesk Cloudflare Worker endpoint.
 */
object FeedbackStatusClient {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000

    fun fetchBatchStatuses(
        baseUrl: String,
        installationId: String,
        eventIds: List<String>,
        allowLocalhostForTests: Boolean = false,
    ): FeedbackBatchSyncResult {
        val cleanBase = FeedbackHistoryLogic.resolveStatusBaseUrl(
            feedbackStatusUrl = baseUrl,
            sentryTunnelUrl = "",
            allowLocalhostForTests = allowLocalhostForTests,
        )
        if (cleanBase.isEmpty()) {
            return FeedbackBatchSyncResult.Failure(
                OpalLocalePolicy.pick(
                    vi = "Bản dựng này chưa cấu hình địa chỉ HTTPS đồng bộ trạng thái hợp lệ",
                    en = "This build does not configure a valid HTTPS status sync URL",
                ),
            )
        }
        val cleanInstall = installationId.trim()
        if (cleanInstall.isEmpty()) {
            return FeedbackBatchSyncResult.Failure(
                OpalLocalePolicy.pick(
                    vi = "Thiếu mã cài đặt thiết bị, chưa thể tra cứu",
                    en = "Missing device installation ID; cannot query status",
                ),
            )
        }
        val normalizedIds = eventIds.asSequence()
            .map { FeedbackHistoryLogic.normalizeEventId(it) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(FeedbackHistoryLogic.MAX_BATCH_QUERY_IDS)
            .toList()
        if (normalizedIds.isEmpty()) {
            return FeedbackBatchSyncResult.Success(emptyMap(), "")
        }

        val queryUrl = buildString {
            append(cleanBase)
            append("/v1/feedback/status?installation_id=")
            append(URLEncoder.encode(cleanInstall, StandardCharsets.UTF_8.name()))
            append("&event_ids=")
            append(URLEncoder.encode(normalizedIds.joinToString(","), StandardCharsets.UTF_8.name()))
        }
        if (!FeedbackHistoryLogic.isAllowedEndpointUrl(queryUrl, allowLocalhostForTests)) {
            return FeedbackBatchSyncResult.Failure(
                OpalLocalePolicy.pick(
                    vi = "Địa chỉ tra cứu trạng thái không vượt qua kiểm tra bảo mật",
                    en = "Status query URL failed security validation",
                ),
            )
        }

        return executeGet(
            urlStr = queryUrl,
            onFailure = { reason -> FeedbackBatchSyncResult.Failure(reason) },
        ) { code, body ->
            when {
                code in 200..299 -> {
                    val parsed = FeedbackStatusParser.parseBatchStatusJson(body)
                    if (parsed != null) {
                        FeedbackBatchSyncResult.Success(parsed.items, parsed.generatedAt)
                    } else {
                        FeedbackBatchSyncResult.Failure(
                            OpalLocalePolicy.pick(vi = "Định dạng phản hồi dịch vụ trạng thái bất thường", en = "Malformed status service response"),
                            code,
                        )
                    }
                }
                code == 429 -> FeedbackBatchSyncResult.Failure(
                    OpalLocalePolicy.pick(vi = "Tra cứu quá thường xuyên, vui lòng thử lại sau", en = "Too many status queries; please retry later"),
                    code,
                )
                else -> FeedbackBatchSyncResult.Failure(
                    OpalLocalePolicy.pick(vi = "Dịch vụ trạng thái phản hồi lỗi (HTTP $code)", en = "Status service error (HTTP $code)"),
                    code,
                )
            }
        }
    }

    fun lookupByShortCode(
        baseUrl: String,
        rawCode: String,
        allowLocalhostForTests: Boolean = false,
    ): FeedbackLookupSyncResult {
        val cleanBase = FeedbackHistoryLogic.resolveStatusBaseUrl(
            feedbackStatusUrl = baseUrl,
            sentryTunnelUrl = "",
            allowLocalhostForTests = allowLocalhostForTests,
        )
        if (cleanBase.isEmpty()) {
            return FeedbackLookupSyncResult.Failure(
                OpalLocalePolicy.pick(
                    vi = "Bản dựng này chưa cấu hình địa chỉ HTTPS tra cứu trạng thái hợp lệ",
                    en = "This build does not configure a valid HTTPS status lookup URL",
                ),
            )
        }
        val code = FeedbackHistoryLogic.normalizeShortCode(rawCode)
        if (code.isEmpty()) {
            return FeedbackLookupSyncResult.Failure(
                OpalLocalePolicy.pick(vi = "Vui lòng nhập mã phản hồi 8 ký tự (ví dụ A1B2C3D4)", en = "Please enter an 8-character feedback code (e.g. A1B2C3D4)"),
            )
        }
        val queryUrl = "$cleanBase/v1/feedback/lookup?code=${URLEncoder.encode(code, StandardCharsets.UTF_8.name())}"
        if (!FeedbackHistoryLogic.isAllowedEndpointUrl(queryUrl, allowLocalhostForTests)) {
            return FeedbackLookupSyncResult.Failure(
                OpalLocalePolicy.pick(vi = "Địa chỉ tra cứu trạng thái không vượt qua kiểm tra bảo mật", en = "Status query URL failed security validation"),
            )
        }

        return executeGet(
            urlStr = queryUrl,
            onFailure = { reason -> FeedbackLookupSyncResult.Failure(reason) },
        ) { httpCode, body ->
            when {
                httpCode == 404 -> FeedbackLookupSyncResult.NotFound
                httpCode in 200..299 -> {
                    val parsed = FeedbackStatusParser.parseLookupJson(body)
                    when {
                        parsed == null -> FeedbackLookupSyncResult.Failure(
                            OpalLocalePolicy.pick(vi = "Định dạng phản hồi tra cứu bất thường", en = "Malformed lookup response"),
                            httpCode,
                        )
                        parsed.found && parsed.item != null -> FeedbackLookupSyncResult.Found(parsed.item)
                        else -> FeedbackLookupSyncResult.NotFound
                    }
                }
                httpCode == 429 -> FeedbackLookupSyncResult.Failure(
                    OpalLocalePolicy.pick(vi = "Tra cứu quá thường xuyên, vui lòng thử lại sau", en = "Too many queries; please retry later"),
                    httpCode,
                )
                else -> FeedbackLookupSyncResult.Failure(
                    OpalLocalePolicy.pick(vi = "Dịch vụ tra cứu phản hồi lỗi (HTTP $httpCode)", en = "Lookup service error (HTTP $httpCode)"),
                    httpCode,
                )
            }
        }
    }

    private inline fun <T> executeGet(
        urlStr: String,
        onFailure: (String) -> T,
        onResponse: (Int, String) -> T,
    ): T {
        var conn: HttpURLConnection? = null
        return try {
            conn = openGetConnection(urlStr)
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            onResponse(code, body)
        } catch (e: IOException) {
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            onFailure(OpalLocalePolicy.pick(vi = "Yêu cầu mạng thất bại ($detail)", en = "Network request failed ($detail)"))
        } catch (t: Throwable) {
            val detail = t.message?.takeIf { it.isNotBlank() } ?: t.javaClass.simpleName
            onFailure(OpalLocalePolicy.pick(vi = "Lỗi tra cứu trạng thái ($detail)", en = "Status query error ($detail)"))
        } finally {
            conn?.disconnect()
        }
    }

    private fun openGetConnection(urlStr: String): HttpURLConnection =
        (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "OpalDesk-Android-FeedbackClient/1.0")
        }
}
