package com.example.database;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projecet1.databinding.ItemMusicBinding;

import java.util.List;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.MusicViewHolder> {

    public interface OnMusicClickListener {
        void onMusicClick(Music music);
    }

    private final List<Music> list;
    private final OnMusicClickListener listener;

    public MusicAdapter(List<Music> list, OnMusicClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMusicBinding binding = ItemMusicBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new MusicViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        Music music = list.get(position);
        holder.binding.tvTitle.setText(music.title);
        holder.binding.tvUrl.setText(music.url);

        holder.binding.getRoot().setOnClickListener(v -> listener.onMusicClick(music));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class MusicViewHolder extends RecyclerView.ViewHolder {
        ItemMusicBinding binding;

        public MusicViewHolder(@NonNull ItemMusicBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}