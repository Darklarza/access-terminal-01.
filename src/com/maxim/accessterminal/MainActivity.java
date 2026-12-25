package com.maxim.accessterminal;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView display;
    private TextView stats;
    private StringBuilder buffer = new StringBuilder();
    private int cursor = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        TextView heading = new TextView(this);
        heading.setText("STEP 3 TERMINAL");
        heading.setTextColor(Color.GREEN);
        heading.setTypeface(Typeface.MONOSPACE);
        heading.setTextSize(18);
        root.addView(heading);

        display = new TextView(this);
        display.setTextColor(Color.GREEN);
        display.setTypeface(Typeface.MONOSPACE);
        display.setTextSize(18);
        display.setBackgroundColor(Color.BLACK);
        root.addView(display);

        stats = new TextView(this);
        stats.setTextColor(Color.GREEN);
        stats.setTypeface(Typeface.MONOSPACE);
        stats.setTextSize(12);
        root.addView(stats);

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
            stats.setText("CHARS: " + buffer.length() + "  CURSOR: " + cursor);
        }
    }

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
                    refreshDisplay();
                }
                return true;

            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                buffer.insert(cursor, '\n');
                cursor++;
                refreshDisplay();
                return true;
        }

        int unicode = event.getUnicodeChar();
        if (unicode != 0) {
            buffer.insert(cursor, (char) unicode);
            cursor++;
            refreshDisplay();
            return true;
        }

        return super.dispatchKeyEvent(event);
    }
}
