package com.ex.ex.models;

public class RoutePointData {
    public double latitude;
    public double longitude;
    public double elevation;
    public String name;
    public double stationMeters;

    public RoutePointData() {}

    public RoutePointData(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
