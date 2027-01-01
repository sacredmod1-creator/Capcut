# UniFFI's Kotlin bindings reach the Rust library through JNA, which finds the bindings' native
# functions and structures by reflection: keep both.
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class io.github.artcraftandroid.capcraft.core.** { *; }
# The JNI entry point the native library names: Java_io_github_artcraftandroid_capcraft_NativeContext_init
-keep class io.github.artcraftandroid.capcraft.NativeContext { native <methods>; }
-dontwarn java.awt.**

# JSch loads the pinned relay's JCE algorithms and auth implementations by
# class name. Preserve those classes in release builds; no optional desktop
# logging, agents, Kerberos or Bouncy Castle provider is configured.
-keep class com.jcraft.jsch.jce.** { *; }
-keep class com.jcraft.jsch.DHEC256 { *; }
-keep class com.jcraft.jsch.DHG14256 { *; }
-keep class com.jcraft.jsch.UserAuthNone { *; }
-keep class com.jcraft.jsch.UserAuthPassword { *; }
-dontwarn org.bouncycastle.**
-dontwarn org.ietf.jgss.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.slf4j.**
-dontwarn org.newsclub.net.unix.**
-dontwarn com.sun.jna.platform.win32.**
