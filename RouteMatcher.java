package com.ex.ex.utils;

import com.ex.ex.models.ImportedRouteData;
import com.ex.ex.models.NearestRoutePoint;
import com.ex.ex.models.RoutePointData;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.List;

public class RouteMatcher {

    private RouteMatcher() {}

    public static List<GeoPoint> toGeoPoints(ImportedRouteData routeData) {
        List<GeoPoint> geoPoints = new ArrayList<>();
        if (routeData == null || routeData.points == null) {
            return geoPoints;
        }

        for (RoutePointData point : routeData.points) {
            geoPoints.add(new GeoPoint(point.latitude, point.longitude));
        }
        return geoPoints;
    }

    public static NearestRoutePoint findNearestPoint(GeoPoint currentLocation, ImportedRouteData routeData) {
        if (currentLocation == null || routeData == null || routeData.points == null || routeData.points.isEmpty()) {
            return null;
        }

        NearestRoutePoint result = null;
        double minDistance = Double.MAX_VALUE;

        for (RoutePointData point : routeData.points) {
            GeoPoint routePoint = new GeoPoint(point.latitude, point.longitude);
            double distance = currentLocation.distanceToAsDouble(routePoint);
            if (distance < minDistance) {
                minDistance = distance;
                result = new NearestRoutePoint();
                result.point = point;
                result.distanceToCurrentMeters = distance;
                result.stationMeters = point.stationMeters;
            }
        }

        return result;
    }
}
