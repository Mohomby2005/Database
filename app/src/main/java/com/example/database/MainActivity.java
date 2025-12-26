package com.example.database;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.projecet1.databinding.ActivityMainBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements MusicAdapter.OnMusicClickListener {

    private ActivityMainBinding binding;
    private AppDatabase db;
    private ExecutorService exec = Executors.newSingleThreadExecutor();

    private MusicAdapter adapter;
    private List<Music> musicList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getInstance(this);

        adapter = new MusicAdapter(musicList, this);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setAdapter(adapter);

        loadMusic();
    }

    private void loadMusic() {
        exec.execute(() -> {
            List<Music> list = db.musicDao().getAllOrdered();
            runOnUiThread(() -> {
                musicList.clear();
                if (list != null) musicList.addAll(list);
                adapter.notifyDataSetChanged();
            });
        });
    }

    @Override
    public void onMusicClick(Music music) {
        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putExtra(PlayerActivity.EXTRA_START_MUSIC_ID, music.id);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        exec.shutdown();
    }
}
