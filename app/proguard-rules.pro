-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*

-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.aoimi.music.nativeutils.NativeLib {
    <init>();
    public static native *;
}
-keep class com.aoimi.music.network.AoimiHttp { *; }
-keep class com.aoimi.music.network.AoimiCrypto { *; }
-keep class com.aoimi.music.nativeutils.SongInfo { *; }
-keep class com.aoimi.music.nativeutils.LyricInfo { *; }
-keep class com.aoimi.music.nativeutils.SearchSuggest { *; }
-keep class com.aoimi.music.nativeutils.PlaylistInfo { *; }
-keep class com.aoimi.music.nativeutils.LeaderboardInfo { *; }
-keep class com.aoimi.music.nativeutils.CategoryTags { *; }
-keep class com.aoimi.music.nativeutils.CategoryTags$TagGroup { *; }
-keep class com.aoimi.music.nativeutils.TagInfo { *; }

-keep class com.music.voice.MusicWrapperJNI { *; }

-keep enum com.aoimi.music.data.model.DownloadState { *; }
-keep enum com.aoimi.music.data.model.DownloadStartResult { *; }
-keep enum com.aoimi.music.data.model.SaveCoverResult { *; }
-keep enum com.aoimi.music.data.rlite.RliteAuthState { *; }
-keep enum com.aoimi.music.playback.state.PlaybackLoadPhase { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keep class com.aoimi.music.AoimiApplication { *; }
-keep class com.aoimi.music.ui.main.MainActivity { *; }
-keep class com.aoimi.music.ui.main.MainScreenKt { *; }
-keep class com.aoimi.music.ui.player.PlayerActivity { *; }
-keep class com.aoimi.music.ui.player.PlayerScreenKt { *; }
-keep class com.aoimi.music.playback.MusicPlayerEngine { *; }
-keep class com.aoimi.music.engine.PlaybackForegroundService { *; }
-keep class com.aoimi.music.data.rlite.RliteApi { *; }

-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**
-keep class org.jaudiotagger.tag.** { public *; }
-keep class org.jaudiotagger.audio.** { public *; }

-keep class com.google.zxing.** { *; }

-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule {
    <init>(...);
}

-optimizationpasses 5
-allowaccessmodification
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
