package com.anthonyfu.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.anthonyfu.App;
import com.anthonyfu.R;
import com.anthonyfu.data.Router;
import com.anthonyfu.ui.widget.PillRow;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** 字典分頁：上方切換字典、部首、詩詞。 */
public class DictionaryFragment extends Fragment {
    private static final List<String> LABELS =
            Arrays.stream(Router.Section.values()).map(section -> section.label).collect(Collectors.toList());

    public DictionaryFragment() {
        super(R.layout.fragment_dictionary);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        PillRow sections = view.findViewById(R.id.sections);
        App.router().section().observe(getViewLifecycleOwner(), section -> {
            Ui.hideKeyboard(requireActivity(), view);
            sections.show(LABELS, index -> index == section.ordinal(),
                    index -> App.router().showDictionary(Router.Section.values()[index]));
            Screens.show(getChildFragmentManager(), R.id.section_container, section.name(), () -> create(section));
        });
    }

    private static Fragment create(Router.Section section) {
        switch (section) {
            case RADICALS:
                return new RadicalsFragment();
            case POETRY:
                return new PoetryFragment();
            default:
                return new CharactersFragment();
        }
    }
}
