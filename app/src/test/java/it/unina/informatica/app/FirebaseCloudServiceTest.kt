package it.unina.informatica.app

import it.unina.informatica.app.data.remote.FirebaseCloudService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FirebaseCloudServiceTest {

    @Test
    fun buildsExactFiveKeyFirestoreDocumentMatchingSecurityRules() {
        val sentinelTs = Any()
        val nowMs = 1_798_370_000_000L
        val doc = FirebaseCloudService.buildBackupDocumentMap(
            backupJson = """{"formatVersion":1}""",
            appVersionCode = 10209,
            nowMs = nowMs,
            serverTimestampValue = sentinelTs,
        )

        assertEquals(FirebaseCloudService.REQUIRED_DOCUMENT_KEYS, doc.keys)
        assertEquals(5, doc.size)
        assertEquals(1, doc[FirebaseCloudService.FIELD_SCHEMA_VERSION])
        assertEquals("""{"formatVersion":1}""", doc[FirebaseCloudService.FIELD_BACKUP_JSON])
        assertEquals(nowMs, doc[FirebaseCloudService.FIELD_UPDATED_AT_MS])
        assertEquals(sentinelTs, doc[FirebaseCloudService.FIELD_UPDATED_AT])
        assertEquals(10209, doc[FirebaseCloudService.FIELD_APP_VERSION_CODE])
    }

    @Test
    fun validatesAsciiAndMultiByteUtf8BackupByteLimits() {
        // Exact 262,144 ASCII bytes -> allowed
        val exactAscii = "a".repeat(FirebaseCloudService.MAX_BACKUP_UTF8_BYTES)
        assertEquals(
            FirebaseCloudService.MAX_BACKUP_UTF8_BYTES,
            FirebaseCloudService.validateBackupUtf8Size(exactAscii),
        )

        // 262,145 ASCII bytes -> rejected
        val overAscii = "a".repeat(FirebaseCloudService.MAX_BACKUP_UTF8_BYTES + 1)
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.validateBackupUtf8Size(overAscii)
        }

        // Empty payload -> rejected
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.validateBackupUtf8Size("")
        }

        // 4-byte UTF-8 emoji amplification:
        // 65,536 emoji = 131,072 UTF-16 chars, 262,144 UTF-8 bytes -> allowed
        val emoji = "\uD83C\uDF93" // 🎓 (4 bytes in UTF-8)
        val exactEmoji = emoji.repeat(FirebaseCloudService.MAX_BACKUP_UTF8_BYTES / 4)
        assertEquals(
            FirebaseCloudService.MAX_BACKUP_UTF8_BYTES,
            FirebaseCloudService.validateBackupUtf8Size(exactEmoji),
        )

        // 65,537 emoji = 131,074 UTF-16 chars (<= 262,144 chars), 262,148 UTF-8 bytes (> 262,144) -> rejected
        val overEmoji = emoji.repeat(FirebaseCloudService.MAX_BACKUP_UTF8_BYTES / 4 + 1)
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.validateBackupUtf8Size(overEmoji)
        }
    }

    @Test
    fun enforcesUpdatedAtMsAndAppVersionCodeBounds() {
        val ts = Any()

        // Valid upper/lower bounds
        val minDoc = FirebaseCloudService.buildBackupDocumentMap(
            backupJson = "{}",
            appVersionCode = FirebaseCloudService.MIN_APP_VERSION_CODE,
            nowMs = 1L,
            serverTimestampValue = ts,
        )
        assertEquals(10_000, minDoc[FirebaseCloudService.FIELD_APP_VERSION_CODE])

        val maxDoc = FirebaseCloudService.buildBackupDocumentMap(
            backupJson = "{}",
            appVersionCode = FirebaseCloudService.MAX_APP_VERSION_CODE,
            nowMs = FirebaseCloudService.MAX_UPDATED_AT_MS,
            serverTimestampValue = ts,
        )
        assertEquals(99_999_999, maxDoc[FirebaseCloudService.FIELD_APP_VERSION_CODE])

        // Invalid updatedAtMs
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.buildBackupDocumentMap("{}", 10209, 0L, ts)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.buildBackupDocumentMap("{}", 10209, -5L, ts)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.buildBackupDocumentMap(
                "{}",
                10209,
                FirebaseCloudService.MAX_UPDATED_AT_MS + 1L,
                ts,
            )
        }

        // Invalid appVersionCode
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.buildBackupDocumentMap("{}", 9_999, 1000L, ts)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FirebaseCloudService.buildBackupDocumentMap("{}", 100_000_000, 1000L, ts)
        }
    }
}
