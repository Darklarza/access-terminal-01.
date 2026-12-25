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

    private ScrollView scroll;
    private TextView display;
    private TextView stats;
    private TextView heading;
    private LinearLayout paletteBar;
    private LinearLayout langBar;

    private StringBuilder buffer = new StringBuilder();
    private int cursor = 0;
    private boolean englishLayout = true;

    private Handler handler = new Handler();
    private File folder;

    // 0 = GREEN (P1), 1 = AMBER (P3), 2 = WHITE (P4)
    private int palette = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        folder = new File(Environment.getExternalStorageDirectory(), "AccessTerminal01");
        palette = getPreferences(0).getInt("palette", 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        heading = new TextView(this);
        heading.setText("STEP 6B TERMINAL");
        heading.setTypeface(Typeface.MONOSPACE);
        heading.setTextSize(18);
        root.addView(heading);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        display = new TextView(this);
        display.setTypeface(Typeface.MONOSPACE);
        display.setTextSize(18);
        display.setBackgroundColor(Color.BLACK);
        scroll.addView(display);

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        stats = new TextView(this);
        stats.setTypeface(Typeface.MONOSPACE);
        stats.setTextSize(12);
        root.addView(stats);

        paletteBar = new LinearLayout(this);
        root.addView(paletteBar);

        addPaletteButton("GREEN", 0);
        addPaletteButton("AMBER", 1);
        addPaletteButton("WHITE", 2);

        langBar = new LinearLayout(this);
        root.addView(langBar);

        Button enBtn = makeCrtButton("EN");
        enBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                englishLayout = true;
                refreshDisplay();
            }
        });
        langBar.addView(enBtn, new LinearLayout.LayoutParams(0, 80, 1f));

        Button uaBtn = makeCrtButton("UA");
        uaBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                englishLayout = false;
                refreshDisplay();
            }
        });
        langBar.addView(uaBtn, new LinearLayout.LayoutParams(0, 80, 1f));

        setContentView(root);
        applyColors();
        refreshDisplay();
    }

    // ------------------------------------------------------------------
    // Кольори
    // ------------------------------------------------------------------

    private int primaryColor() {
        switch (palette) {
            case 1: return Color.rgb(255, 185, 65);   // AMBER
            case 2: return Color.rgb(230, 230, 230);  // WHITE
            default: return Color.rgb(90, 255, 110);  // GREEN
        }
    }

    private void applyColors() {
        int c = primaryColor();
        if (heading != null) heading.setTextColor(c);
        if (display != null) display.setTextColor(c);
        if (stats != null) stats.setTextColor(c);

        applyButtonColors(paletteBar, c);
        applyButtonColors(langBar, c);
    }

    private void applyButtonColors(LinearLayout bar, int color) {
        if (bar == null) return;
        for (int i = 0; i < bar.getChildCount(); i++) {
            View v = bar.getChildAt(i);
            if (v instanceof Button) {
                ((Button) v).setTextColor(color);
            }
        }
    }

    private void addPaletteButton(String label, final int index) {
        Button b = makeCrtButton(label);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                setPalette(index);
            }
        });
        paletteBar.addView(b, new LinearLayout.LayoutParams(0, 60, 1f));
    }

    private Button makeCrtButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTypeface(Typeface.MONOSPACE);
        b.setTextSize(14);
        b.setBackgroundColor(Color.rgb(20, 29, 21));
        b.setPadding(2, 2, 2, 2);
        b.setTextColor(primaryColor());
        return b;
    }

    private void setPalette(int index) {
        palette = index;
        getPreferences(0).edit().putInt("palette", index).commit();
        applyColors();
        refreshDisplay();
    }

    // ------------------------------------------------------------------
    // Відображення
    // ------------------------------------------------------------------

    private void refreshDisplay() {
        if (display == null) return;

        String text = buffer.toString();
        int c = Math.max(0, Math.min(cursor, text.length()));

        String before = text.substring(0, c);
        String after = text.substring(c);

        display.setText(before + "█" + after);

        if (stats != null) {
            String pal = palette == 0 ? "GREEN" : palette == 1 ? "AMBER" : "WHITE";
            stats.setText("CHARS: " + buffer.length()
                    + "  CURSOR: " + cursor
                    + "  LANG: " + (englishLayout ? "EN" : "UA")
                    + "  PAL: " + pal);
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
