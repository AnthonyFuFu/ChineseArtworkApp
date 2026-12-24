package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.ChatStore;
import com.anthonyfu.model.ChatMessage;
import com.anthonyfu.model.Han;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

/** 客服對話。 */
public class ChatDialog extends BottomSheetDialogFragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.dialog_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        BottomSheetBehavior<?> behavior = ((BottomSheetDialog) requireDialog()).getBehavior();
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        behavior.setSkipCollapsed(true);
        Ui.text(view, R.id.agent, getString(R.string.agent, ChatStore.AGENT_NAME));
        view.findViewById(R.id.close).setOnClickListener(button -> dismiss());

        RecyclerView list = view.findViewById(R.id.list);
        RowAdapter adapter = new RowAdapter();
        adapter.attachTo(list);
        App.chat().messages().observe(getViewLifecycleOwner(), messages -> {
            List<Row> rows = new ArrayList<>();
            for (ChatMessage message : messages) rows.add(Row.full(R.layout.item_chat, item -> bind(item, message)));
            adapter.submit(rows);
            list.scrollToPosition(rows.size() - 1);
        });

        EditText draft = view.findViewById(R.id.draft);
        Runnable send = () -> {
            App.chat().send(draft.getText().toString());
            draft.setText("");
        };
        Ui.onSubmit(draft, send);
        view.findViewById(R.id.send).setOnClickListener(button -> send.run());
    }

    private static void bind(View item, ChatMessage message) {
        ((LinearLayout) item).setGravity(message.fromUser ? Gravity.END : Gravity.START);
        Ui.text(item, R.id.agent, message.fromUser ? null : Han.first(ChatStore.AGENT_NAME));
        Ui.text(item, R.id.text, message.text);
        TextView bubble = item.findViewById(R.id.text);
        bubble.setTextColor(Ui.color(item.getContext(), message.fromUser ? R.attr.artOnSeal : R.attr.artInk));
        bubble.setBackground(Ui.rounded(Ui.color(item.getContext(),
                message.fromUser ? R.attr.artSeal : R.attr.artSurfaceSunken), Ui.dp(item, 14)));
    }
}
