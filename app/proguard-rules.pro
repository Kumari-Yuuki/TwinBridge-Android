# TwinBridge Android R8 / ProGuard rules

# Preserve @Keep annotations and annotated entry points
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}

# Preserve Shizuku API, Provider, and Binder IPC interfaces
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-keep class * implements android.os.IInterface { *; }
-keep class com.hyperion3.android.shizuku.IInputInjector { *; }
-keep class com.hyperion3.android.shizuku.IInputInjector$** { *; }
-keep class com.hyperion3.android.shizuku.InputInjectorService {
    public <init>();
    public *;
}

# Preserve Kotlin metadata & attributes used by coroutines and reflection
-keep class kotlin.Metadata { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Preserve Kotlin Coroutines service loaders
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler
-dontwarn kotlinx.coroutines.**

# Reflection on Android InputManagerGlobal / InputManager hidden APIs inside Shizuku UserService
-dontwarn android.hardware.input.InputManagerGlobal
-dontwarn android.os.ServiceManager
