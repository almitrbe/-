package com.ex.ex.utils;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Xml;

import com.ex.ex.models.ImportedRouteData;
import com.ex.ex.models.RoutePointData;

import org.xmlpull.v1.XmlPullParser;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GpxParser {

    private GpxParser() {}

    public static ImportedRouteData parse(Context context, Uri uri) throws Exception {
        ImportedRouteData routeData = new ImportedRouteData();
        List<RoutePointData> points = new ArrayList<>();

        InputStream inputStream = context.getContentResolver().openInputStream(uri);
        if (inputStream == null) {
            throw new IllegalStateException("تعذر فتح ملف GPX");
        }

        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(inputStream, "UTF-8");

        RoutePointData currentPoint = null;
        boolean insideTrackOrRoute = false;
        int pointCounter = 1;

        int eventType = parser.getEventType();
        while (eventType != XmlPullParser.END_DOCUMENT) {
            String tagName = parser.getName();

            if (eventType == XmlPullParser.START_TAG) {
                if ("trk".equals(tagName) || "rte".equals(tagName)) {
                    insideTrackOrRoute = true;
                } else if ("trkpt".equals(tagName) || "rtept".equals(tagName) || "wpt".equals(tagName)) {
                    double lat = parseDouble(parser.getAttributeValue(null, "lat"));
                    double lon = parseDouble(parser.getAttributeValue(null, "lon"));
                    currentPoint = new RoutePointData(lat, lon);
                } else if ("name".equals(tagName)) {
                    String text = parser.nextText();
                    if (currentPoint != null) {
                        currentPoint.name = text;
                    } else if (TextUtils.isEmpty(routeData.name) || "GPX Route".equals(routeData.name)) {
                        routeData.name = text;
                    }
                } else if ("ele".equals(tagName) && currentPoint != null) {
                    currentPoint.elevation = parseDouble(parser.nextText());
                }
            } else if (eventType == XmlPullParser.END_TAG) {
                if ("trk".equals(tagName) || "rte".equals(tagName)) {
                    insideTrackOrRoute = false;
                } else if (("trkpt".equals(tagName) || "rtept".equals(tagName) || "wpt".equals(tagName)) && currentPoint != null) {
                    if (!insideTrackOrRoute && !"wpt".equals(tagName) && points.size() > 0) {
                        currentPoint = null;
                    } else {
                        if (TextUtils.isEmpty(currentPoint.name)) {
                            currentPoint.name = String.format(Locale.US, "PT-%03d", pointCounter);
                        }
                        points.add(currentPoint);
                        pointCounter++;
                        currentPoint = null;
                    }
                }
            }

            eventType = parser.next();
        }

        inputStream.close();

        if (points.isEmpty()) {
            throw new IllegalStateException("ملف GPX لا يحتوي على نقاط أو مسار صالح");
        }

        double station = 0.0;
        for (int i = 0; i < points.size(); i++) {
            RoutePointData point = points.get(i);
            if (i > 0) {
                RoutePointData previous = points.get(i - 1);
                station += new org.osmdroid.util.GeoPoint(previous.latitude, previous.longitude)
                        .distanceToAsDouble(new org.osmdroid.util.GeoPoint(point.latitude, point.longitude));
            }
            point.stationMeters = station;
        }

        routeData.points = points;
        if (routeData.intervalMeters <= 0) {
            routeData.intervalMeters = 20.0;
        }
        return routeData;
    }

    private static double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }
}
