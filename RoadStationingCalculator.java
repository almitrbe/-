package com.ex.ex;

import java.util.Locale;
import org.osmdroid.util.GeoPoint;

import java.util.List;

/** حاسبة المحطات الكيلومترية */
public class RoadStationingCalculator {

    /** حساب المحطة الكيلومترية بناءً على الموقع الحالي والمسار وفاصل التقسيم */
    public static double calculateStation(GeoPoint currentLocation, List<GeoPoint> route, float segmentInterval) {
        if (route == null || route.size() < 2 || currentLocation == null) {
            return 0.0;
        }

        double totalDistance = 0.0;
        double minDistance = Double.MAX_VALUE;
        double stationAtMin = 0.0;

        // البحث عن أقرب قطعة مستقيمة في المسار
        for (int i = 0; i < route.size() - 1; i++) {
            GeoPoint p1 = route.get(i);
            GeoPoint p2 = route.get(i + 1);
            double segmentLength = p1.distanceToAsDouble(p2);

            double distanceToSegment = distanceToSegment(currentLocation, p1, p2);

            if (distanceToSegment < minDistance) {
                minDistance = distanceToSegment;
                stationAtMin = totalDistance + distanceAlongSegment(currentLocation, p1, p2);
            }

            totalDistance += segmentLength;
        }

        // إذا كان المستخدم بعيداً جداً عن المسار (أكثر من 100 متر)، قد لا تكون القراءة دقيقة
        if (minDistance > 100.0) {
            // يمكن إضافة منطق هنا للتعامل مع الخروج عن المسار
        }

        return stationAtMin;
    }

    /** تنسيق المسافة بصيغة المحطة الكيلومترية (مثلاً 4+900) */
    public static String formatStation(double distanceInMeters) {
        int kilometers = (int) (distanceInMeters / 1000);
        int meters = (int) (distanceInMeters % 1000);
        // يمكن تعديل هذا التنسيق ليناسب متطلبات العرض (مثلاً 4+900.00)
        return String.format(Locale.getDefault(), "%d+%03d", kilometers, meters);
    }

    /** حساب المسافة من نقطة إلى قطعة مستقيمة */
    private static double distanceToSegment(GeoPoint point, GeoPoint segStart, GeoPoint segEnd) {
        double segLength = segStart.distanceToAsDouble(segEnd);
        if (segLength == 0) return point.distanceToAsDouble(segStart);

        double t =
                ((point.getLatitude() - segStart.getLatitude())
                                        * (segEnd.getLatitude() - segStart.getLatitude())
                                + (point.getLongitude() - segStart.getLongitude())
                                        * (segEnd.getLongitude() - segStart.getLongitude()))
                        / (segLength * segLength);

        t = Math.max(0, Math.min(1, t));

        GeoPoint projection =
                new GeoPoint(
                        segStart.getLatitude()
                                + t * (segEnd.getLatitude() - segStart.getLatitude()),
                        segStart.getLongitude()
                                + t * (segEnd.getLongitude() - segStart.getLongitude()));

        return point.distanceToAsDouble(projection);
    }

    /** حساب المسافة على طول القطعة حتى إسقاط النقطة */
    private static double distanceAlongSegment(GeoPoint point, GeoPoint segStart, GeoPoint segEnd) {
        double segLength = segStart.distanceToAsDouble(segEnd);
        if (segLength == 0) return 0;

        double t =
                ((point.getLatitude() - segStart.getLatitude())
                                        * (segEnd.getLatitude() - segStart.getLatitude())
                                + (point.getLongitude() - segStart.getLongitude())
                                        * (segEnd.getLongitude() - segStart.getLongitude()))
                        / (segLength * segLength);

        t = Math.max(0, Math.min(1, t));

        return segLength * t;
    }
}
