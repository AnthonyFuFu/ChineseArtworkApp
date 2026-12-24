package com.anthonyfu;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;

import android.os.SystemClock;
import android.view.View;

import androidx.test.espresso.NoMatchingViewException;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.hamcrest.Matcher;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** 在模擬器或手機上操作畫面；資料來自正式後端，需要網路。 */
@RunWith(AndroidJUnit4.class)
public class MainActivityTest {
    private static final long TIMEOUT_MS = 15_000;

    @Rule
    public final ActivityScenarioRule<MainActivity> rule = new ActivityScenarioRule<>(MainActivity.class);

    /** 等後端資料載入後出現。 */
    private static void waitFor(Matcher<View> view) {
        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MS;
        while (true) {
            try {
                onView(view).check(matches(isDisplayed()));
                return;
            } catch (NoMatchingViewException | AssertionError e) {
                if (SystemClock.uptimeMillis() > deadline) throw e;
                SystemClock.sleep(200);
            }
        }
    }

    @Test
    public void looksUpRadicalOfCharacter() {
        onView(withId(R.id.tab_dictionary)).perform(click());
        onView(withText("部首")).perform(click());
        waitFor(withText("水部"));
        onView(withId(R.id.lookup)).perform(replaceText("林"));
        waitFor(withText("木部"));
        onView(withId(R.id.lookup)).perform(replaceText("㐂"));
        waitFor(withText(R.string.lookup_missed));
    }

    @Test
    public void searchesArtists() {
        onView(withId(R.id.tab_search)).perform(click());
        onView(withId(R.id.keyword)).perform(replaceText("王羲之"));
        waitFor(allOf(withId(R.id.name), withText("王羲之")));
        onView(withId(R.id.keyword)).perform(replaceText("查無此人"));
        waitFor(withText(R.string.nothing_found));
    }
}
