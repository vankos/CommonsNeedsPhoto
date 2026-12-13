package com.example.commonsneedsphoto.data.upload

import com.example.commonsneedsphoto.data.network.CommonsApiException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CsrfTokenRetryTest {

    @Test
    fun `badtoken fetches a fresh token and repeats the request`() = runBlocking {
        var refreshes = 0
        val retry = CsrfTokenRetry("stale-token") {
            refreshes += 1
            "fresh-token"
        }
        val usedTokens = mutableListOf<String>()

        val result = retry.run { token ->
            usedTokens += token
            if (token == "stale-token") {
                throw CommonsApiException("badtoken", "The CSRF token is stale")
            }
            "uploaded"
        }

        assertEquals("uploaded", result)
        assertEquals(listOf("stale-token", "fresh-token"), usedTokens)
        assertEquals(1, refreshes)
    }

    @Test
    fun `other errors are rethrown without refreshing the token`() = runBlocking {
        var refreshes = 0
        val retry = CsrfTokenRetry("token") {
            refreshes += 1
            "fresh-token"
        }

        val error = runCatching {
            retry.run<Unit> {
                throw CommonsApiException("uploadstash-file-not-found", "The stash is gone")
            }
        }.exceptionOrNull()

        assertEquals("uploadstash-file-not-found", (error as CommonsApiException).code)
        assertEquals(0, refreshes)
    }

    @Test
    fun `a second badtoken is not refreshed again`() = runBlocking {
        var refreshes = 0
        val retry = CsrfTokenRetry("stale-token") {
            refreshes += 1
            "fresh-token"
        }

        val error = runCatching {
            retry.run<Unit> {
                throw CommonsApiException("badtoken", "Still stale")
            }
        }.exceptionOrNull()

        assertEquals("badtoken", (error as CommonsApiException).code)
        assertEquals(1, refreshes)
    }

    @Test
    fun `the refreshed token is reused by later requests`() = runBlocking {
        var refreshes = 0
        val retry = CsrfTokenRetry("stale-token") {
            refreshes += 1
            "fresh-token"
        }
        retry.run<Unit> { token ->
            if (token == "stale-token") {
                throw CommonsApiException("badtoken", "The CSRF token is stale")
            }
        }

        var used = ""
        retry.run { token ->
            used = token
        }

        assertEquals("fresh-token", used)
        assertEquals(1, refreshes)
    }
}
