-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses

-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

-keep class com.example.meteomate.data.model.** { *; }

# Gson persists these UI models in the offline forecast cache.
-keep class com.example.meteomate.ui.screen.WeatherState { *; }
-keep class com.example.meteomate.ui.screen.AirQualitySnapshot { *; }
-keep class com.example.meteomate.ui.screen.ModelComparisonItem { *; }
-keep class com.example.meteomate.ui.screen.DailyForecastItem { *; }
-keep class com.example.meteomate.ui.screen.HourlyForecastItem { *; }
-keep class com.example.meteomate.ui.screen.PrecipitationNowcastItem { *; }
-keep enum com.example.meteomate.data.WindModel { *; }

-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

-keep class * extends androidx.work.Worker
