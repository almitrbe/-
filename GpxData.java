package com.ex.ex.models;

import org.osmdroid.util.GeoPoint;
import java.util.ArrayList;
import java.util.List;

public class GpxData {
    private List<GeoPoint> trackPoints = new ArrayList<>();
    private List<Waypoint> waypoints = new ArrayList<>();

    public List<GeoPoint> getTrackPoints() {
        return trackPoints;
    }

    public List<Waypoint> getWaypoints() {
        return waypoints;
    }

    public void addTrackPoint(GeoPoint p) {
        trackPoints.add(p);
    }

    public void addWaypoint(Waypoint wp) {
        waypoints.add(wp);
    }

    public static class Waypoint {
        public double lat, lon;
        public String name, desc;

        public Waypoint(double lat, double lon, String name, String desc) {
            this.lat = lat;
            this.lon = lon;
            this.name = name;
            this.desc = desc;
        }

        public GeoPoint toGeoPoint() {
            return new GeoPoint(lat, lon);
        }
    }
}
