package com.ex.ex.models;

import java.util.ArrayList;
import java.util.List;

public class ImportedRouteData {
    public String name = "GPX Route";
    public String sourceFileName = "";
    public double intervalMeters = 20.0;
    public long importedAt = System.currentTimeMillis();
    public List<RoutePointData> points = new ArrayList<>();
}
