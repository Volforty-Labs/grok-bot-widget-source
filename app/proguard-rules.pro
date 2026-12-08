# Keep app code plus every manifest component and callback entry point; libraries ship their own consumer rules.
-keep class com.voltyinstinct.grokbotwidget.** { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * extends androidx.glance.action.ActionCallback { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class * extends android.service.quicksettings.TileService { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn **
