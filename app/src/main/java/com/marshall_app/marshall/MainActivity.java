package com.marshall_app.marshall;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.marshall_app.marshall.models.ScriptItem;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class MainActivity extends AppCompatActivity
        implements ScriptAdapter.OnScriptActionListener {

    private RecyclerView recyclerScripts;
    private ScriptAdapter adapter;
    private final List<ScriptItem> scriptList = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private FloatingActionButton fabAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerScripts = findViewById(R.id.recycler_scripts);
        //fabAdd = findViewById(R.id.fab_add);

        recyclerScripts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScriptAdapter(this);
        recyclerScripts.setAdapter(adapter);

        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }

        loadTestScripts();
        updateList();

//        fabAdd.setOnClickListener(v ->
//                Toast.makeText(this, "Добавление скрипта — скоро будет!", Toast.LENGTH_SHORT).show()
//        );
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

                py.getModule("sys")
                        .get("path")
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

                    appendLog(item, "\nСкрипт завершён\n");

                    if (!item.isLooping()) break;

                    Thread.sleep(item.getLoopInterval() * 1000L);

                } while (!item.isStopRequested());

            } catch (Exception e) {
                appendLog(item, "\nОшибка: " + e + "\n");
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
        item.setLogOutput(item.getLogOutput() + "\nОстановлен вручную\n");
        updateList();
    }

    @Override
    public void onLoop(ScriptItem item) {
        item.setLooping(!item.isLooping());

        String status = item.isLooping()
                ? "Loop включён"
                : "Loop выключен";

        item.setLogOutput(
                item.getLogOutput()
                        + status
                        + " (интервал "
                        + item.getLoopInterval()
                        + "с)\n"
        );

        updateList();
    }

    @Override
    public void onLoopSettings(ScriptItem item) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Интервал (сек)");

        if (item.getLoopInterval() > 0) {
            input.setText(String.valueOf(item.getLoopInterval()));
        }

        new AlertDialog.Builder(this)
                .setTitle("Loop настройки")
                .setMessage("Введите интервал повтора (в секундах)")
                .setView(input)

                .setPositiveButton("OK", (dialog, which) -> {
                    String text = input.getText().toString().trim();
                    int interval = text.isEmpty() ? 1 : Integer.parseInt(text);

                    item.setLoopInterval(Math.max(1, interval));
                    item.setLooping(true);

                    item.setLogOutput(
                            item.getLogOutput()
                                    + "Loop включён (" + item.getLoopInterval() + "с)\n"
                    );
                    updateList();
                })

                .setNegativeButton("Выключить", (dialog, which) -> {
                    item.setLooping(false);
                    item.setLogOutput(
                            item.getLogOutput() + "Loop выключен\n"
                    );
                    updateList();
                })

                .setNeutralButton("Отмена", null)
                .show();
    }

    @Override
    public void onEdit(ScriptItem item) {
        Toast.makeText(this, "Редактировать: " + item.getName(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDelete(ScriptItem item) {
        scriptList.remove(item);
        updateList();
        Toast.makeText(this, "Удалён: " + item.getName(), Toast.LENGTH_SHORT).show();
    }

    // ================= LOG =================

    private void appendLog(ScriptItem item, String text) {
        handler.post(() -> {
            item.setLogOutput(item.getLogOutput() + text);
            updateList();
        });
    }
}