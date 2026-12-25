package com.maxim.accessterminal;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class MainActivity extends Activity {

    private LinearLayout root;
    private LinearLayout toolbar;
    private EditText edit;
    private TextView heading;
    private TextView stats;

    private String fileName = "UNTITLED.TXT";
    private boolean amber = false;
    private boolean dirty = false;
    private File folder;

    private final Handler handler = new Handler();

    // ------------------------------------------------------------------
    // Кольори та розміри
    // ------------------------------------------------------------------

    private int color() {
        return Color.rgb(amber ? 255 : 90, amber ? 185 : 255, amber ? 65 : 110);
    }

    private int px(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ------------------------------------------------------------------
    // Життєвий цикл
    // ------------------------------------------------------------------

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        folder = new File(Environment.getExternalStorageDirectory(), "AccessTerminal01");
        amber = getPreferences(0).getBoolean("amber", false);
        showHome();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(autosaveRunnable);
        if (edit != null && dirty) {
            try {
                writeFile("AUTOSAVE.TXT", edit.getText().toString());
            } catch (Exception ignored) {
                // не показуємо Toast у onPause — може спричинити збій
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (edit != null) {
            leaveEditor();
        } else {
            showHome();
        }
    }

    // ------------------------------------------------------------------
    // Допоміжні методи для побудови UI
    // ------------------------------------------------------------------

    private TextView makeText(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color());
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(size);
        t.setPadding(px(7), px(8), px(7), px(8));
        return t;
    }

    private void startPage(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(3, 8, 5));
        root.setPadding(px(6), px(6), px(6), px(6));
        setContentView(root);

        heading = makeText(title, 19);
        root.addView(heading);

        View line = new View(this);
        line.setBackgroundColor(color());
        root.addView(line, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, px(1)));
    }

    private Button makeButton(String label, final Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(14);
        b.setTextColor(color());
        b.setTypeface(Typeface.MONOSPACE);
        b.setBackgroundColor(Color.rgb(20, 29, 21));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                action.run();
            }
        });
        return b;
    }

    // ------------------------------------------------------------------
    // Головний екран
    // ------------------------------------------------------------------

    private void showHome() {
        edit = null;
        stats = null;
        toolbar = null;

        startPage("ACCESS TERMINAL 01");

        root.addView(makeText(
                "SYSTEM STATUS: ONLINE\nLOCAL MODE: ACTIVE\nACCESS GRANTED",
                17));

        root.addView(makeButton("01 NEW FILE", new Runnable() {
            public void run() { newFile(); }
        }));

        root.addView(makeButton("02 OPEN FILE", new Runnable() {
            public void run() { openFileDialog(); }
        }));

        root.addView(makeButton("03 SETTINGS", new Runnable() {
            public void run() { showSettings(); }
        }));
    }

    // ------------------------------------------------------------------
    // Налаштування
    // ------------------------------------------------------------------

    private void showSettings() {
        startPage("SYSTEM CONFIGURATION");

        root.addView(makeButton("GREEN PHOSPHOR", new Runnable() {
            public void run() { setPalette(false); }
        }));

        root.addView(makeButton("AMBER PHOSPHOR", new Runnable() {
            public void run() { setPalette(true); }
        }));

        root.addView(makeButton("BACK", new Runnable() {
            public void run() { showHome(); }
        }));
    }

    private void setPalette(boolean useAmber) {
        amber = useAmber;
        getPreferences(0).edit().putBoolean("amber", useAmber).commit();
        showSettings();
    }

    // ------------------------------------------------------------------
    // Створення нового файлу
    // ------------------------------------------------------------------

    private void newFile() {
        fileName = "UNTITLED.TXT";
        dirty = false;
        showEditor("");
    }

    // ------------------------------------------------------------------
    // Редактор
    // ------------------------------------------------------------------

    private void showEditor(String content) {
    startPage("EDITOR / " + fileName);

    edit = new EditText(this);
    edit.setTextColor(color());
    edit.setTypeface(Typeface.MONOSPACE);
    edit.setTextSize(18);
    edit.setBackgroundColor(Color.rgb(3, 8, 5));
    edit.setGravity(Gravity.TOP | Gravity.LEFT);
    edit.setText(content);

    root.addView(edit, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

    stats = makeText("", 12);
    root.addView(stats);
}
