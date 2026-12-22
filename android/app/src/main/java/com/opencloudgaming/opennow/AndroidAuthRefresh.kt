package com.opencloudgaming.opennow

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

private const val AUTH_REFRESH_WORK_NAME = "opennow-auth-token-refresh"
private const val AUTH_REFRESH_LOG_TAG = "NanaPlayAuthRefresh"
private const val AUTH_REFRESH_INTERVAL_MINUTES = 15L
private const val AUTH_REFRESH_FLEX_MINUTES = 5L
private const val AUTH_REFRESH_BACKOFF_MINUTES = 5L
private const val AUTH_REFRESH_NEEDS_RELOGIN_KEY = "auth_refresh_needs_relogin"

private val AUTH_REFRESH_HTTP_CODE_REGEX = Regex("""failed \((\d{3})\)""", RegexOption.IGNORE_CASE)

internal fun isPermanentAuthRefreshFailure(error: Throwable?): Boolean {
    if (error == null || error is TransientAuthRefreshException) return false
    if (error is AuthRefreshHttpException) return error.isPermanentCredentialRejection
    val message = error.message.orEmpty()
    if (message.contains("invalid_grant", ignoreCase = true) ||
        message.contains("log in again", ignoreCase = true)
    ) {
        return true
    }
    val statusCode = AUTH_REFRESH_HTTP_CODE_REGEX.find(message)?.groupValues?.getOrNull(1)?.toIntOrNull()
    return statusCode != null && statusCode in setOf(400, 401, 403)
}

internal fun AuthTokens.needsBackgroundRefresh(nowMs: Long = System.currentTimeMillis()): Boolean =
    expiresAt - nowMs < TOKEN_REFRESH_WINDOW_MS ||
        clientToken.isNullOrBlank() ||
        clientTokenExpiresAt == null ||
        clientTokenExpiresAt - nowMs < CLIENT_TOKEN_REFRESH_WINDOW_MS

internal fun authenticationRefreshClientIds(
    savedClientId: String?,
    browserClientId: String,
    deviceClientId: String,
): List<String> =
    listOfNotNull(
        savedClientId?.takeIf(String::isNotBlank),
        browserClientId,
        deviceClientId,
    ).distinct()

internal fun AuthSession?.isSameAuthAccount(expected: AuthSession): Boolean =
    this != null &&
        user.userId == expected.user.userId &&
        provider.idpId == expected.provider.idpId &&
        provider.code == expected.provider.code

internal fun AuthSession.gfnRequestToken(): String =
    tokens.idToken ?: tokens.accessToken

internal suspend fun <T> retryGfnCatalogUnauthorized(
    session: AuthSession,
    refresh: suspend (AuthSession) -> AuthSession?,
    request: suspend (String) -> T,
): T {
    val token = session.gfnRequestToken()
    try {
        return request(token)
    } catch (rejected: GfnGraphQlUnauthorizedException) {
        val refreshed = try {
            refresh(session)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            throw rejected
        }
        if (refreshed == null || !refreshed.isSameAuthAccount(session)) throw rejected
        val newToken = refreshed.gfnRequestToken()
        if (newToken == token) throw rejected
        return request(newToken)
    }
}

/** Reload WorkManager's saved tokens; only invoke refresh inside the existing expiry window. */
internal suspend fun authSessionForLaunch(
    expected: AuthSession,
    load: () -> AuthSession?,
    refresh: suspend () -> AuthSession?,
    nowMs: Long = System.currentTimeMillis(),
): AuthSession {
    fun checked(session: AuthSession?): AuthSession {
        checkNotNull(session) { "Please log in again before starting a game." }
        check(session.user.userId == expected.user.userId && session.provider.idpId == expected.provider.idpId) {
            "The signed-in account changed. Start the game again."
        }
        return session
    }
    val saved = checked(load())
    return if (saved.tokens.expiresAt - nowMs < TOKEN_REFRESH_WINDOW_MS) checked(refresh()) else saved
}

internal object AndroidAuthRefreshScheduler {
    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequest.Builder(
            AndroidAuthRefreshWorker::class.java,
            AUTH_REFRESH_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
            AUTH_REFRESH_FLEX_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                AUTH_REFRESH_BACKOFF_MINUTES,
                TimeUnit.MINUTES,
            )
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            AUTH_REFRESH_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}

internal class AndroidAuthRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val application = applicationContext as OpenNowApplication
        val authStore = application.authStore
        val activeSession = authStore.reload().let { state ->
            state.sessions.firstOrNull { it.user.userId == state.activeUserId }
                ?: state.sessions.firstOrNull()
        } ?: return Result.success()
        if (!activeSession.tokens.needsBackgroundRefresh()) return Result.success()

        return runCatching {
            val refreshed = application.authRepository.restore(
                throwOnRefreshFailure = true,
                removeExpiredSessionOnFailure = false,
            )
            if (refreshed?.tokens?.needsBackgroundRefresh() == true) {
                Result.retry()
            } else {
                // Refresh worked: any earlier "must log in again" flag is stale.
                clearRefreshNeedsRelogin()
                Result.success()
            }
        }.getOrElse { error ->
            if (error is kotlinx.coroutines.CancellationException) {
                // Worker cancelled by WorkManager: not a refresh failure — never retry() on it.
                throw error
            }
            if (isPermanentRefreshFailure(error)) {
                // The refresh token is dead (revoked/expired/invalid_grant): retrying every
                // 15 minutes forever will never succeed. Stop the worker and flag the app
                // so it can ask the user to log in again.
                Log.w(AUTH_REFRESH_LOG_TAG, "Background token refresh failed permanently; user must log in again", error)
                markNeedsRelogin()
                Result.success()
            } else {
                Log.w(AUTH_REFRESH_LOG_TAG, "Background token refresh failed; retrying", error)
                Result.retry()
            }
        }
    }

    /**
     * A refresh failure is permanent when the server rejected the credentials themselves
     * (HTTP 400/401/403 / invalid_grant / "log in again") rather than a transient network,
     * timeout (408), rate-limit (429), or 5xx problem. Permanent failures must NOT be retried.
     */
    internal fun isPermanentRefreshFailure(error: Throwable?): Boolean =
        isPermanentAuthRefreshFailure(error)

    /** Records that the stored credentials are dead and the user must log in again. */
    private fun markNeedsRelogin() {
        applicationContext.getSharedPreferences(AUTH_REFRESH_WORK_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(AUTH_REFRESH_NEEDS_RELOGIN_KEY, true)
            .apply()
    }

    /**
     * Clears the needs-relogin flag. Called when a background refresh succeeds: a
     * successful refresh proves the stored tokens are valid again (e.g. the user
     * logged back in interactively), so any earlier permanent-failure flag is stale.
     */
    fun clearRefreshNeedsRelogin() {
        applicationContext.getSharedPreferences(AUTH_REFRESH_WORK_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(AUTH_REFRESH_NEEDS_RELOGIN_KEY)
            .apply()
    }

    companion object {
        /**
         * Consumed by the app on startup: true when a background refresh previously
         * failed permanently and the user must log in again.
         */
        fun consumeBackgroundRefreshNeedsRelogin(context: Context): Boolean {
            val prefs = context.getSharedPreferences(AUTH_REFRESH_WORK_NAME, Context.MODE_PRIVATE)
            val needsRelogin = prefs.getBoolean(AUTH_REFRESH_NEEDS_RELOGIN_KEY, false)
            if (needsRelogin) prefs.edit().remove(AUTH_REFRESH_NEEDS_RELOGIN_KEY).apply()
            return needsRelogin
        }
    }
}
