package com.anthonyfu.ui;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.List;

/** 由 {@link Row} 組成的清單，各畫面共用。 */
public class RowAdapter extends RecyclerView.Adapter<RowAdapter.Holder> {
    /** 1 到 8 欄都能整除。 */
    private static final int SPANS = 840;
    private static final Object KEEP_VIEW = new Object();

    static class Holder extends RecyclerView.ViewHolder {
        Holder(View view) {
            super(view);
        }
    }

    private List<Row> rows = Collections.emptyList();

    /** 依寬度自動決定每列放幾項。 */
    public void attachTo(RecyclerView list) {
        GridLayoutManager manager = new GridLayoutManager(list.getContext(), SPANS);
        manager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                int minWidth = rows.get(position).minWidth;
                if (minWidth == 0) return SPANS;
                int width = manager.getWidth() - manager.getPaddingLeft() - manager.getPaddingRight();
                return SPANS / Math.max(1, width / Ui.dp(list, minWidth));
            }
        });
        list.setLayoutManager(manager);
        list.setAdapter(this);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<Row> rows) {
        this.rows = rows;
        notifyDataSetChanged();
    }

    /** 內容項目不變，只重新填入畫面；不閃爍，也保留巢狀清單的捲動位置。 */
    public void rebind() {
        rebind(0, rows.size());
    }

    public void rebind(int start, int count) {
        notifyItemRangeChanged(start, count, KEEP_VIEW);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).layout;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int layout) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        rows.get(position).binder.accept(holder.itemView);
    }
}
