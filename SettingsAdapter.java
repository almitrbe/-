package com.ex.ex.adapters;

import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import com.ex.ex.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.skydoves.colorpickerview.ColorPickerDialog;
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener;
import java.util.List;

public class SettingsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_SWITCH = 1;
    private static final int TYPE_SLIDER = 2;
    private static final int TYPE_COLOR = 3;
    private static final int TYPE_SPINNER = 4;
    private static final int TYPE_EDIT_TEXT = 5;
    private static final int TYPE_BUTTON = 6;

    private final List<SettingsItem> items;

    public SettingsAdapter(List<SettingsItem> items) {
        this.items = items;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_HEADER:
                return new HeaderViewHolder(
                        inflater.inflate(R.layout.item_settings_header, parent, false));
            case TYPE_SWITCH:
                return new SwitchViewHolder(
                        inflater.inflate(R.layout.item_settings_switch, parent, false));
            case TYPE_SLIDER:
                return new SliderViewHolder(
                        inflater.inflate(R.layout.item_settings_slider, parent, false));
            case TYPE_COLOR:
                return new ColorViewHolder(
                        inflater.inflate(R.layout.item_settings_color, parent, false));
            case TYPE_SPINNER:
                return new SpinnerViewHolder(
                        inflater.inflate(R.layout.item_settings_spinner, parent, false));
            case TYPE_EDIT_TEXT:
                return new EditTextViewHolder(
                        inflater.inflate(R.layout.item_settings_edittext, parent, false));
            case TYPE_BUTTON:
                return new ButtonViewHolder(
                        inflater.inflate(R.layout.item_settings_button, parent, false));
            default:
                throw new IllegalArgumentException("Unknown type");
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        SettingsItem item = items.get(position);
        switch (holder.getItemViewType()) {
            case TYPE_HEADER:
                ((HeaderViewHolder) holder).bind((HeaderItem) item);
                break;
            case TYPE_SWITCH:
                ((SwitchViewHolder) holder).bind((SwitchItem) item);
                break;
            case TYPE_SLIDER:
                ((SliderViewHolder) holder).bind((SliderItem) item);
                break;
            case TYPE_COLOR:
                ((ColorViewHolder) holder).bind((ColorItem) item);
                break;
            case TYPE_SPINNER:
                ((SpinnerViewHolder) holder).bind((SpinnerItem) item);
                break;
            case TYPE_EDIT_TEXT:
                ((EditTextViewHolder) holder).bind((EditTextItem) item);
                break;
            case TYPE_BUTTON:
                ((ButtonViewHolder) holder).bind((ButtonItem) item);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    // ========== Model classes ==========
    public abstract static class SettingsItem {
        abstract int getType();
    }

    public static class HeaderItem extends SettingsItem {
        public final String title;

        public HeaderItem(String title) {
            this.title = title;
        }

        @Override
        int getType() {
            return TYPE_HEADER;
        }
    }

    public static class SwitchItem extends SettingsItem {
        public final String title;
        public final boolean isChecked;
        public final OnSwitchChangeListener listener;

        public SwitchItem(String title, boolean checked, OnSwitchChangeListener l) {
            this.title = title;
            this.isChecked = checked;
            this.listener = l;
        }

        @Override
        int getType() {
            return TYPE_SWITCH;
        }

        public interface OnSwitchChangeListener {
            void onChanged(boolean isChecked);
        }
    }

    public static class SliderItem extends SettingsItem {
        public final String title;
        public final int min, max, value;
        public final OnSliderChangeListener listener;

        public SliderItem(String title, int min, int max, int value, OnSliderChangeListener l) {
            this.title = title;
            this.min = min;
            this.max = max;
            this.value = value;
            this.listener = l;
        }

        @Override
        int getType() {
            return TYPE_SLIDER;
        }

        public interface OnSliderChangeListener {
            void onChanged(int value);
        }
    }

    public static class ColorItem extends SettingsItem {
        public final String title;
        public final int defaultColor;
        public final OnColorChangeListener listener;

        public ColorItem(String title, int color, OnColorChangeListener l) {
            this.title = title;
            this.defaultColor = color;
            this.listener = l;
        }

        @Override
        int getType() {
            return TYPE_COLOR;
        }

        public interface OnColorChangeListener {
            void onChanged(int color);
        }
    }

    public static class SpinnerItem extends SettingsItem {
        public final String title;
        public final String[] options;
        public final int selectedIndex;
        public final OnSpinnerChangeListener listener;

        public SpinnerItem(String title, String[] opts, int idx, OnSpinnerChangeListener l) {
            this.title = title;
            this.options = opts;
            this.selectedIndex = idx;
            this.listener = l;
        }

        @Override
        int getType() {
            return TYPE_SPINNER;
        }

        public interface OnSpinnerChangeListener {
            void onChanged(int position);
        }
    }

    public static class EditTextItem extends SettingsItem {
        public final String title;
        public final String value;
        public final OnTextChangeListener listener;

        public EditTextItem(String title, String val, OnTextChangeListener l) {
            this.title = title;
            this.value = val;
            this.listener = l;
        }

        @Override
        int getType() {
            return TYPE_EDIT_TEXT;
        }

        public interface OnTextChangeListener {
            void onChanged(String text);
        }
    }

    public static class ButtonItem extends SettingsItem {
        public final String title;
        public final OnButtonClickListener listener;

        public ButtonItem(String title, OnButtonClickListener l) {
            this.title = title;
            this.listener = l;
        }

        @Override
        int getType() {
            return TYPE_BUTTON;
        }

        public interface OnButtonClickListener {
            void onClick();
        }
    }

    // ========== ViewHolders ==========
    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView titleView;

        HeaderViewHolder(View v) {
            super(v);
            titleView = v.findViewById(R.id.header_title);
        }

        void bind(HeaderItem item) {
            titleView.setText(item.title);
        }
    }

    static class SwitchViewHolder extends RecyclerView.ViewHolder {
        TextView titleView;
        SwitchMaterial switchView;

        SwitchViewHolder(View v) {
            super(v);
            titleView = v.findViewById(R.id.switch_title);
            switchView = v.findViewById(R.id.switch_widget);
        }

        void bind(SwitchItem item) {
            titleView.setText(item.title);
            switchView.setChecked(item.isChecked);
            switchView.setOnCheckedChangeListener(
                    (btn, checked) -> item.listener.onChanged(checked));
        }
    }

    static class SliderViewHolder extends RecyclerView.ViewHolder {
        TextView titleView, valueView;
        Slider slider;

        SliderViewHolder(View v) {
            super(v);
            titleView = v.findViewById(R.id.slider_title);
            valueView = v.findViewById(R.id.slider_value);
            slider = v.findViewById(R.id.slider_widget);
        }

        void bind(SliderItem item) {
            titleView.setText(item.title);
            slider.setValueFrom(item.min);
            slider.setValueTo(item.max);
            slider.setValue(item.value);
            valueView.setText(String.valueOf(item.value));
            slider.addOnChangeListener(
                    (slider, value, fromUser) -> {
                        int intVal = Math.round(value);
                        valueView.setText(String.valueOf(intVal));
                        item.listener.onChanged(intVal);
                    });
        }
    }

    static class ColorViewHolder extends RecyclerView.ViewHolder {
        TextView titleView;
        Button colorButton;

        ColorViewHolder(View v) {
            super(v);
            titleView = v.findViewById(R.id.color_title);
            colorButton = v.findViewById(R.id.color_button);
        }

        void bind(ColorItem item) {
            titleView.setText(item.title);
            colorButton.setBackgroundColor(item.defaultColor);
            colorButton.setOnClickListener(
                    v -> {
                        new ColorPickerDialog.Builder(v.getContext())
                                .setPositiveButton(
                                        "اختيار",
                                        (ColorEnvelopeListener)
                                                (envelope, fromUser) -> {
                                                    int color = envelope.getColor();
                                                    colorButton.setBackgroundColor(color);
                                                    item.listener.onChanged(color);
                                                })
                                .show();
                    });
        }
    }

    static class SpinnerViewHolder extends RecyclerView.ViewHolder {
        TextView titleView;
        Spinner spinner;

        SpinnerViewHolder(View v) {
            super(v);
            titleView = v.findViewById(R.id.spinner_title);
            spinner = v.findViewById(R.id.spinner_widget);
        }

        void bind(SpinnerItem item) {
            titleView.setText(item.title);
            ArrayAdapter<String> adapter =
                    new ArrayAdapter<>(
                            spinner.getContext(),
                            android.R.layout.simple_spinner_item,
                            item.options);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
            spinner.setSelection(item.selectedIndex);
            spinner.setOnItemSelectedListener(
                    new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(
                                AdapterView<?> parent, View view, int pos, long id) {
                            item.listener.onChanged(pos);
                        }

                        @Override
                        public void onNothingSelected(AdapterView<?> parent) {}
                    });
        }
    }

    static class EditTextViewHolder extends RecyclerView.ViewHolder {
        TextView titleView;
        EditText editText;

        EditTextViewHolder(View v) {
            super(v);
            titleView = v.findViewById(R.id.edittext_title);
            editText = v.findViewById(R.id.edittext_widget);
        }

        void bind(EditTextItem item) {
            titleView.setText(item.title);
            editText.setText(item.value);
            editText.setOnFocusChangeListener(
                    (v, hasFocus) -> {
                        if (!hasFocus) item.listener.onChanged(editText.getText().toString());
                    });
        }
    }

    static class ButtonViewHolder extends RecyclerView.ViewHolder {
        MaterialButton button;

        ButtonViewHolder(View v) {
            super(v);
            button = v.findViewById(R.id.button_widget);
        }

        void bind(ButtonItem item) {
            button.setText(item.title);
            button.setOnClickListener(v -> item.listener.onClick());
        }
    }
}
