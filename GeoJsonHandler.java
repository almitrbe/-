package com.ex.ex.utils; // تأكد أن الحرف p صغير

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.osmdroid.util.GeoPoint;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * معالج GeoJSON - لحفظ وتحميل المسارات
 */
public class GeoJsonHandler {
    
    public static boolean saveRoute(List<GeoPoint> route, double interval, String routeName, File outputFile) {
        try {
            JSONObject geoJson = new JSONObject();
            geoJson.put("type", "FeatureCollection");
            
            JSONObject metadata = new JSONObject();
            metadata.put("name", routeName);
            metadata.put("interval", interval);
            metadata.put("created", System.currentTimeMillis());
            geoJson.put("metadata", metadata);
            
            JSONArray features = new JSONArray();
            JSONObject feature = new JSONObject();
            feature.put("type", "Feature");
            
            JSONObject geometry = new JSONObject();
            geometry.put("type", "LineString");
            
            JSONArray coordinates = new JSONArray();
            for (GeoPoint point : route) {
                JSONArray coord = new JSONArray();
                coord.put(point.getLongitude());
                coord.put(point.getLatitude());
                coordinates.put(coord);
            }
            
            geometry.put("coordinates", coordinates);
            feature.put("geometry", geometry);
            features.put(feature);
            geoJson.put("features", features);
            
            FileWriter writer = new FileWriter(outputFile);
            writer.write(geoJson.toString(2));
            writer.close();
            return true;
        } catch (JSONException | IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public static RouteData loadRoute(File inputFile) {
        try {
            StringBuilder content = new StringBuilder();
            BufferedReader reader = new BufferedReader(new FileReader(inputFile));
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            reader.close();
            
            JSONObject geoJson = new JSONObject(content.toString());
            RouteData routeData = new RouteData();
            
            if (geoJson.has("metadata")) {
                JSONObject metadata = geoJson.getJSONObject("metadata");
                routeData.name = metadata.optString("name", "Unnamed");
                routeData.interval = metadata.optDouble("interval", 20.0);
            }
            
            JSONArray features = geoJson.getJSONArray("features");
            if (features.length() > 0) {
                JSONObject feature = features.getJSONObject(0);
                JSONObject geometry = feature.getJSONObject("geometry");
                JSONArray coordinates = geometry.getJSONArray("coordinates");
                
                List<GeoPoint> route = new ArrayList<>();
                for (int i = 0; i < coordinates.length(); i++) {
                    JSONArray coord = coordinates.getJSONArray(i);
                    route.add(new GeoPoint(coord.getDouble(1), coord.getDouble(0)));
                }
                routeData.route = route;
            }
            return routeData;
        } catch (IOException | JSONException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static class RouteData {
        public String name;
        public List<GeoPoint> route;
        public double interval;
        public RouteData() {
            route = new ArrayList<>();
            interval = 20.0;
            name = "Route";
        }
    }
}
