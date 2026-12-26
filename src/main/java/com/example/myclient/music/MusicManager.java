package com.example.myclient.music;

import javazoom.jl.player.Player;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// Музыка CALAVA. API под MusicScreen: get(), tracks(), current(),
// playing(), name(i), play(File), play(i), prev(), next(), stop(),
// toggleLoop(), loopEnabled(), refresh().
public class MusicManager {

    private static MusicManager instance;

    public static MusicManager get() {
        if (instance == null) {
            instance = new MusicManager();
        }
        return instance;
    }

    private static final String DIR = "calava_music";

    private final List<File> tracks = new ArrayList<>();
    private int current = -1;
    private boolean playing = false;
    private boolean loopEnabled = false;
    private volatile BufferedInputStream stream;
    private volatile int generation = 0;

    public List<File> tracks() {
        return new ArrayList<>(tracks);
    }

    public int current() {
        return current;
    }

    public boolean playing() {
        return playing;
    }

    public boolean loopEnabled() {
        return loopEnabled;
    }

    public String name(int i) {
        return (i >= 0 && i < tracks.size()) ? tracks.get(i).getName() : "";
    }

    public void refresh() {
        List<File> old = new ArrayList<>(tracks);
        tracks.clear();
        File dir = new File(DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().toLowerCase().endsWith(".mp3")) {
                    tracks.add(f);
                }
            }
        }
        tracks.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        // держим выбор на том же треке после обновления
        if (current >= 0 && current < old.size()) {
            String n = old.get(current).getName();
            current = -1;
            for (int i = 0; i < tracks.size(); i++) {
                if (tracks.get(i).getName().equals(n)) {
                    current = i;
                    break;
                }
            }
        }
    }

    public void play(File f) {
        int idx = -1;
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).equals(f)
                    || tracks.get(i).getName().equals(f.getName())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            tracks.add(f);
            idx = tracks.size() - 1;
        }
        play(idx);
    }

    public void play(int i) {
        if (i < 0 || i >= tracks.size()) {
            return;
        }
        stop();
        current = i;
        playing = true;
        final int gen = ++generation;
        final File f = tracks.get(i);
        Thread t = new Thread(() -> playLoop(f, gen), "calava-music");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        playing = false;
        generation++;
        BufferedInputStream s = stream;
        stream = null;
        if (s != null) {
            try {
                s.close(); // JLayer прервётся исключением — это штатно
            } catch (IOException ignored) {
            }
        }
    }

    public void prev() {
        if (tracks.isEmpty()) {
            return;
        }
        play((current <= 0 ? tracks.size() - 1 : current - 1));
    }

    public void next() {
        if (tracks.isEmpty()) {
            return;
        }
        play((current + 1) % tracks.size());
    }

    public void toggleLoop() {
        loopEnabled = !loopEnabled;
    }

    private void playLoop(File f, int gen) {
        while (playing && gen == generation) {
            try {
                BufferedInputStream bis = new BufferedInputStream(new FileInputStream(f));
                stream = bis;
                new Player(bis).play();
            } catch (Throwable ignored) {
                // поток закрыли снаружи или ошибка декодирования
            }
            if (!playing || gen != generation) {
                break;
            }
            if (loopEnabled) {
                continue; // повторяем тот же трек
            }
            // трек кончился — переходим к следующему
            int nextIdx = current + 1;
            if (nextIdx >= tracks.size()) {
                playing = false;
                current = -1;
                break;
            }
            play(nextIdx);
            break;
        }
        try {
            if (stream != null) {
                stream.close();
            }
        } catch (IOException ignored) {
        }
        stream = null;
    }
}
