package com.ex.ex.utils;

import org.osmdroid.util.GeoPoint;
import java.util.ArrayList;
import java.util.List;

/**
 * فئة مساعدة لتقسيم المسار إلى محطات دقيقة كل مسافة محددة (مثلاً 20 متر)
 */
public class RouteSegmenter {

    /**
     * تقسيم المسار إلى نقاط كل مسافة محددة
     * @param originalRoute المسار الأصلي
     * @param intervalInMeters المسافة بين كل نقطة وأخرى (مثلاً 20)
     * @return قائمة النقاط المقسمة
     */
    public static List<GeoPoint> segmentRoute(List<GeoPoint> originalRoute, double intervalInMeters) {
        if (originalRoute == null || originalRoute.size() < 2) {
            return originalRoute;
        }

        List<GeoPoint> segmentedRoute = new ArrayList<>();
        segmentedRoute.add(originalRoute.get(0));

        double accumulatedDistance = 0;
        double nextStationDistance = intervalInMeters;

        for (int i = 0; i < originalRoute.size() - 1; i++) {
            GeoPoint p1 = originalRoute.get(i);
            GeoPoint p2 = originalRoute.get(i + 1);
            double segmentLength = p1.distanceToAsDouble(p2);

            while (accumulatedDistance + segmentLength >= nextStationDistance) {
                double remainingInSegment = nextStationDistance - accumulatedDistance;
                double ratio = remainingInSegment / segmentLength;

                double lat = p1.getLatitude() + (p2.getLatitude() - p1.getLatitude()) * ratio;
                double lon = p1.getLongitude() + (p2.getLongitude() - p1.getLongitude()) * ratio;

                GeoPoint stationPoint = new GeoPoint(lat, lon);
                segmentedRoute.add(stationPoint);

                nextStationDistance += intervalInMeters;
            }

            accumulatedDistance += segmentLength;
        }

        // إضافة النقطة الأخيرة إذا لم تكن مضافة بالفعل
        if (originalRoute.get(originalRoute.size() - 1).distanceToAsDouble(segmentedRoute.get(segmentedRoute.size() - 1)) > 1.0) {
            segmentedRoute.add(originalRoute.get(originalRoute.size() - 1));
        }

        return segmentedRoute;
    }
}
