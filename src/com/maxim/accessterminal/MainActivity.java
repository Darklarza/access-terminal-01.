package com.maxim.accessterminal;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.text.InputType;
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
    private LinearLayout toolbar;
    private ScrollView scroll;
    private TextView display;
    private TextView heading;
    private TextView stats;

    private String fileName = "UNTITLED.TXT";
    private boolean amber = false;
    private boolean dirty = false;
    private boolean englishLayout = true; // true = EN, false = UA
    private File folder;

    private final StringBuilder buffer = new StringBuilder();
    private int cursor = 0;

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
        if (display != null && dirty) {
            try {
                writeFile("AUTOSAVE.TXT", buffer.toString());
            } catch (Exception ignored) {}
        }
    }

    @Override
    public void onBackPressed() {
        if (display != null) {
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
        b.setTextSize(13);
        b.setTextColor(color());
        b.setTypeface(Typeface.MONOSPACE);
        b.setBackgroundColor(Color.rgb(20, 29, 21));
        b.setPadding(px(2), px(2), px(2), px(2));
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
        display = null;
        stats = null;
        toolbar = null;
        scroll = null;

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
        buffer.setLength(0);
        cursor = 0;
        showEditor();
    }

    // ------------------------------------------------------------------
    // Редактор на TextView
    // ------------------------------------------------------------------

    private void showEditor() {
        startPage("EDITOR / " + fileName);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(3, 8, 5));
        scroll.setFillViewport(true);

        display = new TextView(this);
        display.setTextColor(color());
        display.setTypeface(Typeface.MONOSPACE);
        display.setTextSize(18);
        display.setBackgroundColor(Color.rgb(3, 8, 5));
        display.setGravity(Gravity.TOP | Gravity.LEFT);
        display.setPadding(px(4), px(4), px(4), px(4));
        display.setFocusable(true);
        display.setFocusableInTouchMode(true);

        scroll.addView(display, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f));

        stats = makeText("", 12);
        root.addView(stats);

        // Верхня панель кнопок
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

        // Панель мови
        LinearLayout langBar = new LinearLayout(this);
        root.addView(langBar);

        Button enBtn = makeButton("EN", new Runnable() {
            public void run() {
                englishLayout = true;
                updateLangButtons();
            }
        });
        langBar.addView(enBtn, new LinearLayout.LayoutParams(0, px(45), 1f));

        Button uaBtn = makeButton("UA", new Runnable() {
            public void run() {
                englishLayout = false;
                updateLangButtons();
            }
        });
        langBar.addView(uaBtn, new LinearLayout.LayoutParams(0, px(45), 1f));

        display.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                display.requestFocus();
            }
        });

        refreshDisplay();
        display.requestFocus();
    }

    private void updateLangButtons() {
        // Просто перемальовуємо текст, щоб було видно активну мову
        refreshDisplay();
    }

    private void addToolbarButton(String label, Runnable action) {
        toolbar.addView(makeButton(label, action),
                new LinearLayout.LayoutParams(0, px(49), 1f));
    }

    // ------------------------------------------------------------------
    // Відображення тексту з курсором
    // ------------------------------------------------------------------

    private void refreshDisplay() {
        if (display == null) return;

        String text = buffer.toString();
        int c = Math.max(0, Math.min(cursor, text.length()));

        String before = text.substring(0, c);
        String after = text.substring(c);

        String cursorChar = "█";
        String shown = before + cursorChar + after;

        display.setText(shown);

        String lang = englishLayout ? "EN" : "UA";
        String text2 = buffer.toString();
        int len = text2.length();
        int words = 0;
        boolean inWord = false;
        for (int i = 0; i < len; i++) {
            char ch = text2.charAt(i);
            if (Character.isWhitespace(ch)) {
                inWord = false;
            } else if (!inWord) {
                inWord = true;
                words++;
            }
        }
        stats.setText("CHARS: " + len + "  WORDS: " + words
                + "  LANG: " + lang + (dirty ? "  *" : ""));

        handler.post(new Runnable() {
            public void run() {
                if (scroll != null && display != null && display.getLayout() != null) {
                    int line = display.getLayout().getLineForOffset(cursor);
                    int y = display.getLayout().getLineTop(line);
                    scroll.scrollTo(0, Math.max(0, y - px(40)));
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // Автозбереження
    // ------------------------------------------------------------------

    private final Runnable autosaveRunnable = new Runnable() {
        public void run() {
            if (display == null || !dirty) return;
            final String text = buffer.toString();
            new Thread(new Runnable() {
                public void run() {
                    try {
                        writeFile("AUTOSAVE.TXT", text);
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

    // ------------------------------------------------------------------
    // Діалоги
    // ------------------------------------------------------------------

    private void saveAsDialog() {
        if (display == null) return;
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
                            writeFile(safeName, buffer.toString());
                            fileName = safeName;
                            dirty = false;
                            heading.setText("EDITOR / " + safeName);
                            refreshDisplay();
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
                                    buffer.setLength(0);
                                    buffer.append(content);
                                    cursor = buffer.length();
                                    showEditor();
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
                        if (display != null) {
                            try {
                                writeFile("AUTOSAVE.TXT", buffer.toString());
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

    private void showError(Exception e) {
        new AlertDialog.Builder(this)
                .setTitle("STORAGE ERROR")
                .setMessage(String.valueOf(e))
                .setPositiveButton("OK", null)
                .show();
    }

    // ------------------------------------------------------------------
    // Обробка клавіатури
    // ------------------------------------------------------------------

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }

        int code = event.getKeyCode();

        // Перемикання мови Alt+Shift або Ctrl+Shift
        if ((event.isAltPressed() || event.isCtrlPressed())
                && (code == KeyEvent.KEYCODE_SHIFT_LEFT
                    || code == KeyEvent.KEYCODE_SHIFT_RIGHT)) {
            englishLayout = !englishLayout;
            refreshDisplay();
            return true;
        }

        // Ctrl-комбінації
        if (event.isCtrlPressed()) {
            switch (code) {
                case KeyEvent.KEYCODE_S:
                    if (display != null) { saveAsDialog(); return true; }
                    break;
                case KeyEvent.KEYCODE_O:
                    openFileDialog();
                    return true;
                case KeyEvent.KEYCODE_N:
                    if (display != null) {
                        confirmDiscard(new Runnable() {
                            public void run() { newFile(); }
                        });
                    } else {
                        newFile();
                    }
                    return true;
                case KeyEvent.KEYCODE_Q:
                    if (display != null) { leaveEditor(); return true; }
                    break;
            }
        }

        if (display == null) {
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

            case KeyEvent.KEYCODE_DPAD_UP: {
                int lineStart = findLineStart(cursor);
                if (lineStart == 0) return true;
                int prevLineStart = findLineStart(lineStart - 1);
                int col = cursor - lineStart;
                int prevLen = lineStart - 1 - prevLineStart;
                cursor = prevLineStart + Math.min(col, prevLen);
                refreshDisplay();
                return true;
            }

            case KeyEvent.KEYCODE_DPAD_DOWN: {
                int lineStart = findLineStart(cursor);
                int lineEnd = findLineEnd(cursor);
                if (lineEnd >= buffer.length()) return true;
                int nextLineStart = lineEnd + 1;
                int col = cursor - lineStart;
                int nextLineEnd = findLineEnd(nextLineStart);
                int nextLen = nextLineEnd - nextLineStart;
                cursor = nextLineStart + Math.min(col, nextLen);
                refreshDisplay();
                return true;
            }

            case KeyEvent.KEYCODE_MOVE_HOME:
                cursor = findLineStart(cursor);
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_MOVE_END:
                cursor = findLineEnd(cursor);
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_DEL:
                if (cursor > 0) {
                    buffer.deleteCharAt(cursor - 1);
                    cursor--;
                    dirty = true;
                    scheduleAutosave();
                    refreshDisplay();
                }
                return true;

            case KeyEvent.KEYCODE_FORWARD_DEL:
                if (cursor < buffer.length()) {
                    buffer.deleteCharAt(cursor);
                    dirty = true;
                    scheduleAutosave();
                    refreshDisplay();
                }
                return true;

            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                buffer.insert(cursor, '\n');
                cursor++;
                dirty = true;
                scheduleAutosave();
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_TAB:
                buffer.insert(cursor, "    ");
                cursor += 4;
                dirty = true;
                scheduleAutosave();
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_ESCAPE:
                leaveEditor();
                return true;
        }

        // Друковані символи
        int unicode = event.getUnicodeChar();

        // Якщо увімкнено українську розкладку — конвертуємо латинські
        // символи у відповідні кириличні (стандартна розкладка ЙЦУКЕН)
        if (!englishLayout && unicode >= 'a' && unicode <= 'z') {
            unicode = latinToCyrillic((char) unicode);
        } else if (!englishLayout && unicode >= 'A' && unicode <= 'Z') {
            unicode = latinToCyrillic((char) unicode);
        }

        if (unicode != 0 && !event.isCtrlPressed() && !event.isAltPressed()) {
            buffer.insert(cursor, (char) unicode);
            cursor++;
            dirty = true;
            scheduleAutosave();
            refreshDisplay();
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

    // Перетворення латинської розкладки на кириличну (ЙЦУКЕН)
    private char latinToCyrillic(char c) {
        String from = "`qwertyuiop[]asdfghjkl;'zxcvbnm,.QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>";
        String to   = "ёйцукенгшщзхїфівапролджєячсмитьбюЁЙЦУКЕНГШЩЗХЇФІВАПРОЛДЖЄЯЧСМИТЬБЮ";
        int i = from.indexOf(c);
        if (i >= 0 && i < to.length()) {
            return to.charAt(i);
        }
        return c;
    }

    private void scheduleAutosave() {
        handler.removeCallbacks(autosaveRunnable);
        handler.postDelayed(autosaveRunnable, 2000);
    }

    private int findLineStart(int pos) {
        int i = Math.min(pos, buffer.length());
        while (i > 0 && buffer.charAt(i - 1) != '\n') i--;
        return i;
    }

    private int findLineEnd(int pos) {
        int i = Math.max(0, Math.min(pos, buffer.length()));
        while (i < buffer.length() && buffer.charAt(i) != '\n') i++;
        return i;
    }
}
