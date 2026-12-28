-keep class com.google.android.filament.** { *; }
-keep class com.google.android.filament.gltf.** { *; }
-keep class com.google.android.filament.utils.** { *; }

-keep @androidx.room.Entity class * { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * {
    @androidx.room.* <fields>;
}

-keep class androidx.media3.** { *; }
-keep class com.google.android.exoplayer2.** { *; }

-keep class com.dawi.player.data.** { *; }
-keep class com.dawi.player.playback.** { *; }
-keep class com.dawi.player.widget.** { *; }
-keep class com.dawi.player.widget.** extends android.appwidget.AppWidgetProvider { *; }
-keep class * extends android.appwidget.AppWidgetProvider { *; }

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}
