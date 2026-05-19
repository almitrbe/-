package com.ex.ex;

import android.app.Application;
import android.content.Context;

import org.osmdroid.config.Configuration;

public class RoadCameraApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // تهيئة OSMdroid
        Context ctx = getApplicationContext();
        Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osmdroid", MODE_PRIVATE));

        // إعدادات OSMdroid
        Configuration.getInstance().setUserAgentValue("RoadCameraApp/1.0");
        Configuration.getInstance().setOsmdroidBasePath(getExternalFilesDir(null));
        Configuration.getInstance().setOsmdroidTileCache(getExternalCacheDir());
    }
}
