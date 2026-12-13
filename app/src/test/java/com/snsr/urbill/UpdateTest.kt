package com.snsr.urbill

import com.snsr.urbill.data.AnnouncementStore
import com.snsr.urbill.data.UpdateCenter
import com.snsr.urbill.data.UpdateInfo
import com.snsr.urbill.model.Announcement
import org.junit.Assert.*
import org.junit.Test

class UpdateTest {

    private fun validUpdate() = UpdateInfo(
        versionCode = 6,
        versionName = "1.5",
        apkUrl = "https://github.com/itzSNSR/URbill/releases/download/v1.5/URbill.apk",
        releaseUrl = "https://github.com/itzSNSR/URbill/releases/tag/v1.5",
        notes = "Fixes",
        packageName = "com.snsr.urbill",
        sha256 = "a".repeat(64),
        sizeBytes = 25_000_000
    )

    @Test
    fun manifestSchemaAndLinksAreValidated() {
        val raw = """{"versionCode":6,"versionName":"1.5","apkUrl":"https://github.com/itzSNSR/URbill/releases/download/v1.5/a.apk","releaseUrl":"https://github.com/itzSNSR/URbill/releases","packageName":"com.snsr.urbill","sha256":"${"a".repeat(64)}","sizeBytes":25000000}"""
        val update = requireNotNull(UpdateCenter.parseManifest(raw))
        assertNull(UpdateCenter.manifestError(update))
        assertTrue(UpdateCenter.safeHttps(update.apkUrl, setOf("github.com")))
        assertFalse(UpdateCenter.safeHttps("http://github.com/a.apk", setOf("github.com")))
        assertFalse(UpdateCenter.safeHttps("https://evil.example/a.apk", setOf("github.com")))
        assertFalse(UpdateCenter.safeHttps("https://user@github.com/a.apk", setOf("github.com")))
    }

    /** GitHub redirects a release download to a signed CDN address; that host must be accepted. */
    @Test
    fun releaseAssetRedirectHostIsAccepted() {
        val cdn = "https://release-assets.githubusercontent.com/github-production-release-asset/1/a.apk?sp=r"
        assertTrue(UpdateCenter.safeHttps(cdn, setOf("release-assets.githubusercontent.com")))
        val legacy = "https://objects.githubusercontent.com/github-production-release-asset/1/a.apk"
        assertTrue(UpdateCenter.safeHttps(legacy, setOf("objects.githubusercontent.com")))
        assertFalse(UpdateCenter.safeHttps("https://evil.githubusercontent.com/a.apk", setOf("release-assets.githubusercontent.com")))
        assertFalse(UpdateCenter.safeHttps(cdn.replace("https://", "http://"), setOf("release-assets.githubusercontent.com")))
        assertNull(UpdateCenter.manifestError(validUpdate().copy(apkUrl = cdn)))
    }

    @Test
    fun invalidUpdatesAreRejectedBeforeAnyDownload() {
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(versionCode = 0)))
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(versionName = "")))
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(apkUrl = "https://evil.example/a.apk")))
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(sha256 = "abc")))
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(sizeBytes = -1)))
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(packageName = "bad name")))
        assertNotNull(UpdateCenter.manifestError(validUpdate().copy(minVersionCode = 9)))
        assertNull(UpdateCenter.parseManifest("not json"))
    }

    @Test
    fun eligibilityDistinguishesDebugAndProduction() {
        val update = validUpdate()
        assertEquals("This phone already has this version or newer.", UpdateCenter.eligibility("com.snsr.urbill", 6, update))
        assertTrue(UpdateCenter.eligibility("com.snsr.urbill.debug", 4, update)!!.contains("testing build"))
        assertTrue(UpdateCenter.eligibility("com.snsr.urbill", 4, update.copy(packageName = ""))!!.contains("package name"))
        assertTrue(UpdateCenter.eligibility("com.snsr.urbill", 4, update.copy(packageName = "other.app"))!!.contains("not for this app"))
        assertTrue(UpdateCenter.eligibility("com.snsr.urbill", 4, update.copy(apkUrl = ""))!!.contains("No APK"))
        assertTrue(UpdateCenter.eligibility("com.snsr.urbill", 4, update.copy(sha256 = ""))!!.contains("SHA-256"))
        assertTrue(UpdateCenter.eligibility("com.snsr.urbill", 4, update.copy(sizeBytes = 0))!!.contains("size"))
        assertNull(UpdateCenter.eligibility("com.snsr.urbill", 4, update))
    }

    @Test
    fun announcementsAreSanitisedAndDeduplicated() {
        val raw = """
            [
              {"id":"a-1","title":"Hello","body":"Body","publishedAt":2,"level":"warning","link":"https://github.com/itzSNSR/URbill"},
              {"id":"a-1","title":"Repeat","body":"Body","publishedAt":1},
              {"id":"a-2","title":"Future","body":"Body","minVersionCode":99},
              {"id":"a 3","title":"Bad id","body":"Body"},
              {"id":"a-4","title":"","body":"Body"},
              {"id":"a-5","title":"Old","body":"Body","publishedAt":1,"minVersionCode":0,"level":"weird","link":"http://evil.example"}
            ]
        """.trimIndent()
        val items = requireNotNull(AnnouncementStore.parse(raw, installedCode = 4))
        assertEquals(2, items.size)
        assertEquals("a-1", items[0].id)
        assertEquals("warning", items[0].level)
        assertEquals("https://github.com/itzSNSR/URbill", items[0].link)
        assertEquals("a-5", items[1].id)
        assertEquals("info", items[1].level)
        assertNull(items[1].link)
    }

    @Test
    fun announcementEnvelopeAndEmptyListWork() {
        val envelope = """{"announcements":[{"id":"x","title":"T","body":"B"}]}"""
        assertEquals("x", requireNotNull(AnnouncementStore.parse(envelope, 1)).single().id)
        assertEquals(emptyList<Announcement>(), AnnouncementStore.parse("[]", 1))
        assertEquals(emptyList<Announcement>(), AnnouncementStore.parse("{}", 1))
    }
}
