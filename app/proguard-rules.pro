# Preserve line numbers for clean crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep DataStore Preferences & Proto classes
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }

# Keep game domain models, online Firestore models, and OpenGL renderer callbacks
-keep class com.example.game.model.** { *; }
-keep class com.example.game.online.** { *; }
-keepclassmembers class com.example.game.engine.RunnerGlRenderer {
    public void onSurfaceCreated(...);
    public void onSurfaceChanged(...);
    public void onDrawFrame(...);
}
