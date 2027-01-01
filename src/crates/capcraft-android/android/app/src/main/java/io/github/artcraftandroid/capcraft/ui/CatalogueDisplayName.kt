// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui

import java.util.Locale

private val packageSlug=Regex("[a-z0-9]+(?:-[a-z0-9]+)*")

/** Keep stable engine/package IDs in documents and commands, never as a
 * substitute for a missing presentation label. Preserve real package names
 * and user-entered metadata exactly; only fallback labels are generated. */
internal fun catalogueDisplayName(id:String,displayName:String?):String {
    if(!displayName.isNullOrBlank()&&displayName!=id)return displayName
    val slug=when {
        id.startsWith("capcraft.") -> id.removePrefix("capcraft.")
        id.startsWith("concat.") -> id.removePrefix("concat.")
        id.startsWith("user.") -> return "Custom effect"
        else -> return "Unavailable effect"
    }
    if(!slug.matches(packageSlug)||slug.length>80)return "Unavailable effect"
    return slug.split('-').joinToString(" "){word->
        word.substring(0,1).uppercase(Locale.ROOT)+word.substring(1)
    }
}
