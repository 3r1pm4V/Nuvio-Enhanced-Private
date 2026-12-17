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
# Resource shrinking is enabled alongside compactDebugApk while preserving
# dynamic CS3 DEX keep rules above.

# Android lacks these desktop-only JavaBeans and Dynalink classes. R8 reports
# references in optional Jackson Java7Support and Rhino desktop optimizer/
# JavaBeans JSON conversion paths. Keep existing Android runtime behavior;
# these specific warnings do not introduce or implement the missing APIs.
# Do not enable Rhino JVM optimizer on Android; test CS3 providers after install.
-dontwarn java.beans.BeanDescriptor
-dontwarn java.beans.BeanInfo
-dontwarn java.beans.ConstructorProperties
-dontwarn java.beans.IntrospectionException
-dontwarn java.beans.Introspector
-dontwarn java.beans.PropertyDescriptor
-dontwarn java.beans.Transient
-dontwarn jdk.dynalink.CallSiteDescriptor
-dontwarn jdk.dynalink.DynamicLinker
-dontwarn jdk.dynalink.DynamicLinkerFactory
-dontwarn jdk.dynalink.NamedOperation
-dontwarn jdk.dynalink.Namespace
-dontwarn jdk.dynalink.NamespaceOperation
-dontwarn jdk.dynalink.Operation
-dontwarn jdk.dynalink.RelinkableCallSite
-dontwarn jdk.dynalink.StandardNamespace
-dontwarn jdk.dynalink.StandardOperation
-dontwarn jdk.dynalink.linker.GuardedInvocation
-dontwarn jdk.dynalink.linker.GuardingDynamicLinker
-dontwarn jdk.dynalink.linker.LinkRequest
-dontwarn jdk.dynalink.linker.LinkerServices
-dontwarn jdk.dynalink.linker.TypeBasedGuardingDynamicLinker
-dontwarn jdk.dynalink.linker.support.CompositeTypeBasedGuardingDynamicLinker
-dontwarn jdk.dynalink.linker.support.Guards
-dontwarn jdk.dynalink.support.ChainedCallSite
