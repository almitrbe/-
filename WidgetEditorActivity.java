package com.ex.ex;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ex.ex.models.WidgetConfig;
import com.ex.ex.widgets.*;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WidgetEditorActivity extends AppCompatActivity {

    private RecyclerView recycler;
    private WidgetAdapter adapter;
    private List<WidgetConfig> widgetList;
    private SharedPreferences prefs;
    private Gson gson;

    private static final String PREFS_NAME = "widget_manager_prefs";
    private static final String KEY_WIDGETS = "widgets";

    private final String[] widgetTypes = {
        "TEXT", "STATION", "MAP", "COMPASS", "SPEED", "ALTITUDE", "DATETIME"
    };
    private final String[] widgetTypeNames = {
        "نص", "محطة", "خريطة", "بوصلة", "سرعة", "ارتفاع", "تاريخ ووقت"
    };

    public static class Template {
        private String templateName;
        private List<WidgetConfig> widgets;

        public String getTemplateName() {
            return templateName;
        }

        public List<WidgetConfig> getWidgets() {
            return widgets;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_widget_editor);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        gson = new Gson();

        recycler = findViewById(R.id.recycler_widgets);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        loadWidgets();

        findViewById(R.id.btn_add_widget).setOnClickListener(v -> showAddWidgetDialog());
        findViewById(R.id.btn_save_all)
                .setOnClickListener(
                        v -> {
                            saveWidgets();
                            Toast.makeText(this, "تم حفظ الإعدادات بنجاح ✅", Toast.LENGTH_SHORT)
                                    .show();
                        });

        findViewById(R.id.btn_load_template).setOnClickListener(v -> showLoadTemplateDialog());

        View toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) toolbar.setOnClickListener(v -> finish());
    }

    private void loadWidgets() {
        String json = prefs.getString(KEY_WIDGETS, null);
        if (json != null) {
            Type listType = new TypeToken<ArrayList<WidgetConfig>>() {}.getType();
            widgetList = gson.fromJson(json, listType);
        }

        if (widgetList == null || widgetList.isEmpty()) {
            widgetList = getDefaultWidgets();
        }

        adapter = new WidgetAdapter(widgetList, this::onEditWidget, this::onDeleteWidget);
        recycler.setAdapter(adapter);
    }

    private List<WidgetConfig> getDefaultWidgets() {
        List<WidgetConfig> list = new ArrayList<>();
        WidgetConfig text = new WidgetConfig("text_main", "TEXT");
        text.x = 0.05f;
        text.y = 0.75f;
        text.content = "Road Maintenance";
        text.textSize = 18f;
        list.add(text);
        return list;
    }

    private void saveWidgets() {
        String json = gson.toJson(widgetList);
        prefs.edit().putString(KEY_WIDGETS, json).apply();
    }

    private void onEditWidget(int position) {
        showEditDialog(widgetList.get(position), position);
    }

    private void onDeleteWidget(int position) {
        widgetList.remove(position);
        adapter.notifyItemRemoved(position);
        saveWidgets();
    }

    private void showAddWidgetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("إضافة عنصر جديد")
                .setItems(
                        widgetTypeNames,
                        (dialog, which) -> {
                            String type = widgetTypes[which];
                            String id = type.toLowerCase() + "_" + System.currentTimeMillis();
                            WidgetConfig config = new WidgetConfig(id, type);
                            config.x = 0.1f;
                            config.y = 0.1f;
                            widgetList.add(config);
                            adapter.notifyItemInserted(widgetList.size() - 1);
                            saveWidgets();
                        })
                .show();
    }

    private void showEditDialog(WidgetConfig config, int position) {
        View dialogView =
                LayoutInflater.from(this).inflate(R.layout.dialog_widget_properties, null);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(dialogView).create();

        EditText contentEdit = dialogView.findViewById(R.id.edit_content);
        SeekBar seekSize = dialogView.findViewById(R.id.seek_text_size);
        Button btnSave = dialogView.findViewById(R.id.btn_save);

        if (contentEdit != null) contentEdit.setText(config.content);
        if (seekSize != null) seekSize.setProgress((int) config.textSize);

        btnSave.setOnClickListener(
                v -> {
                    if (contentEdit != null) config.content = contentEdit.getText().toString();
                    if (seekSize != null) config.textSize = seekSize.getProgress();

                    widgetList.set(position, config);
                    adapter.notifyItemChanged(position);
                    saveWidgets();
                    dialog.dismiss();
                });

        dialog.show();
    }

    private void showLoadTemplateDialog() {
        SharedPreferences templatePrefs = getSharedPreferences("overlay_text_prefs", MODE_PRIVATE);
        String json = templatePrefs.getString("templates", "[]");
        Type listType = new TypeToken<ArrayList<Template>>() {}.getType();
        List<Template> templates = gson.fromJson(json, listType);

        if (templates == null || templates.isEmpty()) {
            Toast.makeText(this, "لا توجد قوالب محفوظة", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[templates.size()];
        for (int i = 0; i < templates.size(); i++) {
            names[i] = templates.get(i).getTemplateName();
        }

        new AlertDialog.Builder(this)
                .setTitle("تحميل قالب")
                .setItems(
                        names,
                        (dialog, which) -> {
                            Template t = templates.get(which);
                            widgetList.clear();
                            widgetList.addAll(t.getWidgets());
                            adapter.notifyDataSetChanged();
                            saveWidgets();
                            Toast.makeText(this, "تم تطبيق القالب", Toast.LENGTH_SHORT).show();
                        })
                .show();
    }

    public static class WidgetAdapter extends RecyclerView.Adapter<WidgetAdapter.ViewHolder> {
        private List<WidgetConfig> list;
        private OnItemAction editAction, deleteAction;

        public interface OnItemAction {
            void onAction(int position);
        }

        WidgetAdapter(List<WidgetConfig> list, OnItemAction edit, OnItemAction delete) {
            this.list = list;
            this.editAction = edit;
            this.deleteAction = delete;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v =
                    LayoutInflater.from(parent.getContext())
                            .inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            WidgetConfig config = list.get(position);
            holder.text1.setText(config.widgetType + " [" + config.widgetId + "]");
            holder.text2.setText(
                    "الموقع: X="
                            + String.format("%.2f", config.x)
                            + " Y="
                            + String.format("%.2f", config.y));

            holder.itemView.setOnClickListener(v -> editAction.onAction(position));
            holder.itemView.setOnLongClickListener(
                    v -> {
                        deleteAction.onAction(position);
                        return true;
                    });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;

            ViewHolder(View itemView) {
                super(itemView);
                text1 = itemView.findViewById(android.R.id.text1);
                text2 = itemView.findViewById(android.R.id.text2);
            }
        }
    }
}
