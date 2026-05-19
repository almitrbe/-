package com.ex.ex.utils;

import org.osmdroid.util.GeoPoint;

/** فلتر متوسط متحرك بسيط لتحسين دقة الموقع */
public class LocationFilter {
    private static final int WINDOW_SIZE = 5;
    private final double[] latWindow = new double[WINDOW_SIZE];
    private final double[] lonWindow = new double[WINDOW_SIZE];
    private int index = 0;
    private int count = 0;

    public GeoPoint filter(GeoPoint raw) {
        latWindow[index] = raw.getLatitude();
        lonWindow[index] = raw.getLongitude();
        index = (index + 1) % WINDOW_SIZE;
        if (count < WINDOW_SIZE) count++;

        double sumLat = 0, sumLon = 0;
        for (int i = 0; i < count; i++) {
            sumLat += latWindow[i];
            sumLon += lonWindow[i];
        }
        return new GeoPoint(sumLat / count, sumLon / count);
    }

    public void reset() {
        count = 0;
        index = 0;
    }
}
