# Cirrus: what R8 may leave out of the release APK.
#
# Prudent on purpose: SmartTube reads fields and classes by their names (ExoPlayer's manifests, JSON models,
# Android's hidden APIs), and nothing tells it at build time. So nothing is renamed or rewritten, and only the
# parts that no code reaches in the general libraries below are left out. Everything else is kept whole:
# SmartTube, Cirrus, ExoPlayer, leanback, okhttp, gson, retrofit, V8, Cronet, Conscrypt, protobuf...
# A library that is not in this list is kept: a merge can bring a new one without any risk.

-dontobfuscate
-dontoptimize

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable

-keep class !androidx.**,!android.support.**,!kotlin.**,!kotlinx.**,!io.reactivex.**,!rx.**,!com.google.common.**,!com.google.android.material.**,!com.google.android.gms.**,!org.apache.commons.**,!com.google.zxing.**,** { *; }

# Their parts used through names: SmartTube's own copies of leanback and fragment, settings pages.
-keep class androidx.leanback.** { *; }
-keep class androidx.fragment.** { *; }
-keep class androidx.preference.** { *; }

# RxJava 1 and Guava read these fields by their names (sun.misc.Unsafe, AtomicXFieldUpdater).
-keepclassmembers class rx.internal.util.** { <fields>; }
-keepclassmembers class rx.internal.util.unsafe.** { <fields>; }
-keepclassmembers class com.google.common.util.concurrent.** { <fields>; }
-keepclassmembers class com.google.common.cache.** { <fields>; }
-keepclassmembers class com.google.common.hash.** { <fields>; }
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }

# Classes for the build machine only (annotations, optional loggers), absent from Android.
-dontwarn internal.org.jni_zero.**
-dontwarn java.lang.management.**
-dontwarn javax.**
-dontwarn org.codehaus.mojo.**
-dontwarn org.slf4j.**

# Android's own classes, hidden from apps: Cronet looks if they are there.
-dontwarn android.os.SystemProperties
-dontwarn android.util.StatsEvent**
-dontwarn android.util.StatsLog
