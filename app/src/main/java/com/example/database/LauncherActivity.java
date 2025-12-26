package com.example.database;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LauncherActivity extends AppCompatActivity {

    private ExecutorService exec = Executors.newSingleThreadExecutor();
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = AppDatabase.getInstance(this);

        exec.execute(() -> {
            List<Music> list = db.musicDao().getAllOrdered();

            // اگر دیتابیس خالی بود، دیتا درج کن
            if (list == null || list.isEmpty()) {
                db.musicDao().insert(new Music(
                        "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                        "آهنگ شماره 1"
                ));
                db.musicDao().insert(new Music(
                        "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                        "آهنگ شماره 2"
                ));
                db.musicDao().insert(new Music(
                        "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                        "آهنگ شماره 3"
                ));
            }

            runOnUiThread(() -> {
                startActivity(new Intent(LauncherActivity.this, MainActivity.class));
                finish();
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        exec.shutdown();
    }
}