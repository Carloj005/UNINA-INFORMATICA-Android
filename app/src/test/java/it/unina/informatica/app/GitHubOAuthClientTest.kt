package it.unina.informatica.app

import it.unina.informatica.app.data.remote.GitHubOAuthClient
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubOAuthClientTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun trustsOnlyHttpsGistGithubusercontentRawUrls() {
        assertTrue(
            GitHubOAuthClient.isTrustedGistRawUrl(
                "https://gist.githubusercontent.com/Carloj005/abc123/raw/def456/unina_informatica_backup.json"
            )
        )
        assertFalse(
            GitHubOAuthClient.isTrustedGistRawUrl(
                "http://gist.githubusercontent.com/Carloj005/abc123/raw/unina_informatica_backup.json"
            )
        )
        assertFalse(
            GitHubOAuthClient.isTrustedGistRawUrl(
                "https://evil.example.com/gist.githubusercontent.com/backup.json"
            )
        )
        assertFalse(
            GitHubOAuthClient.isTrustedGistRawUrl(
                "https://gist.githubusercontent.com.evil.com/backup.json"
            )
        )
        assertFalse(
            GitHubOAuthClient.isTrustedGistRawUrl(
                "https://gist.githubusercontent.com@evil.com/backup.json"
            )
        )
        assertFalse(GitHubOAuthClient.isTrustedGistRawUrl(""))
        assertFalse(GitHubOAuthClient.isTrustedGistRawUrl("not a url"))
    }

    @Test
    fun parsesOAuthPollResponsesAndHandlesTransientHtmlErrorsGracefully() {
        val html502 = "<html><body><h1>502 Bad Gateway</h1></body></html>"
        assertEquals(
            GitHubOAuthClient.PollResult.Pending,
            GitHubOAuthClient.parsePollResponse(502, html502, json),
        )
        assertEquals(
            GitHubOAuthClient.PollResult.Pending,
            GitHubOAuthClient.parsePollResponse(503, "Service Unavailable", json),
        )

        val err400 = GitHubOAuthClient.parsePollResponse(400, "<html>Bad Request</html>", json)
        assertTrue(err400 is GitHubOAuthClient.PollResult.Error)
        assertTrue((err400 as GitHubOAuthClient.PollResult.Error).message.contains("HTTP 400"))

        val auth = GitHubOAuthClient.parsePollResponse(200, """{"access_token":"gho_test_token"}""", json)
        assertEquals(GitHubOAuthClient.PollResult.Authorized("gho_test_token"), auth)

        assertEquals(
            GitHubOAuthClient.PollResult.Pending,
            GitHubOAuthClient.parsePollResponse(200, """{"error":"authorization_pending"}""", json),
        )
        assertEquals(
            GitHubOAuthClient.PollResult.SlowDown(12),
            GitHubOAuthClient.parsePollResponse(200, """{"error":"slow_down","interval":12}""", json),
        )

        val denied = GitHubOAuthClient.parsePollResponse(200, """{"error":"access_denied"}""", json)
        assertTrue(denied is GitHubOAuthClient.PollResult.Error)
        assertTrue((denied as GitHubOAuthClient.PollResult.Error).message.contains("annullata", ignoreCase = true))

        val expired = GitHubOAuthClient.parsePollResponse(200, """{"error":"expired_token"}""", json)
        assertTrue(expired is GitHubOAuthClient.PollResult.Error)
        assertTrue((expired as GitHubOAuthClient.PollResult.Error).message.contains("scaduto", ignoreCase = true))
    }
}
