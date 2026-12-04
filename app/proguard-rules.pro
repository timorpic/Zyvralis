# gomobile bindings are resolved by JNI from the native core; renaming or
# stripping them breaks every Core.* call. The AAR ships the same rule, kept
# here as documentation of the generated package.
-keep class cool.swise.hoplink.bridge.core.** { *; }
# gomobile's JNI support looks these up by literal name (Seq.getRef & co.).
-keep class go.** { *; }

# kotlinx.serialization reads @Serializable metadata reflectively.
-keepattributes *Annotation*, InnerClasses, Signature

# SnakeYAML's optional JavaBean introspection path targets APIs absent on Android.
-dontwarn java.beans.**
