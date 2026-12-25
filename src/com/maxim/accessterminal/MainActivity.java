package com.maxim.accessterminal;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout root, toolbar;
    private EditText edit;
    private TextView heading, stats;
    private String fileName = "UNTITLED.TXT";
    private boolean amber = false, dirty = false;
    private File folder;
    private Handler h = new Handler();

    private int color() {
        return Color.rgb(amber ? 255 : 90, amber ? 185 : 255, amber ? 65 : 110);
    }

    private int px(int d) {
        return (int) (d * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        folder = new File(Environment.getExternalStorageDirectory(), "AccessTerminal01");
        amber = getPreferences(0).getBoolean("amber", false);
        home();
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color());
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(size);
        t.setPadding(px(7), px(8), px(7), px(8));
        return t;
    }

    private void page(String name) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(3, 8, 5));
        root.setPadding(px(6), px(6), px(6), px(6));
        setContentView(root);
        heading = text(name, 19);
        root.addView(heading);
        View line = new View(this);
        line.setBackgroundColor(color());
        root.addView(line, new LinearLayout.LayoutParams(-1, px(1)));
    }

    private Button button(String s, final Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(14);
        b.setTextColor(color());
        b.setTypeface(Typeface.MONOSPACE);
        b.setBackgroundColor(Color.rgb(20, 29, 21));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                r.run();
            }
        });
        return b;
    }

    private void home() {
        edit = null;
        page("ACCESS TERMINAL 01");
        root.addView(text("SYSTEM STATUS: ONLINE\nLOCAL MODE: ACTIVE\nACCESS GRANTED", 17));
        root.addView(button("01 NEW FILE", new Runnable() {
            public void run() {
                newFile();
            }
        }));
        root.addView(button("02 OPEN FILE", new Runnable() {
            public void run() {
                openFiles();
            }
        }));
        root.addView(button("03 SETTINGS", new Runnable() {
            public void run() {
                settings();
            }
        }));
    }

    private void settings() {
        page("SYSTEM CONFIGURATION");
        root.addView(button("GREEN PHOSPHOR", new Runnable() {
            public void run() {
                palette(false);
            }
        }));
        root.addView(button("AMBER PHOSPHOR", new Runnable() {
            public void run() {
                palette(true);
            }
        }));
        root.addView(button("BACK", new Runnable() {
            public void run() {
                home();
            }
        }));
    }

    private void palette(boolean a) {
        amber = a;
        getPreferences(0).edit().putBoolean("amber", a).commit();
        settings();
    }

    private void newFile() {
        fileName = "UNTITLED.TXT";
        dirty = false;
        editor("");
    }

    private void editor(String content) {
        page("EDITOR / " + fileName);
        edit = new EditText(this);
        edit.setTextColor(color());
        edit.setTypeface(Typeface.MONOSPACE);
        edit.setTextSize(18);
        edit.setBackgroundColor(Color.rgb(3, 8, 5));
        edit.setGravity(Gravity.TOP | Gravity.LEFT);
        edit.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        );
        edit.setSingleLine(false);
        edit.setText(content);
        root.addView(edit, new LinearLayout.LayoutParams(-1, 0, 1));

        stats = text("", 12);
        root.addView(stats);

        toolbar = new LinearLayout(this);
        root.addView(toolbar);

        action("SAVE", new Runnable() {
            public void run() {
                saveAs();
            }
        });
        action("OPEN", new Runnable() {
            public void run() {
                openFiles();
            }
        });
        action("NEW", new Runnable() {
            public void run() {
                guard(new Runnable() {
                    public void run() {
                        newFile();
                    }
                });
            }
        });
        action("EXIT", new Runnable() {
            public void run() {
                leave();
            }
        });

        edit.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            public void onTextChanged(CharSequence s, int start, int before, int count) {
                dirty = true;
            }

            public void afterTextChanged(Editable e) {
                counts();
                h.removeCallbacks(autosave);
                h.postDelayed(autosave, 2000);
            }
        });

        counts();
        edit.requestFocus();
    }

    private void action(String s, Runnable r) {
        toolbar.addView(button(s, r), new LinearLayout.LayoutParams(0, px(49), 1));
    }

    private void counts() {
        if (edit == null || stats == null) return;
        String raw = edit.getText().toString();
        String trimmed = raw.trim();
        int words = trimmed.length() == 0 ? 0 : trimmed.split("\\s+").length;
        stats.setText("CHARS: " + raw.length() + "  WORDS: " + words + (dirty ? "  *" : ""));
    }

    private void makeFolder() throws IOException {
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IOException("Cannot create storage folder");
        }
    }

    private void write(String name, String s) throws IOException {
        makeFolder();
        File f = new File(folder, name);
        File temp = new File(folder, name + ".tmp");
        Writer w = new OutputStreamWriter(new FileOutputStream(temp), "UTF-8");
        try {
            w.write(s);
        } finally {
            w.close();
        }
        if (f.exists() && !f.delete()) {
            throw new IOException("Cannot replace file");
        }
        if (!temp.renameTo(f)) {
            throw new IOException("Cannot finalize file");
        }
    }

    private String read(String name) throws IOException {
        Reader in = new InputStreamReader(new FileInputStream(new File(folder, name)), "UTF-8");
        StringBuilder b = new StringBuilder();
        char[] c = new char[4096];
        int n;
        try {
            while ((n = in.read(c)) != -1) {
                b.append(c, 0, n);
            }
        } finally {
            in.close();
        }
        return b.toString();
    }

    private final Runnable autosave = new Runnable() {
        public void run() {
            if (edit != null && dirty) {
                try {
                    write("AUTOSAVE.TXT", edit.getText().toString());
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Autosave error", Toast.LENGTH_SHORT).show();
                }
            }
        }
    };

    private String safe(String n) {
        n = n.trim().replaceAll("[^a-zA-Z0-9 _.-]", "_");
        if (n.length() == 0) n = "UNTITLED";
        if (n.startsWith(".")) n = "_" + n;
        if (!n.toLowerCase(Locale.US).endsWith(".txt")) n += ".txt";
        return n;
    }

    private void saveAs() {
        if (edit == null) return;
        final EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setText(fileName);
        new AlertDialog.Builder(this)
            .setTitle("SAVE TXT")
            .setView(name)
            .setPositiveButton("SAVE", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    String n = safe(name.getText().toString());
                    try {
                        write(n, edit.getText().toString());
                        fileName = n;
                        dirty = false;
                        heading.setText("EDITOR / " + n);
                        counts();
                        Toast.makeText(MainActivity.this, "SAVED", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        error(e);
                    }
                }
            })
            .setNegativeButton("CANCEL", null)
            .show();
    }

    private void openFiles() {
        if (!folder.exists()) folder.mkdirs();
        File[] fs = folder.listFiles();
        ArrayList<String> list = new ArrayList<String>();
        if (fs != null) {
            for (File f : fs) {
                if (f.isFile() && f.getName().toLowerCase(Locale.US).endsWith(".txt")) {
                    list.add(f.getName());
                }
            }
        }
        Collections.sort(list);
        if (list.size() == 0) {
            new AlertDialog.Builder(this)
                .setMessage("No TXT files in " + folder.getAbsolutePath())
                .setPositiveButton("OK", null)
                .show();
            return;
        }
        final String[] files = list.toArray(new String[list.size()]);
        new AlertDialog.Builder(this)
            .setTitle("OPEN TXT")
            .setItems(files, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int i) {
                    final String n = files[i];
                    guard(new Runnable() {
                        public void run() {
                            try {
                                String s = read(n);
                                fileName = n;
                                dirty = false;
                                editor(s);
                            } catch (Exception e) {
                                error(e);
                            }
                        }
                    });
                }
            })
            .setNegativeButton("CANCEL", null)
            .show();
    }

    private void guard(final Runnable next) {
        if (!dirty) {
            next.run();
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle("UNSAVED CHANGES")
            .setMessage("Recovery copy will be saved as AUTOSAVE.TXT. Continue?")
            .setPositiveButton("CONTINUE", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    h.removeCallbacks(autosave);
                    try {
                        if (edit != null) write("AUTOSAVE.TXT", edit.getText().toString());
                    } catch (Exception ignored) {}
                    next.run();
                }
            })
            .setNegativeButton("CANCEL", null)
            .show();
    }

    private void leave() {
        guard(new Runnable() {
            public void run() {
                home();
            }
        });
    }

    private void error(Exception e) {
        new AlertDialog.Builder(this)
            .setTitle("STORAGE ERROR")
            .setMessage(e.toString())
            .setPositiveButton("OK", null)
            .show();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            int meta = e.getMetaState();
            boolean ctrl = (meta & 0x00001000) != 0 || (meta & 0x00002000) != 0;
            if (ctrl) {
                switch (e.getKeyCode()) {
                    case KeyEvent.KEYCODE_S:
                        if (edit != null) {
                            saveAs();
                            return true;
                        }
                        break;
                    case KeyEvent.KEYCODE_O:
                        openFiles();
                        return true;
                    case KeyEvent.KEYCODE_N:
                        if (edit != null) {
                            guard(new Runnable() {
                                public void run() {
                                    newFile();
                                }
                            });
                        } else {
                            newFile();
                        }
                        return true;
                }
            }
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onBackPressed() {
        if (edit != null) leave();
        else home();
    }

    @Override
    protected void onPause() {
        super.onPause();
        h.removeCallbacks(autosave);
    }
}
```[cite: 1, 2, 3]
