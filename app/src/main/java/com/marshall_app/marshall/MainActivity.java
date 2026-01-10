package com.marshall_app.marshall;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.marshall_app.marshall.models.ScriptItem;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public class MainActivity extends AppCompatActivity
        implements ScriptAdapter.OnScriptActionListener {

    private ScriptAdapter adapter;
    private final List<ScriptItem> scriptList = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private ImageButton fabAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fabAdd = findViewById(R.id.fab_add);
        RecyclerView recyclerScripts = findViewById(R.id.recycler_scripts);

        recyclerScripts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScriptAdapter(this);
        recyclerScripts.setAdapter(adapter);

        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        loadTestScripts();
        updateList();

        fabAdd.setOnClickListener(v -> showAddScriptDialog());
    }

    private void loadTestScripts() {
        File dir = getFilesDir();
        File file1 = new File(dir, "hello.py");
        File file2 = new File(dir, "loop.py");

        try {
            FileWriter writer1 = new FileWriter(file1);
            writer1.write("print('Hello from Python!')\nprint('Работает!')");
            writer1.close();

            FileWriter writer2 = new FileWriter(file2);
            writer2.write(
                    "import time\n" +
                            "for i in range(5):\n" +
                            "    print(f'Loop {i}')\n" +
                            "    time.sleep(1)"
            );
            writer2.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        scriptList.add(new ScriptItem("Hello World", file1.getAbsolutePath()));
        scriptList.add(new ScriptItem("Loop Test", file2.getAbsolutePath()));
    }

    private void updateList() {
        adapter.updateList(scriptList);
    }

    @Override
    public void onRunStop(ScriptItem item) {
        if (item.isRunning()) {
            stopScript(item);
        } else {
            runScript(item);
        }
    }

    private void runScript(ScriptItem item) {
        item.resetStop();
        item.setRunning(true);
        item.setLogOutput("Запуск...\n");
        updateList();

        new Thread(() -> {
            try {
                Python py = Python.getInstance();

                Objects.requireNonNull(py.getModule("sys")
                                .get("path"))
                        .callAttr("append", getFilesDir().getAbsolutePath());

                PyObject runner = py.getModule("runner");

                do {
                    if (item.isStopRequested()) break;

                    runner.callAttr(
                            "run_file",
                            item.getFilePath(),

                            (Function<Object, Object>) text -> {
                                appendLog(item, String.valueOf(text));
                                return null;
                            },

                            (Function<Object, Object>) text -> {
                                appendLog(item, String.valueOf(text));
                                return null;
                            }
                    );

                    appendLog(item, getString(R.string.script_completed));

                    if (!item.isLooping()) break;

                    Thread.sleep(item.getLoopInterval() * 1000L);

                } while (!item.isStopRequested());

            } catch (Exception e) {
                appendLog(item, getString(R.string.error) + e + "\n");
            } finally {
                handler.post(() -> {
                    item.setRunning(false);
                    updateList();
                });
            }
        }).start();
    }


    private void stopScript(ScriptItem item) {
        item.requestStop();

        try {
            Python.getInstance()
                    .getModule("runner")
                    .callAttr("stop");
        } catch (Exception ignored) {}

        item.setRunning(false);
        item.setLogOutput(item.getLogOutput() + getString(R.string.manually_stopped));
        updateList();
    }

    @Override
    public void onLoop(ScriptItem item) {
        item.setLooping(!item.isLooping());

        String status = item.isLooping()
                ? getString(R.string.loop_on)
                : getString(R.string.loop_off);

        item.setLogOutput(
                item.getLogOutput()
                        + status
                        + getString(R.string.interval_start)
                        + item.getLoopInterval()
                        + getString(R.string.interval_end)
        );

        updateList();
    }

    @Override
    public void onLoopSettings(ScriptItem item) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(R.string.interval_alert);

        if (item.getLoopInterval() > 0) {
            input.setText(String.valueOf(item.getLoopInterval()));
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.loop_settings_alert)
                .setMessage(R.string.enter_interval)
                .setView(input)

                .setPositiveButton(R.string.ok, (dialog, which) -> {
                    String text = input.getText().toString().trim();
                    int interval = text.isEmpty() ? 1 : Integer.parseInt(text);

                    item.setLoopInterval(Math.max(1, interval));
                    item.setLooping(true);

                    item.setLogOutput(
                            item.getLogOutput()
                                    + getString(R.string.loop_off_alert_start) + item.getLoopInterval() + getString(R.string.loop_off_alert_end)
                    );
                    updateList();
                })

                .setNegativeButton(R.string.off, (dialog, which) -> {
                    item.setLooping(false);
                    item.setLogOutput(
                            item.getLogOutput() + getString(R.string.loop_off)
                    );
                    updateList();
                })

                .setNeutralButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onEdit(ScriptItem item) {
        Intent intent = new Intent(this, CodeEditorActivity.class);
        intent.putExtra(CodeEditorActivity.EXTRA_PATH, item.getFilePath());
        startActivity(intent);
    }

    @Override
    public void onDelete(ScriptItem item) {
        scriptList.remove(item);
        updateList();
        Toast.makeText(this, getString(R.string.removed) + item.getName(), Toast.LENGTH_SHORT).show();
    }

    private void showAddScriptDialog() {
        String[] options = {
                getString(R.string.create_new),
                getString(R.string.load_existing)
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_script)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openNewEditor();
                    } else {
                        pickFile();
                    }
                })
                .show();
    }

    private void openNewEditor() {
        Intent intent = new Intent(this, CodeEditorActivity.class);
        intent.putExtra(CodeEditorActivity.EXTRA_NEW, true);
        startActivityForResult(intent, 1);
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, 2);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == 2) {
            Uri uri = data.getData();
            String name = "Imported script";

            File file = new File(getFilesDir(), "imported_" + System.currentTimeMillis() + ".py");

            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(file)) {

                byte[] buf = new byte[4096];
                int len;
                while ((len = in.read(buf)) > 0) out.write(buf, 0, len);

                scriptList.add(new ScriptItem(name, file.getAbsolutePath()));
                updateList();

            } catch (Exception e) {
                Toast.makeText(this, R.string.import_error, Toast.LENGTH_SHORT).show();
            }
        }
    }


    // ================= LOG =================

    private void appendLog(ScriptItem item, String text) {
        handler.post(() -> {
            item.setLogOutput(item.getLogOutput() + text);
            updateList();
        });
    }
}