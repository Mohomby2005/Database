package com.example.database;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlayerActivity extends AppCompatActivity {

    public static final String EXTRA_START_MUSIC_ID = "extra_start_music_id";

    private MediaPlayer mediaPlayer;

    private SeekBar seekBar;
    private TextView tvElapsed, tvDuration, tvTitle;
    private ImageButton btnPlayPause, btnNext, btnPrev;

    private AppDatabase db;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateRunnable;

    private final List<Music> playlist = new ArrayList<>();
    private int currentIndex = 0;

    private boolean isPrepared = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);

        // اتصال به دیتابیس
        db = AppDatabase.getInstance(this);

        // اتصال به ویوها
        seekBar = findViewById(R.id.seekBar);
        tvElapsed = findViewById(R.id.tvElapsed);
        tvDuration = findViewById(R.id.tvDuration);
        tvTitle = findViewById(R.id.tvTitle);

        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnNext = findViewById(R.id.btnNext);
        btnPrev = findViewById(R.id.btnPrev);

        // مقدار اولیه تایم‌ها
        tvElapsed.setText("00:00");
        tvDuration.setText("00:00");

        long startId = getIntent().getLongExtra(EXTRA_START_MUSIC_ID, -1);

        loadPlaylistAndStart(startId);

        // دکمه‌ها
        btnPlayPause.setOnClickListener(v -> togglePlayPause());
        btnNext.setOnClickListener(v -> playNext());
        btnPrev.setOnClickListener(v -> playPrev());

        // SeekBar
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            boolean fromUserTouch = false;

            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null && isPrepared) {
                    tvElapsed.setText(formatTime(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                fromUserTouch = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (fromUserTouch && mediaPlayer != null && isPrepared) {
                    mediaPlayer.seekTo(seekBar.getProgress());
                }
                fromUserTouch = false;
            }
        });
    }

    private void loadPlaylistAndStart(long startId) {
        exec.execute(() -> {
            List<Music> list = db.musicDao().getAllOrdered();
            playlist.clear();
            if (list != null) playlist.addAll(list);

            // پیدا کردن موزیک شروع
            currentIndex = 0;
            if (startId != -1) {
                for (int i = 0; i < playlist.size(); i++) {
                    if (playlist.get(i).id == startId) {
                        currentIndex = i;
                        break;
                    }
                }
            }

            runOnUiThread(() -> {
                if (!playlist.isEmpty()) {
                    prepareAndPlay(currentIndex);
                } else {
                    tvTitle.setText("لیست خالی است");
                    Toast.makeText(this, "هیچ آهنگی در دیتابیس وجود ندارد", Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void prepareAndPlay(int index) {
        if (index < 0 || index >= playlist.size()) return;

        Music music = playlist.get(index);
        tvTitle.setText(music.title);

        releasePlayer();
        isPrepared = false;

        mediaPlayer = new MediaPlayer();
        mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());

        try {
            mediaPlayer.setDataSource(music.url);
            mediaPlayer.prepareAsync();

            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);

            mediaPlayer.setOnPreparedListener(mp -> {
                isPrepared = true;

                int dur = mp.getDuration();
                seekBar.setMax(dur);
                tvDuration.setText(formatTime(dur));

                mp.start();
                startUpdater();
            });

            mediaPlayer.setOnCompletionListener(mp -> playNext());

            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(this, "خطا در پخش آهنگ", Toast.LENGTH_SHORT).show();
                playNext();
                return true;
            });

        } catch (IOException e) {
            e.printStackTrace();
            tvTitle.setText("خطا در آدرس آهنگ");
            Toast.makeText(this, "آدرس آهنگ اشتباه است", Toast.LENGTH_LONG).show();
        }
    }

    private void startUpdater() {
        stopUpdater();

        updateRunnable = new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && isPrepared) {
                    int pos = mediaPlayer.getCurrentPosition();
                    seekBar.setProgress(pos);
                    tvElapsed.setText(formatTime(pos));
                }
                handler.postDelayed(this, 500);
            }
        };

        handler.post(updateRunnable);
    }

    private void stopUpdater() {
        if (updateRunnable != null) {
            handler.removeCallbacks(updateRunnable);
            updateRunnable = null;
        }
    }

    private void togglePlayPause() {
        if (mediaPlayer == null || !isPrepared) return;

        if (mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
        } else {
            mediaPlayer.start();
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
        }
    }

    private void playNext() {
        if (playlist.isEmpty()) return;

        currentIndex++;
        if (currentIndex >= playlist.size()) currentIndex = 0;

        prepareAndPlay(currentIndex);
    }

    private void playPrev() {
        if (playlist.isEmpty()) return;

        currentIndex--;
        if (currentIndex < 0) currentIndex = playlist.size() - 1;

        prepareAndPlay(currentIndex);
    }

    private String formatTime(int ms) {
        int totalSeconds = ms / 1000;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void releasePlayer() {
        stopUpdater();

        if (mediaPlayer != null) {
            try {
                if (isPrepared) mediaPlayer.stop();
            } catch (IllegalStateException ignored) {}

            mediaPlayer.reset();
            mediaPlayer.release();
            mediaPlayer = null;
        }

        isPrepared = false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlayer();
        exec.shutdownNow();
    }
}