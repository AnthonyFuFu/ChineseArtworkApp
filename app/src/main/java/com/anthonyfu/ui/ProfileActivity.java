package com.anthonyfu.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.model.Member;
import com.anthonyfu.ui.widget.AvatarView;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.util.regex.Pattern;

/** 編輯個人資料：頭像、顯示名稱、姓名、電子郵件。 */
public class ProfileActivity extends BaseActivity {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+");
    private static final int MAX_DISPLAY_NAME = 20;
    private static final int MAX_FULL_NAME = 40;
    private static final String STATE_AVATAR = "avatar";
    private static final String STATE_ERRORS = "errors";

    private final ActivityResultLauncher<PickVisualMediaRequest> picker =
            registerForActivityResult(new PickVisualMedia(), this::loadPhoto);

    private EditText displayName;
    private EditText fullName;
    private EditText email;
    private String avatar;
    /** 按過儲存後才顯示欄位錯誤，剛打開時不會滿江紅。 */
    private boolean showsErrors;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showPage(R.string.edit_profile);
        getLayoutInflater().inflate(R.layout.profile, findViewById(R.id.container));
        Rows.bindPageTitle(findViewById(R.id.container), R.string.profile, R.string.profile_description);
        displayName = findViewById(R.id.display_name);
        fullName = findViewById(R.id.full_name);
        email = findViewById(R.id.email);
        fill(App.preferences().member().getValue());

        AfterTextChanged onEdit = new AfterTextChanged(this::onEdited);
        displayName.addTextChangedListener(onEdit);
        fullName.addTextChangedListener(onEdit);
        email.addTextChangedListener(onEdit);
        findViewById(R.id.pick).setOnClickListener(button -> picker.launch(
                new PickVisualMediaRequest.Builder().setMediaType(PickVisualMedia.ImageOnly.INSTANCE).build()));
        findViewById(R.id.remove).setOnClickListener(button -> setAvatar(null));
        findViewById(R.id.save).setOnClickListener(button -> save());
        findViewById(R.id.cancel).setOnClickListener(button -> {
            showsErrors = false;
            fill(App.preferences().member().getValue());
            onEdited();
        });
        if (savedInstanceState != null) {
            avatar = savedInstanceState.getString(STATE_AVATAR);
            showsErrors = savedInstanceState.getBoolean(STATE_ERRORS);
        }
        onEdited();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(STATE_AVATAR, avatar);
        state.putBoolean(STATE_ERRORS, showsErrors);
    }

    private void fill(Member member) {
        avatar = member.avatar;
        displayName.setText(member.displayName);
        fullName.setText(member.fullName);
        email.setText(member.email);
    }

    private Member draft() {
        Member member = new Member();
        member.displayName = displayName.getText().toString();
        member.fullName = fullName.getText().toString();
        member.email = email.getText().toString();
        member.avatar = avatar;
        return member;
    }

    private void onEdited() {
        Member draft = draft();
        this.<AvatarView>findViewById(R.id.avatar).show(draft);
        findViewById(R.id.remove).setVisibility(avatar == null ? View.GONE : View.VISIBLE);
        findViewById(R.id.cancel).setEnabled(!draft.equals(App.preferences().member().getValue()));
        showErrors(draft);
        showMessage(0, false);
    }

    // 頭像

    private void loadPhoto(@Nullable Uri uri) {
        if (uri == null) return;
        new Thread(() -> {
            try {
                String encoded = AvatarEncoder.encode(getContentResolver(), uri);
                runOnUiThread(() -> setAvatar(encoded));
            } catch (IOException | SecurityException e) {
                runOnUiThread(() -> showMessage(R.string.avatar_failed, true));
            }
        }).start();
    }

    private void setAvatar(@Nullable String value) {
        avatar = value;
        onEdited();
    }

    // 檢查與儲存

    /** 顯示各欄位的錯誤，並回傳是否全部通過。 */
    private boolean showErrors(Member draft) {
        String name = draft.displayName.trim();
        int nameError = name.isEmpty() ? R.string.display_name_required
                : length(name) > MAX_DISPLAY_NAME ? R.string.display_name_long : 0;
        int fullNameError = length(draft.fullName.trim()) > MAX_FULL_NAME ? R.string.full_name_long : 0;
        int emailError = EMAIL.matcher(draft.email).matches() ? 0 : R.string.email_invalid;
        showError(R.id.display_name_field, nameError);
        showError(R.id.full_name_field, fullNameError);
        showError(R.id.email_field, emailError);
        return nameError == 0 && fullNameError == 0 && emailError == 0;
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    private void showError(int field, int error) {
        this.<TextInputLayout>findViewById(field).setError(showsErrors && error != 0 ? getString(error) : null);
    }

    private void showMessage(int text, boolean isError) {
        TextView message = findViewById(R.id.message);
        message.setText(text == 0 ? null : getString(text));
        message.setTextColor(Ui.color(this, isError ? R.attr.artDanger : R.attr.artSeal));
    }

    private void save() {
        Member draft = draft();
        showsErrors = true;
        if (!showErrors(draft)) return;
        showsErrors = false;
        draft.displayName = draft.displayName.trim();
        draft.fullName = draft.fullName.trim();
        App.preferences().setMember(draft);
        fill(draft);
        onEdited();
        showMessage(R.string.saved, false);
        Ui.hideKeyboard(this, displayName);
    }
}
