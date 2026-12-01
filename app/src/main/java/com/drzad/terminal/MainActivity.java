package com.drzad.terminal;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int GREEN = Color.parseColor("#00ff66");
    private TextView out;
    private ScrollView scroll;
    private EditText input;
    private Process proc;
    private OutputStream stdin;
    private final List<String> history = new ArrayList<>();
    private int histPos = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(12, 12, 12, 12);

        scroll = new ScrollView(this);
        out = new TextView(this);
        out.setTextColor(GREEN);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextSize(13);
        out.setTextIsSelectable(true);
        scroll.addView(out);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout keys = new LinearLayout(this);
        keys.setOrientation(LinearLayout.HORIZONTAL);
        keys.setGravity(Gravity.CENTER);
        String[] labels = {"CTRL+C", "TAB", "↑", "↓", "CLEAR"};
        for (final String l : labels) {
            Button k = new Button(this);
            k.setText(l);
            k.setTextColor(GREEN);
            k.setBackgroundColor(Color.parseColor("#111111"));
            k.setTextSize(11);
            k.setOnClickListener(v -> onKey(l));
            keys.addView(k, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        root.addView(keys, new LinearLayout.LayoutParams(-1, -2));

        input = new EditText(this);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setHint("❯ ketik perintah");
        input.setTypeface(Typeface.MONOSPACE);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v, a, e) -> { send(); return true; });
        root.addView(input, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        append("DRZAD Terminal v1.0\nketik perintah shell Android, contoh: ls, pwd, id\n\n");
        startShell();
    }

    private void startShell() {
        try {
            ProcessBuilder pb = new ProcessBuilder("/system/bin/sh");
            pb.directory(getFilesDir());
            pb.environment().put("HOME", getFilesDir().getAbsolutePath());
            pb.environment().put("TERM", "dumb");
            pb.redirectErrorStream(true);
            proc = pb.start();
            stdin = proc.getOutputStream();
            new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                    char[] buf = new char[2048];
                    int n;
                    while ((n = r.read(buf)) != -1) append(new String(buf, 0, n));
                } catch (IOException ignored) { }
                append("\n[shell berhenti]\n");
            }).start();
        } catch (IOException e) {
            append("gagal memulai shell: " + e.getMessage() + "\n");
        }
    }

    private void send() {
        String cmd = input.getText().toString();
        input.setText("");
        if (cmd.equals("clear")) { out.setText(""); return; }
        if (!cmd.isEmpty()) { history.add(cmd); histPos = history.size(); }
        append("❯ " + cmd + "\n");
        write(cmd + "\n");
    }

    private void write(String s) {
        try {
            if (stdin != null) { stdin.write(s.getBytes()); stdin.flush(); }
        } catch (IOException e) {
            append("[tulis gagal] " + e.getMessage() + "\n");
        }
    }

    private void onKey(String k) {
        switch (k) {
            case "CTRL+C":
                if (proc != null) proc.destroy();
                append("^C\n");
                startShell();
                break;
            case "TAB":
                input.getText().insert(input.getSelectionStart(), "  ");
                break;
            case "↑":
                if (histPos > 0) { histPos--; input.setText(history.get(histPos)); input.setSelection(input.length()); }
                break;
            case "↓":
                if (histPos < history.size() - 1) { histPos++; input.setText(history.get(histPos)); }
                else { histPos = history.size(); input.setText(""); }
                input.setSelection(input.length());
                break;
            case "CLEAR":
                out.setText("");
                break;
        }
    }

    private void append(final String s) {
        runOnUiThread(() -> {
            out.append(s);
            scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    @Override
    protected void onDestroy() {
        if (proc != null) proc.destroy();
        super.onDestroy();
    }
}
