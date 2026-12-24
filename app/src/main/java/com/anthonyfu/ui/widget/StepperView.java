package com.anthonyfu.ui.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.anthonyfu.R;

import java.util.function.IntConsumer;

/** 加減數字；按住可連續增減。 */
public class StepperView extends LinearLayout {
    private static final int REPEAT_MS = 80;

    private final TextView text;
    private final View minus;
    private final View plus;
    private int value;
    private int min;
    private int max;
    private IntConsumer onChange = value -> {
    };

    public StepperView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setGravity(Gravity.CENTER_VERTICAL);
        inflate(context, R.layout.view_stepper, this);
        text = findViewById(R.id.value);
        minus = findViewById(R.id.minus);
        plus = findViewById(R.id.plus);
        prepare(minus, -1);
        prepare(plus, 1);
    }

    private void prepare(View button, int delta) {
        button.setOnClickListener(view -> step(delta));
        button.setOnLongClickListener(view -> {
            repeat(button, delta);
            return true;
        });
    }

    private void repeat(View button, int delta) {
        if (!button.isPressed() || !button.isEnabled()) return;
        step(delta);
        button.postDelayed(() -> repeat(button, delta), REPEAT_MS);
    }

    private void step(int delta) {
        if (value + delta >= min && value + delta <= max) onChange.accept(value + delta);
    }

    public void show(String label, int value, int min, int max, IntConsumer onChange) {
        this.value = value;
        this.min = min;
        this.max = max;
        this.onChange = onChange;
        text.setText(String.valueOf(value));
        minus.setContentDescription(getContext().getString(R.string.decrease, label));
        plus.setContentDescription(getContext().getString(R.string.increase, label));
        enable(minus, value > min);
        enable(plus, value < max);
    }

    private static void enable(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1 : 0.35f);
    }
}
