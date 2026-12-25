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
        edit.setSingleLine(false);
        edit.setMaxLines(10000);
        edit.setHorizontallyScrolling(false);

        // КРИТИЧНО: БЕЗ TYPE_TEXT_FLAG_NO_SUGGESTIONS
        // На Android 2.3.7 цей прапорець спричиняє збій при введенні.
        edit.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        edit.setText(content);

        root.addView(edit, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f));

        stats = makeText("", 12);
        root.addView(stats);

        toolbar = new LinearLayout(this);
        root.addView(toolbar);

        addToolbarButton("SAVE", new Runnable() {
            public void run() { saveAsDialog(); }
        });

        addToolbarButton("OPEN", new Runnable() {
            public void run() { openFileDialog(); }
        });

        addToolbarButton("NEW", new Runnable() {
            public void run() { confirmDiscard(new Runnable() {
                public void run() { newFile(); }
            }); }
        });

        addToolbarButton("EXIT", new Runnable() {
            public void run() { leaveEditor(); }
        });

        edit.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                dirty = true;
                handler.removeCallbacks(autosaveRunnable);
                handler.postDelayed(autosaveRunnable, 2000);
                updateCounts();
            }
            public void afterTextChanged(Editable s) {}
        });

        updateCounts();
        // НЕ викликаємо edit.requestFocus() — на Android 2.3.7 це може
        // спричинити збій при появі клавіатури. Користувач сам торкнеться поля.
    }

    private void addToolbarButton(String label, Runnable action) {
        toolbar.addView(makeButton(label, action),
                new LinearLayout.LayoutParams(0, px(49), 1f));
    }

    // ------------------------------------------------------------------
    // Підрахунок символів і слів (без split)
    // ------------------------------------------------------------------

    private void updateCounts() {
        if (edit == null || stats == null) return;

        CharSequence seq = edit.getText();
        if (seq == null) return;

        int len = seq.length();
        int words = 0;
        boolean inWord = false;

        for (int i = 0; i < len; i++) {
            char c = seq.charAt(i);
            if (Character.isWhitespace(c)) {
                inWord = false;
            } else if (!inWord) {
                inWord = true;
                words++;
            }
        }

        stats.setText("CHARS: " + len + "  WORDS: " + words + (dirty ? "  *" : ""));
    }

    // ------------------------------------------------------------------
    // Автозбереження
    // ------------------------------------------------------------------

    private final Runnable autosaveRunnable = new Runnable() {
        public void run() {
            if (edit == null || !dirty) return;
            final String text = edit.getText().toString();
            new Thread(new Runnable() {
                public void run() {
                    try {
                        writeFile("AUTOSAVE.TXT", text);
                    } catch (Exception ignored) {
                        // тихо ігноруємо — не показуємо Toast з фонового потоку
                    }
                }
            }).start();
        }
    };

    // ------------------------------------------------------------------
    // Файлові операції
    // ------------------------------------------------------------------

    private void ensureFolder() throws IOException {
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IOException("Cannot create storage folder");
        }
    }

    private void writeFile(String name, String content) throws IOException {
        ensureFolder();

        File target = new File(folder, name);
        File temp = new File(folder, name + ".tmp");

        Writer w = new OutputStreamWriter(new FileOutputStream(temp), "UTF-8");
        try {
            w.write(content);
        } finally {
            w.close();
        }

        if (target.exists() && !target.delete()) {
            throw new IOException("Cannot replace file");
        }

        if (!temp.renameTo(target)) {
            throw new IOException("Cannot finalize file");
        }
    }

    private String readFile(String name) throws IOException {
        Reader in = new InputStreamReader(new FileInputStream(new File(folder, name)), "UTF-8");
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[4096];
        int n;
        try {
            while ((n = in.read(buf)) != -1) {
                sb.append(buf, 0, n);
            }
        } finally {
            in.close();
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // Діалог збереження
    // ------------------------------------------------------------------

    private void saveAsDialog() {
        if (edit == null) return;

        final EditText nameField = new EditText(this);
        nameField.setSingleLine(true);
        nameField.setText(fileName);
        nameField.setTypeface(Typeface.MONOSPACE);

        new AlertDialog.Builder(this)
                .setTitle("SAVE TXT")
                .setView(nameField)
                .setPositiveButton("SAVE", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        String safeName = sanitize(nameField.getText().toString());
                        try {
                            writeFile(safeName, edit.getText().toString());
                            fileName = safeName;
                            dirty = false;
                            heading.setText("EDITOR / " + safeName);
                            updateCounts();
                            Toast.makeText(MainActivity.this, "SAVED",
                                    Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            showError(e);
                        }
                    }
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private String sanitize(String name) {
        name = name.trim().replaceAll("[^a-zA-Z0-9 _.-]", "_");
        if (name.length() == 0) name = "UNTITLED";
        if (name.startsWith(".")) name = "_" + name;
        if (!name.toLowerCase(Locale.US).endsWith(".txt")) name += ".txt";
        return name;
    }

    // ------------------------------------------------------------------
    // Діалог відкриття
    // ------------------------------------------------------------------

    private void openFileDialog() {
        if (!folder.exists()) folder.mkdirs();

        File[] files = folder.listFiles();
        final ArrayList<String> names = new ArrayList<String>();

        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().toLowerCase(Locale.US).endsWith(".txt")) {
                    names.add(f.getName());
                }
            }
        }

        Collections.sort(names);

        if (names.size() == 0) {
            new AlertDialog.Builder(this)
                    .setMessage("No TXT files in " + folder.getAbsolutePath())
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        final String[] arr = names.toArray(new String[names.size()]);

        new AlertDialog.Builder(this)
                .setTitle("OPEN TXT")
                .setItems(arr, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int index) {
                        final String chosen = arr[index];
                        confirmDiscard(new Runnable() {
                            public void run() {
                                try {
                                    String content = readFile(chosen);
                                    fileName = chosen;
                                    dirty = false;
                                    showEditor(content);
                                } catch (Exception e) {
                                    showError(e);
                                }
                            }
                        });
                    }
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    // ------------------------------------------------------------------
    // Підтвердження відкидання змін
    // ------------------------------------------------------------------

    private void confirmDiscard(final Runnable next) {
        if (!dirty) {
            next.run();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("UNSAVED CHANGES")
                .setMessage("Recovery copy will be saved as AUTOSAVE.TXT. Continue?")
                .setPositiveButton("CONTINUE", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        handler.removeCallbacks(autosaveRunnable);
                        if (edit != null) {
                            try {
                                writeFile("AUTOSAVE.TXT", edit.getText().toString());
                            } catch (Exception ignored) {}
                        }
                        next.run();
                    }
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void leaveEditor() {
        confirmDiscard(new Runnable() {
            public void run() { showHome(); }
        });
    }

    // ------------------------------------------------------------------
    // Помилки
    // ------------------------------------------------------------------

    private void showError(Exception e) {
        new AlertDialog.Builder(this)
                .setTitle("STORAGE ERROR")
                .setMessage(String.valueOf(e))
                .setPositiveButton("OK", null)
                .show();
    }

    // ------------------------------------------------------------------
    // Гарячі клавіші (Ctrl+S / Ctrl+O / Ctrl+N)
    // ------------------------------------------------------------------

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.isCtrlPressed()) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_S:
                    if (edit != null) {
                        saveAsDialog();
                        return true;
                    }
                    break;
                case KeyEvent.KEYCODE_O:
                    openFileDialog();
                    return true;
                case KeyEvent.KEYCODE_N:
                    if (edit != null) {
                        confirmDiscard(new Runnable() {
                            public void run() { newFile(); }
                        });
                    } else {
                        newFile();
                    }
                    return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
