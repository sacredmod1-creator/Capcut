// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.update

import org.json.JSONObject
import java.net.URI

internal const val STUDIO_PACKAGE = "org.emocut.motion"
internal const val STUDIO_CERT = "9c45fe825bf5dde1eae67c11307ddc4621f68f0d8396262d9696006da949550d"
internal const val RELEASE_ROOT = "https://github.com/sacredmod1-creator/Capcut/releases"
internal const val UPDATE_FEED = "$RELEASE_ROOT/latest/download/emocut-update.json"
internal const val MAX_APK_BYTES = 250L * 1024 * 1024
internal const val MAX_MANIFEST_BYTES = 32 * 1024

internal data class UpdateManifest(
    val version: String, val code: Long, val size: Long, val sha256: String,
    val url: String, val notes: String,
) {
    fun isUpgradeFrom(installedCode: Long): Boolean = code > installedCode

    companion object {
        fun parse(text: String): UpdateManifest {
            require(text.toByteArray(Charsets.UTF_8).size <= MAX_MANIFEST_BYTES)
            val j = JSONObject(text)
            require(j.keys().asSequence().toSet() == setOf("schema", "package", "abi", "certificateSha256", "versionName", "versionCode", "size", "sha256", "url", "notes"))
            fun string(key: String): String = j.get(key) as? String ?: error("Invalid $key")
            fun number(key: String): Long = when (val value = j.get(key)) {
                is Int -> value.toLong()
                is Long -> value
                else -> error("Invalid $key")
            }
            require(number("schema") == 1L && string("package") == STUDIO_PACKAGE)
            require(string("abi") == "arm64-v8a" && string("certificateSha256") == STUDIO_CERT)
            val version = string("versionName")
            val code = number("versionCode")
            require(code == studioVersionCode(version))
            val size = number("size")
            require(size in 1..MAX_APK_BYTES)
            val hash = string("sha256")
            require(hash.matches(Regex("[0-9a-f]{64}")))
            val url = string("url")
            require(url == "$RELEASE_ROOT/download/emocut-v$version/EmoCut-Studio-$version-Signed.apk")
            val notes = string("notes")
            require(notes.isNotBlank() && notes.length <= 4000 && notes.none { it.code < 32 && it != '\n' && it != '\t' })
            return UpdateManifest(version, code, size, hash, url, notes)
        }
    }
}

/** Stable releases reserve ordinal 99; beta 1–98 can never alias a stable release. */
internal fun studioVersionCode(version: String): Long {
    val match = requireNotNull(Regex("(0|[1-9][0-9]{0,2})\\.(0|[1-9][0-9]?)\\.(0|[1-9][0-9]?)(?:-beta(?:\\.([1-9][0-9]?))?)?").matchEntire(version))
    val (major, minor, patch, prerelease) = match.destructured
    val n = if ("-beta" !in version) 99 else prerelease.toIntOrNull() ?: 1
    require(n in 1..98 || n == 99 && "-beta" !in version)
    return (((major.toLong() * 100 + minor.toLong()) * 100 + patch.toLong()) * 1000 + n * 10 + 2)
        .also { require(it in 1..2_100_000_000L) }
}

internal fun trustedDownloadUri(uri: URI): Boolean =
    uri.scheme == "https" && uri.userInfo == null && uri.port in setOf(-1, 443) &&
        uri.host in setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com", "github-releases.githubusercontent.com") &&
        uri.fragment == null
