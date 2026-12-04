package com.opencloudgaming.opennow

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAuthRefreshTest {
    @Test
    fun legacySessionTriesBothKnownAuthClients() {
        assertEquals(
            listOf("browser-client", "device-client"),
            authenticationRefreshClientIds(
                savedClientId = null,
                browserClientId = "browser-client",
                deviceClientId = "device-client",
            ),
        )
    }

    @Test
    fun savedAuthClientIsTriedFirstWithoutDuplicates() {
        assertEquals(
            listOf("device-client", "browser-client"),
            authenticationRefreshClientIds(
                savedClientId = "device-client",
                browserClientId = "browser-client",
                deviceClientId = "device-client",
            ),
        )
    }

    @Test
    fun freshAccessAndClientTokensDoNotNeedBackgroundRefresh() {
        val now = 1_000_000L
        val tokens = tokens(
            expiresAt = now + TOKEN_REFRESH_WINDOW_MS + 1L,
            clientTokenExpiresAt = now + CLIENT_TOKEN_REFRESH_WINDOW_MS + 1L,
        )

        assertFalse(tokens.needsBackgroundRefresh(now))
    }

    @Test
    fun accessTokenInsideRefreshWindowNeedsBackgroundRefresh() {
        val now = 1_000_000L
        val tokens = tokens(
            expiresAt = now + TOKEN_REFRESH_WINDOW_MS - 1L,
            clientTokenExpiresAt = now + CLIENT_TOKEN_REFRESH_WINDOW_MS + 1L,
        )

        assertTrue(tokens.needsBackgroundRefresh(now))
    }

    @Test
    fun missingOrExpiringClientTokenNeedsBackgroundRefresh() {
        val now = 1_000_000L
        val missingClientToken = tokens(
            expiresAt = now + TOKEN_REFRESH_WINDOW_MS + 1L,
            clientToken = null,
            clientTokenExpiresAt = null,
        )
        val expiringClientToken = tokens(
            expiresAt = now + TOKEN_REFRESH_WINDOW_MS + 1L,
            clientTokenExpiresAt = now + CLIENT_TOKEN_REFRESH_WINDOW_MS - 1L,
        )

        assertTrue(missingClientToken.needsBackgroundRefresh(now))
        assertTrue(expiringClientToken.needsBackgroundRefresh(now))
    }

    @Test
    fun launchUsesTokensReloadedFromBackgroundRefresh() = runTest {
        val staleUiSession = session("expired-ui-token")
        val persistedSession = session("current-worker-token").let {
            it.copy(tokens = it.tokens.copy(expiresAt = Long.MAX_VALUE))
        }

        val result = authSessionForLaunch(
            expected = staleUiSession,
            load = { persistedSession },
            refresh = { error("Fresh saved tokens must not cause a network refresh") },
        )

        assertSame(persistedSession, result)
    }

    @Test
    fun launchRefreshesOnlyInsideExistingExpiryWindow() = runTest {
        val now = 1_000_000L
        val expected = session("saved-token")
        var refreshCalls = 0
        for ((remainingMs, shouldRefresh) in listOf(
            TOKEN_REFRESH_WINDOW_MS + 1L to false,
            TOKEN_REFRESH_WINDOW_MS to false,
            TOKEN_REFRESH_WINDOW_MS - 1L to true,
            0L to true,
        )) {
            val saved = expected.copy(tokens = expected.tokens.copy(expiresAt = now + remainingMs))
            val before = refreshCalls
            authSessionForLaunch(
                expected = expected,
                load = { saved },
                refresh = { refreshCalls++; saved },
                nowMs = now,
            )
            assertEquals(if (shouldRefresh) 1 else 0, refreshCalls - before)
        }
    }

    @Test
    fun launchDoesNotFallBackToStaleTokensWhenRefreshFails() = runTest {
        val failure = IllegalStateException("Token refresh failed")

        val thrown = runCatching {
            authSessionForLaunch(session("stale-token"), load = { session("expired-token") }, refresh = { throw failure })
        }.exceptionOrNull()

        assertSame(failure, thrown)
    }

    @Test
    fun launchRejectsSignOutAndAccountOrProviderSwitchDuringRefresh() = runTest {
        val expected = session("stale-token")
        val switchedUser = expected.copy(user = expected.user.copy(userId = "other-user"))
        val switchedProvider = expected.copy(provider = expected.provider.copy(idpId = "other-provider"))

        for (restored in listOf(null, switchedUser, switchedProvider)) {
            val failure = runCatching {
                authSessionForLaunch(expected, load = { expected }, refresh = { restored })
            }.exceptionOrNull()

            assertTrue(failure is IllegalStateException)
            val loadFailure = runCatching {
                authSessionForLaunch(expected, load = { restored }, refresh = { error("Must not refresh another account") })
            }.exceptionOrNull()
            assertTrue(loadFailure is IllegalStateException)
        }
    }

    @Test
    fun launchRefreshPropagatesCancellation() = runTest {
        val cancellation = CancellationException("cancelled")

        val thrown = runCatching {
            authSessionForLaunch(session("stale-token"), load = { session("expired-token") }, refresh = { throw cancellation })
        }.exceptionOrNull()

        assertSame(cancellation, thrown)
    }

    @Test
    fun catalog401RetriesOnceWithRefreshedTokenForSameAccount() = runTest {
        val initial = session("stale-token")
        // Real GFN refresh rotates the id token used for catalog GraphQL requests.
        val refreshed = session("fresh-token").copy(
            tokens = session("fresh-token").tokens.copy(idToken = "fresh-id-token"),
        )
        var refreshCalls = 0
        val seenTokens = mutableListOf<String>()

        val result = retryGfnCatalogUnauthorized(
            session = initial,
            refresh = {
                refreshCalls += 1
                refreshed
            },
        ) { token ->
            seenTokens += token
            if (token == "id-token") {
                throw GfnGraphQlUnauthorizedException("401")
            }
            "ok:$token"
        }

        assertEquals(1, refreshCalls)
        assertEquals("ok:fresh-id-token", result)
    }

    @Test
    fun catalog401StopsWhenRefreshReturnsUnchangedToken() = runTest {
        val initial = session("stale-token")
        val failure = GfnGraphQlUnauthorizedException("401")

        val thrown = runCatching {
            retryGfnCatalogUnauthorized(initial, refresh = { initial }) {
                throw failure
            }
        }.exceptionOrNull()

        assertSame(failure, thrown)
    }

    private fun session(accessToken: String): AuthSession = AuthSession(
        provider = LoginProvider(
            idpId = "test-idp",
            code = "test-provider",
            displayName = "Test Provider",
            streamingServiceUrl = "https://example.com/streaming",
        ),
        tokens = tokens(
            expiresAt = 0L,
            clientToken = "client-$accessToken",
            clientTokenExpiresAt = 0L,
        ).copy(accessToken = accessToken),
        user = AuthUser(
            userId = "test-user",
            displayName = "Test User",
        ),
    )

    private fun tokens(
        expiresAt: Long,
        clientToken: String? = "client-token",
        clientTokenExpiresAt: Long?,
    ): AuthTokens = AuthTokens(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        idToken = "id-token",
        expiresAt = expiresAt,
        clientToken = clientToken,
        clientTokenExpiresAt = clientTokenExpiresAt,
    )
}
