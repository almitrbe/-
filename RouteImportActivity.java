package com.ex.ex;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.ex.ex.models.ImportedRouteData;
import com.ex.ex.utils.GpxParser;
import com.google.gson.Gson;

public class RouteImportActivity extends AppCompatActivity {

    private final ActivityResultLauncher<Intent> picker =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            Uri uri = result.getData().getData();
                            if (uri != null) {
                                importGpx(uri);
                            } else {
                                finish();
                            }
                        } else {
                            finish();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        checkPermissionsAndOpen();
    }

    private void checkPermissionsAndOpen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent =
                            new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.addCategory("android.intent.category.DEFAULT");
                    intent.setData(Uri.parse(String.format("package:%s", getPackageName())));
                    startActivity(intent);
                    Toast.makeText(
                                    this,
                                    "اسمح للتطبيق بإدارة الملفات، ثم ارجع واضغط استيراد من جديد",
                                    Toast.LENGTH_LONG)
                            .show();
                    finish();
                    return;
                } catch (Exception e) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    startActivity(intent);
                    Toast.makeText(
                                    this,
                                    "اسمح للتطبيق بإدارة الملفات، ثم ارجع واضغط استيراد",
                                    Toast.LENGTH_LONG)
                            .show();
                    finish();
                    return;
                }
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this, new String[] {Manifest.permission.READ_EXTERNAL_STORAGE}, 100);
                Toast.makeText(this, "وافق على الصلاحية واضغط استيراد من جديد", Toast.LENGTH_LONG)
                        .show();
                finish();
                return;
            }
        }
        openFilePicker();
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        picker.launch(intent);
    }

    private void importGpx(Uri uri) {
        try {
            ImportedRouteData data = GpxParser.parse(this, uri);

            String json = new Gson().toJson(data);
            getSharedPreferences("gpx_data_prefs", MODE_PRIVATE)
                    .edit()
                    .putString("gpx_data", json)
                    .apply();

            Toast.makeText(this, "تم استيراد " + data.points.size() + " نقطة", Toast.LENGTH_LONG)
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, "خطأ: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
