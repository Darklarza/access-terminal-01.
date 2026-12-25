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
    private StringBuilder buffer = new StringBuilder();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        TextView heading = new TextView(this);
        heading.setText("DIAGNOSTIC TERMINAL");
        heading.setTextColor(Color.GREEN);
        heading.setTypeface(Typeface.MONOSPACE);
        heading.setTextSize(18);
        root.addView(heading);

        display = new TextView(this);
        display.setTextColor(Color.GREEN);
        display.setTypeface(Typeface.MONOSPACE);
        display.setTextSize(18);
        display.setBackgroundColor(Color.BLACK);
        display.setText("READY\n");
        root.addView(display);

        setContentView(root);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event);
        }

        int code = event.getKeyCode();

        if (code == KeyEvent.KEYCODE_DEL) {
            if (buffer.length() > 0) {
                buffer.deleteCharAt(buffer.length() - 1);
            }
            display.setText(buffer.toString());
            return true;
        }

        if (code == KeyEvent.KEYCODE_ENTER) {
            buffer.append('\n');
            display.setText(buffer.toString());
            return true;
        }

        int unicode = event.getUnicodeChar();
        if (unicode != 0) {
            buffer.append((char) unicode);
            display.setText(buffer.toString());
            return true;
        }

        return super.dispatchKeyEvent(event);
    }
}
