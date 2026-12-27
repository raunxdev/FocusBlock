# FocusBlock release R8/ProGuard rules
-keep class com.focusblock.service.** { *; }
-keep class com.focusblock.MainActivity { *; }
-keep class com.focusblock.BlockActivity { *; }

# Keep DataStore protobuf/preferences classes
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**
