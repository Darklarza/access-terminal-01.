package com.maxim.accessterminal;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

public class MainActivity extends Activity {

    private LinearLayout root;
    private ScrollView scroll;
    private TextView display;
    private TextView statusBar;
    private TextView fileLabel;
    private LinearLayout commandBar;
    private LinearLayout settingsBar;
    private TextView heading;

    private StringBuilder buffer = new StringBuilder();
    private int cursor = 0;
    private boolean englishLayout = true;

    private Handler handler = new Handler();
    private File folder;

    // 0 = GREEN (P1), 1 = AMBER (P3), 2 = WHITE (P4)
    private int palette = 0;

    // Екрани: HOME, EDITOR, SETTINGS
    private int screen = 0;
    private static final int SCREEN_HOME = 0;
    private static final int SCREEN_EDITOR = 1;
    private static final int SCREEN_SETTINGS = 2;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        folder = new File(Environment.getExternalStorageDirectory(), "AccessTerminal01");
        palette = getPreferences(0).getInt("palette", 0);
        showHome();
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
        if (screen == SCREEN_EDITOR) {
            showHome();
        } else if (screen == SCREEN_SETTINGS) {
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
    // Головний екран (стиль WP-80)
    // ------------------------------------------------------------------

    private void showHome() {
        screen = SCREEN_HOME;
        scroll = null;
        display = null;
        statusBar = null;
        fileLabel = null;
        commandBar = null;
        settingsBar = null;

        startPage();

        // Верхній статус
        addStatusLine("ACCESS TERMINAL 01  //  SYSTEM ONLINE");

        // Заголовок
        heading = makeText("ACCESS TERMINAL 01", 22, primaryColor());
        root.addView(heading);

        addSeparator();

        // Робоча область
        TextView info = makeText(
                "\n  LOCAL MODE: ACTIVE\n  ACCESS GRANTED\n\n  SELECT COMMAND",
                15, primaryColor());
        root.addView(info, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addSeparator();

        // Нижній рядок команд (як F-клавіші WP-80)
        addCommandBar(
                new String[]{"F1 NEW", "F2 OPEN", "F3 SETUP", "F4 EXIT"},
                new Runnable[]{
                        new Runnable() { public void run() { newFile(); } },
                        new Runnable() { public void run() { /* open placeholder */ } },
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

        addStatusLine("ACCESS TERMINAL 01  //  SYSTEM CONFIGURATION");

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
            showEditor();
        } else {
            showHome();
        }
    }

    // ------------------------------------------------------------------
    // Редактор (стиль WP-80)
    // ------------------------------------------------------------------

    private void newFile() {
        buffer.setLength(0);
        cursor = 0;
        showEditor();
    }

    private void showEditor() {
        screen = SCREEN_EDITOR;

        startPage();

        // Верхній статус: назва файлу + позиція
        fileLabel = makeText("UNTITLED.TXT", 11, dimColor());
        fileLabel.setBackgroundColor(barColor());
        root.addView(fileLabel, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24));

        // Робоча область тексту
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

        // Нижній статус
        statusBar = makeText("", 11, dimColor());
        statusBar.setBackgroundColor(barColor());
        root.addView(statusBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 24));

        addSeparator();

        // Нижній рядок команд (F-клавіші)
        addCommandBar(
                new String[]{"F1 SAVE", "F2 OPEN", "F3 NEW", "F4 SETUP", "F5 EXIT"},
                new Runnable[]{
                        new Runnable() { public void run() { /* save placeholder */ } },
                        new Runnable() { public void run() { /* open placeholder */ } },
                        new Runnable() { public void run() { newFile(); } },
                        new Runnable() { public void run() { showSettings(); } },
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
            fileLabel.setText("FILE: UNTITLED.TXT    POS: " + cursor);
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

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }

        int code = event.getKeyCode();

        // F-клавіші
        if (code == KeyEvent.KEYCODE_F1) {
            if (screen == SCREEN_HOME) { newFile(); return true; }
            if (screen == SCREEN_SETTINGS) { showHome(); return true; }
            if (screen == SCREEN_EDITOR) { /* save placeholder */ return true; }
        }
        if (code == KeyEvent.KEYCODE_F2) {
            if (screen == SCREEN_HOME) { /* open placeholder */ return true; }
            if (screen == SCREEN_EDITOR) { /* open placeholder */ return true; }
        }
        if (code == KeyEvent.KEYCODE_F3) {
            if (screen == SCREEN_HOME) { showSettings(); return true; }
            if (screen == SCREEN_EDITOR) { newFile(); return true; }
        }
        if (code == KeyEvent.KEYCODE_F4) {
            if (screen == SCREEN_HOME) { finish(); return true; }
            if (screen == SCREEN_EDITOR) { showSettings(); return true; }
        }
        if (code == KeyEvent.KEYCODE_F5) {
            if (screen == SCREEN_EDITOR) { showHome(); return true; }
        }

        if (screen != SCREEN_EDITOR) {
            return super.dispatchKeyEvent(event);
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
