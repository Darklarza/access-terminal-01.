package com.maxim.accessterminal;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    private ScrollView scroll;
    private TextView display;
    private TextView statusBar;
    private TextView fileLabel;
    private TextView heading;
    private TextView bootText;
    private TextView desktopIcon;
    private TextView desktopInfo;

    private StringBuilder buffer = new StringBuilder();
    private int cursor = 0;
    private boolean englishLayout = true;
    private String fileName = "UNTITLED.TXT";

    private Handler handler = new Handler();
    private File folder;

    private int palette = 0;

    private int screen = 0;
    private static final int SCREEN_BOOT = -1;
    private static final int SCREEN_HOME = 0;
    private static final int SCREEN_EDITOR = 1;
    private static final int SCREEN_SETTINGS = 2;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        folder = new File(Environment.getExternalStorageDirectory(), "AccessTerminal01");
        palette = getPreferences(0).getInt("palette", 0);
        showBootScreen();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(autosaveRunnable);
        if (screen == SCREEN_EDITOR) {
            autosaveRunnable.run();
        }
    }

    @Override
    public void onBackPressed() {
        if (screen == SCREEN_BOOT) return;
        if (screen == SCREEN_EDITOR || screen == SCREEN_SETTINGS) {
            showHome();
        } else {
            super.onBackPressed();
        }
    }

    // ------------------------------------------------------------------
    // Кольори
    // ------------------------------------------------------------------

    private int primaryColor() {
        switch (palette) {
            case 1: return Color.rgb(255, 185, 65);
            case 2: return Color.rgb(230, 230, 230);
            default: return Color.rgb(90, 255, 110);
        }
    }

    private int dimColor() {
        switch (palette) {
            case 1: return Color.rgb(140, 100, 30);
            case 2: return Color.rgb(120, 120, 120);
            default: return Color.rgb(40, 110, 50);
        }
    }

    private int barColor() {
        return Color.rgb(20, 29, 21);
    }

    // ------------------------------------------------------------------
    // Допоміжні
    // ------------------------------------------------------------------

    private TextView makeText(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(size);
        t.setPadding(4, 2, 4, 2);
        return t;
    }

    private Button makeCrtButton(String label, final Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(primaryColor());
        b.setTypeface(Typeface.MONOSPACE);
        b.setTextSize(12);
        b.setBackgroundColor(barColor());
        b.setPadding(2, 2, 2, 2);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                action.run();
            }
        });
        return b;
    }

    private void startPage() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
    }

    private void addStatusLine(String text) {
        TextView t = makeText(text, 11, dimColor());
        t.setBackgroundColor(barColor());
        root.addView(t, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24));
    }

    private void addSeparator() {
        View v = new View(this);
        v.setBackgroundColor(primaryColor());
        root.addView(v, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1));
    }

    private void addCommandBar(String[] labels, Runnable[] actions) {
        LinearLayout bar = new LinearLayout(this);
        bar.setBackgroundColor(barColor());
        for (int i = 0; i < labels.length; i++) {
            bar.addView(makeCrtButton(labels[i], actions[i]),
                    new LinearLayout.LayoutParams(0, 48, 1f));
        }
        root.addView(bar);
    }

    // ------------------------------------------------------------------
    // Заставка з растровим логотипом (OMNI FM)
    // ------------------------------------------------------------------

    private String getLogoArt() {
        return
            "  ████████╗███╗   ███╗\n" +
            "  ██╔═════╝████╗ ████║\n" +
            "  █████╗   ██╔████╔██║\n" +
            "  ██╔══╝   ██║╚██╔╝██║\n" +
            "  ██║      ██║ ╚═╝ ██║\n" +
            "  ╚═╝      ╚═╝     ╚═╝\n";
    }

    private String getRasterLogo() {
        // Компактний растровий варіант у стилі горизонтальних смуг зі скріншота
        return
            "  ████████████████  ██╗   ██╗\n" +
            "  ██    ██    ██    ████╗ ████║\n" +
            "  ████████    ██    ██╔████╔██║\n" +
            "  ██          ██    ██║╚██╔╝██║\n" +
            "  ██          ██    ██║ ╚═╝ ██║\n" +
            "  ╚═╝          ╚═╝  ╚═╝     ╚═╝\n";
    }

    private void showBootScreen() {
        screen = SCREEN_BOOT;

        startPage();

        bootText = makeText("", 14, primaryColor());
        bootText.setGravity(Gravity.CENTER);
        bootText.setPadding(0, 20, 0, 0);
        root.addView(bootText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));

        // Етапи заставки: спочатку статус, потім логотип, потім назва
        final String[] stages = new String[]{
                "OMNI OS\nBOOT IN PROGRESS\nSYSTEM DIAGNOSTICS\nMEMORY TEST OK\n",
                getRasterLogo() + "\n\n        O M N I   O S\n        v1.0  //  BOOTING\n",
                getRasterLogo() + "\n\n        O M N I   O S\n        v1.0  //  BOOTING\n\n      ACCESS GRANTED\n"
        };

        for (int i = 0; i < stages.length; i++) {
            final String s = stages[i];
            handler.postDelayed(new Runnable() {
                public void run() {
                    if (bootText != null) bootText.setText(s);
                }
            }, i * 700);
        }

        handler.postDelayed(new Runnable() {
            public void run() {
                if (screen == SCREEN_BOOT) {
                    showHome();
                }
            }
        }, 2800);
    }

    // ------------------------------------------------------------------
    // Робочий стіл (Desktop)
    // ------------------------------------------------------------------

    private void showHome() {
        screen = SCREEN_HOME;
        scroll = null;
        display = null;
        statusBar = null;
        fileLabel = null;
        bootText = null;
        desktopIcon = null;
        desktopInfo = null;

        startPage();

        addStatusLine("OMNI OS  v1.0  //  DESKTOP  //  ONLINE");

        heading = makeText("OMNI OS WORKSPACE", 18, primaryColor());
        root.addView(heading);

        addSeparator();

        // Головна зона робочого столу
        LinearLayout desktopArea = new LinearLayout(this);
        desktopArea.setOrientation(LinearLayout.HORIZONTAL);
        desktopArea.setPadding(16, 24, 16, 24);

        // Іконка tXt (листок паперу з трьома рисками)
        desktopIcon = new TextView(this);
        desktopIcon.setText(
                "  ┌──────────┐\n" +
                "  │  tXt     │\n" +
                "  │  ─────── │\n" +
                "  │  ─────── │\n" +
                "  │  ─────── │\n" +
                "  └──────────┘\n" +
                "   WORD PROCESSOR"
        );
        desktopIcon.setTextColor(primaryColor());
        desktopIcon.setTypeface(Typeface.MONOSPACE);
        desktopIcon.setTextSize(13);
        desktopIcon.setPadding(12, 12, 12, 12);
        desktopIcon.setBackgroundColor(barColor());
        desktopIcon.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                newFile();
            }
        });
        desktopArea.addView(desktopIcon);

        // Пояснення праворуч
        desktopInfo = makeText(
                "\n\n  SELECTED:\n  tXt WORD PROCESSOR\n\n" +
                "  [ENTER] / [CLICK] TO OPEN\n" +
                "  [F2] OPEN EXISTING FILE\n" +
                "  [F3] SYSTEM SETUP\n",
                12, dimColor());
        desktopArea.addView(desktopInfo);

        root.addView(desktopArea, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addSeparator();

        addCommandBar(
                new String[]{"F1 OPEN tXt", "F2 OPEN FILE", "F3 SETUP", "F4 EXIT"},
                new Runnable[]{
                        new Runnable() { public void run() { newFile(); } },
                        new Runnable() { public void run() { openFileDialog(); } },
                        new Runnable() { public void run() { showSettings(); } },
                        new Runnable() { public void run() { finish(); } }
                });
    }

    // ------------------------------------------------------------------
    // Налаштування
    // ------------------------------------------------------------------

    private void showSettings() {
        screen = SCREEN_SETTINGS;

        startPage();

        addStatusLine("OMNI OS  //  SYSTEM CONFIGURATION");

        heading = makeText("SETUP", 22, primaryColor());
        root.addView(heading);

        addSeparator();

        TextView label = makeText("PHOSPHOR COLOR", 14, primaryColor());
        root.addView(label);

        LinearLayout paletteBar = new LinearLayout(this);
        root.addView(paletteBar);

        addPaletteButton(paletteBar, "GREEN", 0);
        addPaletteButton(paletteBar, "AMBER", 1);
        addPaletteButton(paletteBar, "WHITE", 2);

        TextView note = makeText(
                "\nGREEN  - P1 phosphor (classic terminal)\nAMBER  - P3 phosphor (80s monitors)\nWHITE  - P4 phosphor (monochrome)\n",
                12, dimColor());
        root.addView(note, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addSeparator();

        addCommandBar(
                new String[]{"F1 BACK"},
                new Runnable[]{
                        new Runnable() { public void run() { showHome(); } }
                });
    }

    private void addPaletteButton(LinearLayout bar, String label, final int index) {
        Button b = makeCrtButton(label, new Runnable() {
            public void run() {
                setPalette(index);
            }
        });
        bar.addView(b, new LinearLayout.LayoutParams(0, 60, 1f));
    }

    private void setPalette(int index) {
        palette = index;
        getPreferences(0).edit().putInt("palette", index).commit();
        if (screen == SCREEN_SETTINGS) {
            showSettings();
        } else if (screen == SCREEN_EDITOR) {
            refreshDisplay();
        } else {
            showHome();
        }
    }

    // ------------------------------------------------------------------
    // Редактор (tXt)
    // ------------------------------------------------------------------

    private void newFile() {
        buffer.setLength(0);
        cursor = 0;
        fileName = "UNTITLED.TXT";
        showEditor();
    }

    private void showEditor() {
        screen = SCREEN_EDITOR;

        startPage();

        fileLabel = makeText("tXt // FILE: " + fileName + "    POS: " + cursor, 11, dimColor());
        fileLabel.setBackgroundColor(barColor());
        root.addView(fileLabel, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24));

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        display = new TextView(this);
        display.setTextColor(primaryColor());
        display.setTypeface(Typeface.MONOSPACE);
        display.setTextSize(18);
        display.setBackgroundColor(Color.BLACK);
        display.setPadding(6, 6, 6, 6);
        scroll.addView(display);

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        statusBar = makeText("", 11, dimColor());
        statusBar.setBackgroundColor(barColor());
        root.addView(statusBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24));

        addSeparator();

        addCommandBar(
                new String[]{"F1 SAVE", "F2 OPEN", "F3 NEW", "F4 EN", "F5 UA", "F6 EXIT"},
                new Runnable[]{
                        new Runnable() { public void run() { saveAsDialog(); } },
                        new Runnable() { public void run() { openFileDialog(); } },
                        new Runnable() { public void run() { newFile(); } },
                        new Runnable() { public void run() { englishLayout = true; refreshDisplay(); } },
                        new Runnable() { public void run() { englishLayout = false; refreshDisplay(); } },
                        new Runnable() { public void run() { showHome(); } }
                });

        refreshDisplay();
    }

    private void refreshDisplay() {
        if (display == null) return;

        String text = buffer.toString();
        int c = Math.max(0, Math.min(cursor, text.length()));

        String before = text.substring(0, c);
        String after = text.substring(c);

        display.setText(before + "█" + after);

        if (fileLabel != null) {
            fileLabel.setText("tXt // FILE: " + fileName + "    POS: " + cursor);
        }

        if (statusBar != null) {
            String pal = palette == 0 ? "GREEN" : palette == 1 ? "AMBER" : "WHITE";
            statusBar.setText("CHARS: " + buffer.length()
                    + "  LANG: " + (englishLayout ? "EN" : "UA")
                    + "  PHOSPHOR: " + pal);
        }

        if (scroll != null) {
            scroll.post(new Runnable() {
                public void run() {
                    if (scroll != null) {
                        scroll.fullScroll(View.FOCUS_DOWN);
                    }
                }
            });
        }
    }

    private final Runnable autosaveRunnable = new Runnable() {
        public void run() {
            if (buffer.length() == 0) return;
            final String text = buffer.toString();
            new Thread(new Runnable() {
                public void run() {
                    try {
                        if (!folder.exists()) folder.mkdirs();
                        File target = new File(folder, "AUTOSAVE.TXT");
                        Writer w = new OutputStreamWriter(new FileOutputStream(target), "UTF-8");
                        try {
                            w.write(text);
                        } finally {
                            w.close();
                        }
                    } catch (Exception ignored) {}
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

    private String sanitize(String name) {
        name = name.trim().replaceAll("[^a-zA-Z0-9 _.-]", "_");
        if (name.length() == 0) name = "UNTITLED";
        if (name.startsWith(".")) name = "_" + name;
        if (!name.toLowerCase(Locale.US).endsWith(".txt")) name += ".txt";
        return name;
    }

    private void saveAsDialog() {
        final EditText nameField = new EditText(this);
        nameField.setSingleLine(true);
        nameField.setText(fileName);
        nameField.setTypeface(Typeface.MONOSPACE);
        nameField.setTextColor(primaryColor());

        new AlertDialog.Builder(this)
                .setTitle("SAVE TXT")
                .setView(nameField)
                .setPositiveButton("SAVE", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int which) {
                        String safeName = sanitize(nameField.getText().toString());
                        try {
                            writeFile(safeName, buffer.toString());
                            fileName = safeName;
                            refreshDisplay();
                            Toast.makeText(MainActivity.this, "SAVED", Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                            showError(e);
                        }
                    }
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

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
                        String chosen = arr[index];
                        try {
                            String content = readFile(chosen);
                            fileName = chosen;
                            buffer.setLength(0);
                            buffer.append(content);
                            cursor = buffer.length();
                            showEditor();
                        } catch (Exception e) {
                            showError(e);
                        }
                    }
                })
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void showError(Exception e) {
        new AlertDialog.Builder(this)
                .setTitle("STORAGE ERROR")
                .setMessage(String.valueOf(e))
                .setPositiveButton("OK", null)
                .show();
    }

    // ------------------------------------------------------------------
    // Клавіатура
    // ------------------------------------------------------------------

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }

        if (screen == SCREEN_BOOT) {
            return true;
        }

        int code = event.getKeyCode();

        if (screen == SCREEN_HOME) {
            if (code == KeyEvent.KEYCODE_F1 || code == KeyEvent.KEYCODE_ENTER) {
                newFile();
                return true;
            }
            if (code == KeyEvent.KEYCODE_F2) { openFileDialog(); return true; }
            if (code == KeyEvent.KEYCODE_F3) { showSettings(); return true; }
            if (code == KeyEvent.KEYCODE_F4) { finish(); return true; }
            return super.dispatchKeyEvent(event);
        }

        if (screen == SCREEN_SETTINGS) {
            if (code == KeyEvent.KEYCODE_F1) { showHome(); return true; }
            return super.dispatchKeyEvent(event);
        }

        if (screen == SCREEN_EDITOR) {
            if (code == KeyEvent.KEYCODE_F1) { saveAsDialog(); return true; }
            if (code == KeyEvent.KEYCODE_F2) { openFileDialog(); return true; }
            if (code == KeyEvent.KEYCODE_F3) { newFile(); return true; }
            if (code == KeyEvent.KEYCODE_F4) { englishLayout = true; refreshDisplay(); return true; }
            if (code == KeyEvent.KEYCODE_F5) { englishLayout = false; refreshDisplay(); return true; }
            if (code == KeyEvent.KEYCODE_F6) { showHome(); return true; }
        }

        switch (code) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (cursor > 0) cursor--;
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (cursor < buffer.length()) cursor++;
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_DEL:
                if (cursor > 0) {
                    buffer.deleteCharAt(cursor - 1);
                    cursor--;
                    scheduleAutosave();
                    refreshDisplay();
                }
                return true;

            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                buffer.insert(cursor, '\n');
                cursor++;
                scheduleAutosave();
                refreshDisplay();
                return true;
        }

        int unicode = event.getUnicodeChar();

        if (!englishLayout) {
            unicode = latinToCyrillic((char) unicode);
        }

        if (unicode != 0) {
            buffer.insert(cursor, (char) unicode);
            cursor++;
            scheduleAutosave();
            refreshDisplay();
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

    private char latinToCyrillic(char c) {
        switch (c) {
            case '`': return '\'';
            case 'q': return 'й';
            case 'w': return 'ц';
            case 'e': return 'у';
            case 'r': return 'к';
            case 't': return 'е';
            case 'y': return 'н';
            case 'u': return 'г';
            case 'i': return 'ш';
            case 'o': return 'щ';
            case 'p': return 'з';
            case '[': return 'х';
            case ']': return 'ї';
            case 'a': return 'ф';
            case 's': return 'і';
            case 'd': return 'в';
            case 'f': return 'а';
            case 'g': return 'п';
            case 'h': return 'р';
            case 'j': return 'о';
            case 'k': return 'л';
            case 'l': return 'д';
            case ';': return 'ж';
            case '\'': return 'є';
            case 'z': return 'я';
            case 'x': return 'ч';
            case 'c': return 'с';
            case 'v': return 'м';
            case 'b': return 'и';
            case 'n': return 'т';
            case 'm': return 'ь';
            case ',': return 'б';
            case '.': return 'ю';
            case '/': return '.';

            case 'Q': return 'Й';
            case 'W': return 'Ц';
            case 'E': return 'У';
            case 'R': return 'К';
            case 'T': return 'Е';
            case 'Y': return 'Н';
            case 'U': return 'Г';
            case 'I': return 'Ш';
            case 'O': return 'Щ';
            case 'P': return 'З';
            case '{': return 'Х';
            case '}': return 'Ї';
            case 'A': return 'Ф';
            case 'S': return 'І';
            case 'D': return 'В';
            case 'F': return 'А';
            case 'G': return 'П';
            case 'H': return 'Р';
            case 'J': return 'О';
            case 'K': return 'Л';
            case 'L': return 'Д';
            case ':': return 'Ж';
            case '"': return 'Є';
            case 'Z': return 'Я';
            case 'X': return 'Ч';
            case 'C': return 'С';
            case 'V': return 'М';
            case 'B': return 'И';
            case 'N': return 'Т';
            case 'M': return 'Ь';
            case '<': return 'Б';
            case '>': return 'Ю';
            case '?': return ',';
        }
        return c;
    }

    private void scheduleAutosave() {
        handler.removeCallbacks(autosaveRunnable);
        handler.postDelayed(autosaveRunnable, 2000);
    }
}
