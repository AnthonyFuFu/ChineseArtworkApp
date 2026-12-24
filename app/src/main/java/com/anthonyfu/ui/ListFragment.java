package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.recyclerview.widget.RecyclerView;

import com.anthonyfu.R;
import com.anthonyfu.data.Remote;

import java.util.ArrayList;
import java.util.List;

/** 以一個清單呈現的畫面；資料改變時重新組出所有項目。 */
abstract class ListFragment extends Fragment {
    final RowAdapter adapter = new RowAdapter();
    RecyclerView list;
    /** 這個畫面用到的資料。 */
    private final List<Remote<?>> remotes = new ArrayList<>();

    ListFragment(int layout) {
        super(layout);
    }

    abstract List<Row> rows();

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        list = view.findViewById(R.id.list);
        adapter.attachTo(list);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recycler, int state) {
                if (state == RecyclerView.SCROLL_STATE_DRAGGING) Ui.hideKeyboard(requireActivity(), view);
            }
        });
    }

    void refresh() {
        adapter.submit(rows());
    }

    void watch(LiveData<?> source) {
        source.observe(getViewLifecycleOwner(), value -> refresh());
    }

    /** 開始載入，並在狀態改變時更新畫面。 */
    void watch(Remote<?> remote) {
        watch(remote, this::refresh);
    }

    void watch(Remote<?> remote, Runnable onChange) {
        remotes.add(remote);
        remote.load();
        remote.state().observe(getViewLifecycleOwner(), state -> onChange.run());
    }

    /** 回到這個畫面時，重試先前載入失敗的資料。 */
    void retry() {
        for (Remote<?> remote : remotes) remote.load();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (!isHidden()) retry();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        if (!hidden) retry();
    }

    @Override
    public void onDestroyView() {
        list.setAdapter(null);
        list = null;
        remotes.clear();
        super.onDestroyView();
    }
}
