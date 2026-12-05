# ProGuard / R8 Kuralları - NoScroll Production Sürümü

# 1. Android Bileşenlerinin Korunması
-keep class com.noscroll.app.service.ShortsBlockerService { *; }
-keep class com.noscroll.app.service.tile.NoScrollTileService { *; }
-keep class com.noscroll.app.ui.widget.NoScrollWidgetProvider { *; }
-keep class com.noscroll.app.NoScrollApplication { *; }

# 2. Dedektör, Durum Makinesi ve Kural Motoru Modelleri
-keep class com.noscroll.app.service.core.** { *; }
-keep class com.noscroll.app.service.detector.** { *; }
-keepclassmembers class com.noscroll.app.service.core.rules.RuleEngine$* { *; }

# 3. Veri ve ViewBinding
-keep class com.noscroll.app.data.** { *; }
-keep class com.noscroll.app.databinding.** { *; }

# 4. Release Derlemede Debug / Verbose Logcat Çıktılarını Temizle
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
