package io.github.artcraftandroid.capcraft.update

fun main() {
    val policy = UpdateCheckPolicy()
    var passed = 0
    fun verify(msg: String, value: Boolean) { check(value) { "FAIL $msg" }; println("PASS $msg"); passed++ }
    verify("cold launch checks immediately", policy.start(0, false))
    verify("no concurrent automatic checks", !policy.start(1, false))
    verify("no concurrent manual checks", !policy.start(1, true))
    policy.finish()
    verify("immediate resume coalesced", !policy.start(200, false))
    verify("manual bypasses gap", policy.start(200, true))
    policy.finish()
    verify("foreground resume after minimum gap checks", policy.start(20_200, false))
    policy.finish()
    verify("active home interval checks", policy.start(20_200 + UpdateCheckPolicy.HOME_CHECK_INTERVAL_MS, false))
    policy.finish()
    verify("new version offered without dismissal", policy.shouldOffer(8152, 120_000, false))
    policy.dismiss(8152, 120_000)
    verify("dismissed version not spammed", !policy.shouldOffer(8152, 120_001, false))
    verify("newer version bypasses dismissal", policy.shouldOffer(8162, 120_002, false))
    verify("manual reopens dismissed offer", policy.shouldOffer(8152, 120_003, true))
    verify("reminder after 30 minutes", policy.shouldOffer(8152, 120_000 + UpdateCheckPolicy.LATER_REMINDER_MS, false))
    val nextLaunch = UpdateCheckPolicy()
    verify("cold launch clears previous dismissal", nextLaunch.shouldOffer(8152, 10, false))
    verify("cold launch clears previous throttle", nextLaunch.start(10, false))
    println("$passed automatic update scheduling checks passed")
}
