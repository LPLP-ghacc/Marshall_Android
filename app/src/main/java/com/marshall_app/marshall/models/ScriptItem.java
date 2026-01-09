package com.marshall_app.marshall.models;

public class ScriptItem {

    private final String name;
    private final String filePath;

    private boolean running = false;
    private boolean looping = false;
    private volatile boolean stopRequested = false;
    private int loopInterval = 1;

    private String logOutput = "";

    public ScriptItem(String name, String filePath) {
        this.name = name;
        this.filePath = filePath;
    }

    // ===== getters =====

    public String getName() {
        return name;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getLogOutput() {
        return logOutput;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isLooping() {
        return looping;
    }

    public int getLoopInterval() {
        return loopInterval;
    }

    public boolean isStopRequested() {
        return stopRequested;
    }

    // ===== setters =====

    public void setLogOutput(String logOutput) {
        this.logOutput = logOutput;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public void setLooping(boolean looping) {
        this.looping = looping;
    }

    public void setLoopInterval(int loopInterval) {
        this.loopInterval = Math.max(1, loopInterval);
    }

    // ===== control =====

    public void requestStop() {
        stopRequested = true;
    }

    public void resetStop() {
        stopRequested = false;
    }
}
