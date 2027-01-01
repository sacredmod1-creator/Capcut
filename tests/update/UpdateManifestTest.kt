package io.github.artcraftandroid.capcraft.update

import org.json.JSONObject
import java.net.URI

fun main() {
    var count = 0
    fun pass(description: String, expected: Boolean, action: () -> Boolean) {
        check(runCatching(action).getOrDefault(false) == expected) { "FAIL $description" }
        println("PASS $description")
        count++
    }
    val valid = JSONObject().apply {
        put("schema", 1)
        put("package", STUDIO_PACKAGE)
        put("abi", "arm64-v8a")
        put("certificateSha256", STUDIO_CERT)
        put("versionName", "0.0.8-beta.14")
        put("versionCode", 8142)
        put("size", 104885029)
        put("sha256", "a".repeat(64))
        put("url", "$RELEASE_ROOT/download/emocut-v0.0.8-beta.14/EmoCut-Studio-0.0.8-beta.14-Signed.apk")
        put("notes", "New effects\nUpdate dialog")
    }
    fun variant(key: String, value: Any) = JSONObject(valid.toString()).put(key, value).toString()
    pass("valid manifest", true) { UpdateManifest.parse(valid.toString()).code == 8142L }
    fun release(version: String, code: Long): UpdateManifest =
        UpdateManifest.parse(JSONObject(valid.toString()).apply {
            put("versionName", version)
            put("versionCode", code)
            put("url", "$RELEASE_ROOT/download/emocut-v$version/EmoCut-Studio-$version-Signed.apk")
        }.toString())
    pass("1.0.0 stable accepted", true) { release("1.0.0", 10000992L).code == 10000992L }
    pass("exact beta.24 to stable upgrade", true) { release("1.0.0", 10000992L).isUpgradeFrom(studioVersionCode("0.0.8-beta.24")) }
    pass("beta.24 downgrade rejected", false) { release("0.0.8-beta.24", 8242L).isUpgradeFrom(10000992L) }
    pass("same stable version not offered", false) { release("1.0.0", 10000992L).isUpgradeFrom(10000992L) }
    pass("next stable patch upgrade", true) { release("1.0.1", 10001992L).isUpgradeFrom(10000992L) }
    pass("beta.98 lower than stable", true) { studioVersionCode("1.0.0-beta.98") < studioVersionCode("1.0.0") }
    pass("bare beta legacy alias to beta.1", true) { studioVersionCode("1.0.0-beta") == studioVersionCode("1.0.0-beta.1") }
    pass("beta.99 cannot alias stable", false) { release("1.0.0-beta.99", 10000992L); true }
    pass("mislabelled stable code rejected", false) { release("1.0.0", 8242L); true }
    pass("leading zeros rejected", false) { release("01.0.0", 10000992L); true }
    pass("overflowing Android code rejected", false) { studioVersionCode("999.0.0"); true }
    pass("last Android-compatible stable", true) { studioVersionCode("209.99.99") <= 2100000000L }
    pass("invalid minor rejected", false) { studioVersionCode("1.100.0"); true }
    pass("permanent package", true) { STUDIO_PACKAGE == "org.emocut.motion" }
    pass("previous package rejected", false) { UpdateManifest.parse(variant("package", "io.github.sacredmod1creator.emocut.studio.debug")); true }
    pass("strict package", false) { UpdateManifest.parse(variant("package", "wrong")); true }
    pass("strict certificate", false) { UpdateManifest.parse(variant("certificateSha256", "0".repeat(64))); true }
    pass("wrong ABI", false) { UpdateManifest.parse(variant("abi", "x86_64")); true }
    pass("code string rejected", false) { UpdateManifest.parse(variant("versionCode", "8142")); true }
    pass("version mismatch", false) { UpdateManifest.parse(variant("versionCode", 8143)); true }
    pass("overlarge size", false) { UpdateManifest.parse(variant("size", MAX_APK_BYTES + 1)); true }
    pass("negative size", false) { UpdateManifest.parse(variant("size", -1)); true }
    pass("invalid digest", false) { UpdateManifest.parse(variant("sha256", "b".repeat(63))); true }
    pass("untrusted URL", false) { UpdateManifest.parse(variant("url", "https://example.com/file.apk")); true }
    pass("CI candidate blocked", false) { UpdateManifest.parse(variant("url", "$RELEASE_ROOT/download/emocut-v0.0.8-beta.14/CI-CANDIDATE.apk")); true }
    pass("extra fields rejected", false) { UpdateManifest.parse(variant("extra", true)); true }
    pass("control characters rejected", false) { UpdateManifest.parse(variant("notes", "\u0000")); true }
    pass("oversized notes rejected", false) { UpdateManifest.parse(variant("notes", "x".repeat(4001))); true }
    pass("HTTP redirect refused", false) { trustedDownloadUri(URI("http://github.com/file")) }
    pass("userinfo refused", false) { trustedDownloadUri(URI("https://abc@github.com/file")) }
    pass("lookalike refused", false) { trustedDownloadUri(URI("https://release-assets.githubusercontent.com.attacker.example/file")) }
    pass("foreign port refused", false) { trustedDownloadUri(URI("https://github.com:1234/file")) }
    pass("GitHub CDN allowed", true) { trustedDownloadUri(URI("https://release-assets.githubusercontent.com/path?x=1")) }
    println("$count update checks passed")
}
