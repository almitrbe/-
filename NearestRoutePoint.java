package com.ex.ex.models;

public class NearestRoutePoint {
    public RoutePointData point;
    public double distanceToCurrentMeters;
    public double stationMeters;

    public String getDisplayName() {
        if (point == null || point.name == null || point.name.trim().isEmpty()) {
            return "نقطة بدون اسم";
        }
        return point.name.trim();
    }
}
