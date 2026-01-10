package com.marshall_app.marshall;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import io.github.rosemoe.sora.widget.CodeEditor;


public class CodeEditorActivity extends AppCompatActivity {

    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_NEW = "new";

    private static final int REQ_OPEN_FILE = 100;

    private CodeEditor editor;
    private File currentFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_code_editor);

        editor = findViewById(R.id.codeEditor);
        ImageButton btnOpen = findViewById(R.id.btn_open);
        ImageButton btnSaveAs = findViewById(R.id.btn_save_as);
        editor.setTypefaceText(Typeface.MONOSPACE); // Use Monospace Typeface
        editor.setNonPrintablePaintingFlags(
                CodeEditor.FLAG_DRAW_WHITESPACE_LEADING | CodeEditor.FLAG_DRAW_LINE_SEPARATOR | CodeEditor.FLAG_DRAW_WHITESPACE_IN_SELECTION); // Show Non-Printable Characters



        // ---------- Editor setup ----------

        editor.setTypefaceText(Typeface.MONOSPACE);
        editor.setTextSize(14);
        editor.setEditable(true);

        // ---------- Buttons ----------
        btnOpen.setOnClickListener(v -> openFile());
        btnSaveAs.setOnClickListener(v -> saveAs());

        // ---------- Load file if passed ----------
        Intent intent = getIntent();
        if (intent.getBooleanExtra(EXTRA_NEW, false)) {
            editor.setText("# Hello, world!\n");
        } else if (intent.hasExtra(EXTRA_PATH)) {
            currentFile = new File(intent.getStringExtra(EXTRA_PATH));
            loadFile(currentFile);
        }
    }

    // ================= FILE ACTIONS =================

    private void openFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, REQ_OPEN_FILE);
    }

    private void loadFile(File file) {
        try {
            byte[] data = java.nio.file.Files.readAllBytes(file.toPath());
            editor.setText(new String(data, StandardCharsets.UTF_8));
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка загрузки файла", Toast.LENGTH_SHORT).show();
        }
    }

    private void save() {
        if (currentFile == null) {
            saveAs();
            return;
        }

        try (FileWriter writer = new FileWriter(currentFile)) {
            writer.write(editor.getText().toString());
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка сохранения", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveAs() {
        EditText input = new EditText(this);
        input.setHint("script.py");

        new AlertDialog.Builder(this)
                .setTitle("Сохранить как")
                .setView(input)
                .setPositiveButton("OK", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.endsWith(".py")) name += ".py";
                    currentFile = new File(getFilesDir(), name);
                    save();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ================= RESULT =================

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_OPEN_FILE && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            try {
                assert uri != null;
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    assert in != null;
                    byte[] bytes = in.readAllBytes();
                    editor.setText(new String(bytes, StandardCharsets.UTF_8));
                    currentFile = null;
                }
            } catch (Exception e) {
                Toast.makeText(this, "Ошибка открытия файла", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
