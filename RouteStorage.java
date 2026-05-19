package com.ex.ex.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.ex.ex.models.ImportedRouteData;
import com.google.gson.Gson;

public class RouteStorage {

    private static final String PREFS_NAME = "overlay_text_prefs";
    private static final String KEY_ACTIVE_ROUTE_JSON = "active_route_json";
    private static final Gson GSON = new Gson();

    private RouteStorage() {}

    public static void saveActiveRoute(Context context, ImportedRouteData routeData) {
        if (context == null || routeData == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_ACTIVE_ROUTE_JSON, GSON.toJson(routeData)).apply();
    }

    public static ImportedRouteData loadActiveRoute(Context context) {
        if (context == null) return null;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_ACTIVE_ROUTE_JSON, null);
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            return GSON.fromJson(json, ImportedRouteData.class);
        } catch (Exception e) {
            return null;
        }
    }

    public static void clearActiveRoute(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove(KEY_ACTIVE_ROUTE_JSON).apply();
    }
}
