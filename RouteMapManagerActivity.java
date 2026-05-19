package com.ex.ex;

import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ex.ex.models.ImportedRouteData;
import com.ex.ex.utils.GeoJsonHandler;
import com.ex.ex.utils.RouteMatcher;
import com.ex.ex.utils.RouteSegmenter;
import com.ex.ex.utils.RouteStorage;

import org.osmdroid.bonuspack.routing.OSRMRoadManager;
import org.osmdroid.bonuspack.routing.Road;
import org.osmdroid.bonuspack.routing.RoadManager;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** محرر الخريطة الكامل - رسم المسارات وتقسيمها */
public class RouteMapManagerActivity extends AppCompatActivity {

    private MapView mapView;
    private GeoPoint startPoint, endPoint;
    private final List<Marker> markers = new ArrayList<>();
    private Polyline routePolyline;
    private final List<Marker> stationMarkers = new ArrayList<>();

    private Button btnSetStart, btnSetEnd, btnCalculate, btnSave, btnLoad, btnClear;
    private EditText etInterval;
    private RadioGroup rgRouteType, rgMapType;

    private RoadManager roadManager;
    private List<GeoPoint> currentRoute;
    private double currentInterval = 20.0;
    private boolean usePavedRoads = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_route_map_manager);

        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));

        initViews();
        setupMap();
        setupButtons();
        loadActiveImportedRouteIfAvailable();
    }

    private void initViews() {
        mapView = findViewById(R.id.mapView);
        btnSetStart = findViewById(R.id.btnSetStart);
        btnSetEnd = findViewById(R.id.btnSetEnd);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnSave = findViewById(R.id.btnSave);
        btnLoad = findViewById(R.id.btnLoad);
        btnClear = findViewById(R.id.btnClear);
        etInterval = findViewById(R.id.etInterval);
        rgRouteType = findViewById(R.id.rgRouteType);
        rgMapType = findViewById(R.id.rgMapType);

        roadManager = new OSRMRoadManager(this, "RoadMaintenanceApp/1.0");
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(15.0);
        mapView.getController().setCenter(new GeoPoint(24.7136, 46.6753));

        MapEventsReceiver receiver =
                new MapEventsReceiver() {
                    @Override
                    public boolean singleTapConfirmedHelper(GeoPoint p) {
                        return false;
                    }

                    @Override
                    public boolean longPressHelper(GeoPoint p) {
                        return false;
                    }
                };

        mapView.getOverlays().add(new MapEventsOverlay(receiver));
    }

    private void setupButtons() {
        btnSetStart.setOnClickListener(
                v -> {
                    Toast.makeText(this, "اضغط على الخريطة لتحديد نقطة البداية", Toast.LENGTH_LONG)
                            .show();

                    mapView.getOverlays().clear();
                    MapEventsReceiver receiver =
                            new MapEventsReceiver() {
                                @Override
                                public boolean singleTapConfirmedHelper(GeoPoint p) {
                                    setStartPoint(p);
                                    return true;
                                }

                                @Override
                                public boolean longPressHelper(GeoPoint p) {
                                    return false;
                                }
                            };
                    mapView.getOverlays().add(new MapEventsOverlay(receiver));
                });

        btnSetEnd.setOnClickListener(
                v -> {
                    if (startPoint == null) {
                        Toast.makeText(this, "يجب تحديد نقطة البداية أولاً", Toast.LENGTH_SHORT)
                                .show();
                        return;
                    }

                    Toast.makeText(this, "اضغط على الخريطة لتحديد نقطة النهاية", Toast.LENGTH_LONG)
                            .show();

                    mapView.getOverlays().clear();
                    redrawMarkers();

                    MapEventsReceiver receiver =
                            new MapEventsReceiver() {
                                @Override
                                public boolean singleTapConfirmedHelper(GeoPoint p) {
                                    setEndPoint(p);
                                    return true;
                                }

                                @Override
                                public boolean longPressHelper(GeoPoint p) {
                                    return false;
                                }
                            };
                    mapView.getOverlays().add(new MapEventsOverlay(receiver));
                });

        btnCalculate.setOnClickListener(v -> calculateRoute());
        btnSave.setOnClickListener(v -> saveRoute());
        btnLoad.setOnClickListener(v -> loadRoute());
        btnClear.setOnClickListener(v -> clearAll());

        rgRouteType.setOnCheckedChangeListener(
                (group, checkedId) -> {
                    RadioButton rb = findViewById(checkedId);
                    if (rb != null) {
                        usePavedRoads = rb.getText().toString().contains("معبد");
                    }
                });

        rgMapType.setOnCheckedChangeListener(
                (group, checkedId) -> {
                    RadioButton rb = findViewById(checkedId);
                    if (rb == null) return;
                    String type = rb.getText().toString();

                    if (type.contains("قمر")) {
                        mapView.setTileSource(TileSourceFactory.USGS_SAT);
                    } else if (type.contains("تضاريس")) {
                        mapView.setTileSource(TileSourceFactory.OPEN_SEAMAP);
                    } else {
                        mapView.setTileSource(TileSourceFactory.MAPNIK);
                    }

                    mapView.invalidate();
                });
    }

    private void loadActiveImportedRouteIfAvailable() {
        ImportedRouteData routeData = RouteStorage.loadActiveRoute(this);
        if (routeData == null || routeData.points == null || routeData.points.size() < 2) {
            return;
        }

        currentRoute = RouteMatcher.toGeoPoints(routeData);
        currentInterval = routeData.intervalMeters > 0 ? routeData.intervalMeters : 20.0;
        startPoint = currentRoute.get(0);
        endPoint = currentRoute.get(currentRoute.size() - 1);
        etInterval.setText(String.valueOf((int) currentInterval));

        Road road = new Road(new ArrayList<>(currentRoute));
        road.mRouteHigh = new ArrayList<>(currentRoute);
        drawRoute(road);
        segmentRoute(currentRoute);
        redrawMarkersForImportedRoute();
        mapView.getController().setCenter(startPoint);

        Toast.makeText(
                        this,
                        "تم تحميل المسار النشط من GPX: " + routeData.name,
                        Toast.LENGTH_SHORT)
                .show();
    }

    private void redrawMarkersForImportedRoute() {
        markers.clear();
        if (startPoint != null) {
            Marker marker = new Marker(mapView);
            marker.setPosition(startPoint);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle("نقطة البداية (A)");
            marker.setIcon(getResources().getDrawable(android.R.drawable.ic_menu_mylocation));
            markers.add(marker);
            mapView.getOverlays().add(marker);
        }

        if (endPoint != null) {
            Marker marker = new Marker(mapView);
            marker.setPosition(endPoint);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setTitle("نقطة النهاية (B)");
            marker.setIcon(getResources().getDrawable(android.R.drawable.ic_menu_mylocation));
            markers.add(marker);
            mapView.getOverlays().add(marker);
        }
        mapView.invalidate();
    }

    private void setStartPoint(GeoPoint point) {
        startPoint = point;

        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle("نقطة البداية (A)");
        marker.setIcon(getResources().getDrawable(android.R.drawable.ic_menu_mylocation));

        markers.add(marker);
        mapView.getOverlays().add(marker);
        mapView.invalidate();

        Toast.makeText(this, "تم تحديد نقطة البداية", Toast.LENGTH_SHORT).show();
    }

    private void setEndPoint(GeoPoint point) {
        endPoint = point;

        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle("نقطة النهاية (B)");
        marker.setIcon(getResources().getDrawable(android.R.drawable.ic_menu_mylocation));

        markers.add(marker);
        mapView.getOverlays().add(marker);
        mapView.invalidate();

        Toast.makeText(this, "تم تحديد نقطة النهاية", Toast.LENGTH_SHORT).show();
    }

    private void calculateRoute() {
        if (startPoint == null || endPoint == null) {
            Toast.makeText(this, "يجب تحديد نقطتي البداية والنهاية", Toast.LENGTH_SHORT).show();
            return;
        }

        String intervalStr = etInterval.getText().toString();
        if (!intervalStr.isEmpty()) {
            try {
                currentInterval = Double.parseDouble(intervalStr);
            } catch (NumberFormatException ignored) {
                currentInterval = 20.0;
            }
        }

        Toast.makeText(this, "جاري حساب المسار...", Toast.LENGTH_SHORT).show();
        new CalculateRouteTask().execute();
    }

    private class CalculateRouteTask extends AsyncTask<Void, Void, Road> {
        @Override
        protected Road doInBackground(Void... voids) {
            ArrayList<GeoPoint> waypoints = new ArrayList<>();
            waypoints.add(startPoint);
            waypoints.add(endPoint);

            if (usePavedRoads) {
                return roadManager.getRoad(waypoints);
            } else {
                Road road = new Road(waypoints);
                road.mRouteHigh = waypoints;
                return road;
            }
        }

        @Override
        protected void onPostExecute(Road road) {
            if (road == null || (usePavedRoads && road.mStatus != Road.STATUS_OK)) {
                Toast.makeText(RouteMapManagerActivity.this, "فشل حساب المسار", Toast.LENGTH_SHORT)
                        .show();
                return;
            }

            drawRoute(road);
            segmentRoute(road.mRouteHigh);

            Toast.makeText(
                            RouteMapManagerActivity.this,
                            "تم حساب المسار بنجاح!",
                            Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private void drawRoute(Road road) {
        if (routePolyline != null) {
            mapView.getOverlays().remove(routePolyline);
        }

        routePolyline = RoadManager.buildRoadOverlay(road);
        routePolyline.getOutlinePaint().setColor(0xFF0000FF);
        routePolyline.getOutlinePaint().setStrokeWidth(8f);

        mapView.getOverlays().add(routePolyline);
        mapView.invalidate();

        currentRoute = road.mRouteHigh;
    }

    private void segmentRoute(List<GeoPoint> route) {
        for (Marker m : stationMarkers) {
            mapView.getOverlays().remove(m);
        }
        stationMarkers.clear();

        if (route == null || route.size() < 2) return;

        double accumulatedDistance = 0;
        double nextStationDistance = 0;

        for (int i = 0; i < route.size() - 1; i++) {
            GeoPoint p1 = route.get(i);
            GeoPoint p2 = route.get(i + 1);
            double segmentDist = p1.distanceToAsDouble(p2);

            while (accumulatedDistance + segmentDist >= nextStationDistance) {
                double ratio = (nextStationDistance - accumulatedDistance) / segmentDist;
                if (ratio < 0) ratio = 0;
                if (ratio > 1) ratio = 1;

                double lat = p1.getLatitude() + (p2.getLatitude() - p1.getLatitude()) * ratio;
                double lon = p1.getLongitude() + (p2.getLongitude() - p1.getLongitude()) * ratio;
                GeoPoint stationPoint = new GeoPoint(lat, lon);

                addStationMarker(stationPoint, nextStationDistance);
                nextStationDistance += currentInterval;
            }

            accumulatedDistance += segmentDist;
        }

        mapView.invalidate();
    }

    private void addStationMarker(GeoPoint point, double distance) {
        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        int km = (int) (distance / 1000);
        int m = (int) (distance % 1000);
        marker.setTitle(String.format("Sta: %d+%03d", km, m));

        stationMarkers.add(marker);
        mapView.getOverlays().add(marker);
    }

    private void saveRoute() {
        if (currentRoute == null || currentRoute.isEmpty()) {
            Toast.makeText(this, "لا يوجد مسار لحفظه", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("حفظ المسار");

        final EditText input = new EditText(this);
        input.setHint("اسم المسار");
        builder.setView(input);

        builder.setPositiveButton(
                "حفظ",
                (dialog, which) -> {
                    String routeName = input.getText().toString();
                    if (routeName.isEmpty()) {
                        routeName = "Route_" + System.currentTimeMillis();
                    }

                    File outputDir =
                            new File(
                                    Environment.getExternalStoragePublicDirectory(
                                            Environment.DIRECTORY_DOCUMENTS),
                                    "RoadRoutes");
                    outputDir.mkdirs();

                    File outputFile = new File(outputDir, routeName + ".geojson");
                    List<GeoPoint> segmentedRoute = RouteSegmenter.segmentRoute(currentRoute, 20.0);
                    boolean success =
                            GeoJsonHandler.saveRoute(segmentedRoute, 20.0, routeName, outputFile);

                    if (success) {
                        Toast.makeText(
                                        this,
                                        "تم حفظ المسار: " + outputFile.getPath(),
                                        Toast.LENGTH_LONG)
                                .show();
                    } else {
                        Toast.makeText(this, "فشل حفظ المسار", Toast.LENGTH_SHORT).show();
                    }
                });

        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }

    private void loadRoute() {
        File routesDir =
                new File(
                        Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOCUMENTS),
                        "RoadRoutes");

        if (!routesDir.exists() || routesDir.listFiles() == null) {
            Toast.makeText(this, "لا توجد مسارات محفوظة", Toast.LENGTH_SHORT).show();
            return;
        }

        File[] files = routesDir.listFiles((dir, name) -> name.endsWith(".geojson"));

        if (files == null || files.length == 0) {
            Toast.makeText(this, "لا توجد مسارات محفوظة", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] fileNames = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            fileNames[i] = files[i].getName().replace(".geojson", "");
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("اختر مسار");
        builder.setItems(
                fileNames,
                (dialog, which) -> {
                    GeoJsonHandler.RouteData routeData = GeoJsonHandler.loadRoute(files[which]);

                    if (routeData != null && routeData.route != null) {
                        currentRoute = routeData.route;
                        currentInterval = routeData.interval;
                        startPoint = routeData.route.get(0);
                        endPoint = routeData.route.get(routeData.route.size() - 1);
                        etInterval.setText(String.valueOf((int) currentInterval));

                        Road road = new Road(new ArrayList<>(routeData.route));
                        road.mRouteHigh = new ArrayList<>(routeData.route);
                        drawRoute(road);
                        segmentRoute(routeData.route);
                        redrawMarkersForImportedRoute();
                        mapView.getController().setCenter(startPoint);

                        Toast.makeText(
                                        this,
                                        "تم تحميل المسار: " + routeData.name,
                                        Toast.LENGTH_SHORT)
                                .show();
                    } else {
                        Toast.makeText(this, "فشل تحميل المسار", Toast.LENGTH_SHORT).show();
                    }
                });

        builder.show();
    }

    private void clearAll() {
        startPoint = null;
        endPoint = null;
        currentRoute = null;

        for (Marker m : markers) {
            mapView.getOverlays().remove(m);
        }
        markers.clear();

        for (Marker m : stationMarkers) {
            mapView.getOverlays().remove(m);
        }
        stationMarkers.clear();

        if (routePolyline != null) {
            mapView.getOverlays().remove(routePolyline);
            routePolyline = null;
        }

        mapView.invalidate();
        Toast.makeText(this, "تم مسح الخريطة", Toast.LENGTH_SHORT).show();
    }

    private void redrawMarkers() {
        for (Marker m : markers) {
            mapView.getOverlays().add(m);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}
