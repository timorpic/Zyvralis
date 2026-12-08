# gomobile bindings are resolved by JNI from the native core; renaming or
# stripping them breaks every Core.* call. The AAR ships the same rule, kept
# here as documentation of the generated package.
-keep class cool.swise.zyvralis.bridge.core.** { *; }
# gomobile's JNI support looks these up by literal name (Seq.getRef & co.).
-keep class go.** { *; }
# The native core calls back into these implementations through the generated
# proxies; keep the members that satisfy the Go interfaces.
-keep class * implements cool.swise.zyvralis.bridge.core.Callbacks { *; }
-keep class * implements cool.swise.zyvralis.bridge.core.LogSink { *; }
-keep class * implements cool.swise.zyvralis.bridge.core.AppResolver { *; }

# kotlinx.serialization reads @Serializable metadata reflectively.
-keepattributes *Annotation*, InnerClasses, Signature

# SnakeYAML's optional JavaBean introspection path targets APIs absent on Android.
-dontwarn java.beans.**
