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
    private StringBuilder buffer = new StringBuilder();
    private int cursor = 0;
    private boolean englishLayout = true;
    private Handler handler = new Handler();
    private File folder;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        folder = new File(Environment.getExternalStorageDirectory(), "AccessTerminal01");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        TextView heading = new TextView(this);
        heading.setText("STEP 5 TERMINAL");
        heading.setTextColor(Color.GREEN);
        heading.setTypeface(Typeface.MONOSPACE);
        heading.setTextSize(18);
        root.addView(heading);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        display = new TextView(this);
        display.setTextColor(Color.GREEN);
        display.setTypeface(Typeface.MONOSPACE);
        display.setTextSize(18);
        display.setBackgroundColor(Color.BLACK);
        scroll.addView(display);

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        stats = new TextView(this);
        stats.setTextColor(Color.GREEN);
        stats.setTypeface(Typeface.MONOSPACE);
        stats.setTextSize(12);
        root.addView(stats);

        LinearLayout langBar = new LinearLayout(this);
        root.addView(langBar);

        Button enBtn = new Button(this);
        enBtn.setText("EN");
        enBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                englishLayout = true;
                refreshDisplay();
            }
        });
        langBar.addView(enBtn, new LinearLayout.LayoutParams(0, 80, 1f));

        Button uaBtn = new Button(this);
        uaBtn.setText("UA");
        uaBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                englishLayout = false;
                refreshDisplay();
            }
        });
        langBar.addView(uaBtn, new LinearLayout.LayoutParams(0, 80, 1f));

        setContentView(root);
        refreshDisplay();
    }

    private void refreshDisplay() {
        if (display == null) return;

        String text = buffer.toString();
        int c = Math.max(0, Math.min(cursor, text.length()));

        String before = text.substring(0, c);
        String after = text.substring(c);

        display.setText(before + "█" + after);

        if (stats != null) {
            stats.setText("CHARS: " + buffer.length()
                    + "  CURSOR: " + cursor
                    + "  LANG: " + (englishLayout ? "EN" : "UA"));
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

        if ((event.isAltPressed() || event.isCtrlPressed())
                && (code == KeyEvent.KEYCODE_SHIFT_LEFT
                    || code == KeyEvent.KEYCODE_SHIFT_RIGHT)) {
            englishLayout = !englishLayout;
            refreshDisplay();
            return true;
        }

        if (event.isCtrlPressed()) {
            switch (code) {
                case KeyEvent.KEYCODE_S:
                    // поки нічого не робимо, тільки перехоплюємо
                    return true;
                case KeyEvent.KEYCODE_O:
                    return true;
                case KeyEvent.KEYCODE_N:
                    return true;
                case KeyEvent.KEYCODE_Q:
                    return true;
            }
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

        if (!englishLayout && unicode >= 'a' && unicode <= 'z') {
            unicode = latinToCyrillic((char) unicode);
        } else if (!englishLayout && unicode >= 'A' && unicode <= 'Z') {
            unicode = latinToCyrillic((char) unicode);
        }

        if (unicode != 0 && !event.isCtrlPressed() && !event.isAltPressed()) {
            buffer.insert(cursor, (char) unicode);
            cursor++;
            scheduleAutosave();
            refreshDisplay();
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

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
}
