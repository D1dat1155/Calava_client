package com.example.myclient.music;

import javazoom.jl.player.Player;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// Музыка CALAVA: читает mp3 из папки calava_music в директории игры,
// играет по кругу, умеет фильтровать список по строке поиска.
public class MusicManager {

    public static final MusicManager INSTANCE = new MusicManager();

    private static final String DIR = "calava_music";

    private final List<String> tracks = new ArrayList<>();
    private final List<String> visible = new ArrayList<>();
    private volatile String playing;
    private volatile BufferedInputStream current;

    public void refresh() {
        tracks.clear();
        File dir = new File(DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().toLowerCase().endsWith(".mp3")) {
                    tracks.add(f.getName());
                }
            }
        }
        tracks.sort(String.CASE_INSENSITIVE_ORDER);
        applyFilter("");
    }

    public void applyFilter(String query) {
        visible.clear();
        String q = query == null ? "" : query.trim().toLowerCase();
        for (String t : tracks) {
            if (q.isEmpty() || t.toLowerCase().contains(q)) {
                visible.add(t);
            }
        }
    }

    public List<String> getVisible() {
        return visible;
    }

    public String getPlaying() {
        return playing;
    }

    public boolean isPlaying(String name) {
        return name != null && name.equals(playing);
    }

    public void toggle(String name) {
        if (isPlaying(name)) {
            stop();
            return;
        }
        stop();
        File f = new File(DIR, name);
        if (!f.exists()) {
            return;
        }
        playing = name;
        Thread thread = new Thread(() -> playLoop(f), "calava-music");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        playing = null;
        BufferedInputStream stream = current;
        current = null;
        if (stream != null) {
            try {
                stream.close(); // JLayer прервётся исключением — это штатно
            } catch (IOException ignored) {
            }
        }
    }

    private void playLoop(File f) {
        String name = f.getName();
        while (playing != null && playing.equals(name)) {
            try {
                BufferedInputStream bis = new BufferedInputStream(new FileInputStream(f));
                current = bis;
                new Player(bis).play();
            } catch (Throwable ignored) {
                // поток закрыли снаружи или ошибка декодирования — выходим
            }
            if (playing == null || !playing.equals(name)) {
                break;
            }
            // трек кончился — играем по кругу
        }
        try {
            if (current != null) {
                current.close();
            }
        } catch (IOException ignored) {
        }
        current = null;
    }
}
