package com.example.myclient.music;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

// Плеер CALAVA: играет .wav-файлы из папки calava/music
// в папке игры. Никакой магии игры внутри — только Java-звук,
// поэтому компилируется всегда и не зависит от версии.
public class MusicManager {

    private static final MusicManager INSTANCE = new MusicManager();

    private final List<File> tracks = new ArrayList<>();
    private Clip clip;
    private int index = -1;
    private boolean loop;

    private MusicManager() {
    }

    public static MusicManager get() {
        return INSTANCE;
    }

    // папка создаётся сама при первом запуске
    public File folder() {
        File f = new File(System.getProperty("user.dir"), "calava/music");
        if (!f.exists()) {
            f.mkdirs();
        }
        return f;
    }

    // перечитать папку (вызывать при открытии экрана плеера)
    public void refresh() {
        tracks.clear();
        File[] files = folder().listFiles(
                (d, n) -> n.toLowerCase().endsWith(".wav"));
        if (files != null) {
            Arrays.sort(files);
            tracks.addAll(Arrays.asList(files));
        }
    }

    public List<File> tracks() {
        return new ArrayList<>(tracks);
    }

    public int current() {
        return index;
    }

    public boolean playing() {
        return clip != null && clip.isRunning();
    }

    public void play(int i) {
        stop();
        if (i < 0 || i >= tracks.size()) {
            return;
        }
        index = i;
        try {
            AudioInputStream in = AudioSystem.getAudioInputStream(tracks.get(i));
            clip = AudioSystem.getClip();
            clip.open(in);
            if (loop) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
            clip.start();
        } catch (Exception e) {
            System.out.println("CALAVA-MUSIC: не удалось проиграть "
                    + tracks.get(i).getName() + ": " + e);
            clip = null;
            index = -1;
        }
    }

    public void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
    }

    public void next() {
        refresh();
        play(tracks.isEmpty() ? -1 : (index + 1) % tracks.size());
    }

    public void prev() {
        refresh();
        play(tracks.isEmpty() ? -1 : (index - 1 + tracks.size()) % tracks.size());
    }

    public void toggleLoop() {
        loop = !loop;
        if (clip != null && index >= 0) {
            if (loop) {
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                clip.loop(0);
            }
        }
    }

    public boolean loopEnabled() {
        return loop;
    }

    public String name(int i) {
        if (i < 0 || i >= tracks.size()) {
            return "";
        }
        String n = tracks.get(i).getName();
        return n.endsWith(".wav") ? n.substring(0, n.length() - 4) : n;
    }
}
