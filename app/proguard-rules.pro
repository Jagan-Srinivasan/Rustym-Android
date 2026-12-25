# Rustym R8 rules (release build).

# NewPipeExtractor finds services and parsers by class name and uses reflection.
-keep class org.schabi.newpipe.** { *; }
-keep interface org.schabi.newpipe.** { *; }
-dontwarn org.schabi.newpipe.**
-dontwarn org.mozilla.**
-dontwarn javax.**
-dontwarn java.beans.**

# Keep track models used when reading saved JSON and media items.
-keep class com.rustym.mobile.data.Track { *; }
-keep class com.rustym.mobile.data.Track$* { *; }
