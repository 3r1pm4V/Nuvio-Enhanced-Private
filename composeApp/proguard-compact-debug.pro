# Experimental compact debug: preserve stable JVM names and dynamic ABI.
# The existing full flavour rules already include -dontoptimize.
# Keep code shrinking enabled but no renaming or bytecode optimization.
-dontobfuscate
-dontoptimize

# Downloaded, external CS3 DEX calls into these packages at runtime.
-keep class com.lagradost.cloudstream3.** { *; }
-keep class com.nuvio.app.features.cloudstream.** { *; }
-keep class com.lagradost.nicehttp.** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.coroutines.** { *; }
-keep class kotlinx.datetime.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class retrofit2.** { *; }
-keep class com.google.gson.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keep class org.jsoup.** { *; }
-keep class org.mozilla.javascript.** { *; }
-keep class com.uwetrottmann.tmdb2.** { *; }
-keep class org.schabi.newpipe.** { *; }
-keep class com.fleeksoft.ksoup.** { *; }

# Kotlin serializers, persisted DTOs, native entrypoints and other project
# reflection rules are supplied by proguard-rules.pro and the library AARs.
# Resource shrinking is deliberately disabled until device tests are complete.
