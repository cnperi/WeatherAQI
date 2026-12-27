# WeatherAQI Release R8 / ProGuard rules

# Preserve annotations, generic signatures, and inner classes needed by
# kotlinx.serialization and Retrofit runtime reflection.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# Keep domain models, persisted enums (DataStore .name/valueOf), and @Serializable DTOs
-keep class com.weatheraqi.app.data.model.** { *; }
-keep class com.weatheraqi.app.data.remote.** { *; }

# Keep Glance widget receivers, widgets, and ActionCallback classes instantiated by framework
-keep class com.weatheraqi.app.widget.** { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Keep WorkManager CoroutineWorker instantiated by reflection
-keep class com.weatheraqi.app.work.AqiRefreshWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
