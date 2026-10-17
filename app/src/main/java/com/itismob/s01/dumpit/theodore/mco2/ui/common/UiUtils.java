package com.itismob.s01.dumpit.theodore.mco2.ui.common;

import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.itismob.s01.dumpit.theodore.mco2.R;
import com.itismob.s01.dumpit.theodore.mco2.model.User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Small helpers every screen uses, so all screens look and behave the same. */
public final class UiUtils {

    private UiUtils() { }

    /**
     * Standard screen setup: the green toolbar (id {@code toolbar}) with a title and optional
     * back arrow, extended under the status bar; the root view (id {@code main}) is padded
     * for the navigation bar and keyboard.
     * Call right after {@code setContentView}.
     */
    public static MaterialToolbar setupScreen(AppCompatActivity activity, String title, boolean showBack) {
        View root = activity.findViewById(R.id.main);
        MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
        // The bottom bar (if any) pads itself; other screens pad the root for the nav bar / keyboard.
        boolean hasBottomNav = activity.findViewById(R.id.bottomNav) != null;
        int toolbarHeight = toolbar.getLayoutParams().height;
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, hasBottomNav ? 0 : bars.bottom);
            toolbar.setPadding(0, bars.top, 0, 0);
            toolbar.getLayoutParams().height = toolbarHeight + bars.top;
            toolbar.requestLayout();
            return insets;
        });
        activity.setSupportActionBar(toolbar);
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().setTitle(title);
            activity.getSupportActionBar().setDisplayHomeAsUpEnabled(showBack);
        }
        if (showBack) toolbar.setNavigationOnClickListener(v -> activity.getOnBackPressedDispatcher().onBackPressed());
        return toolbar;
    }

    /** Call before setContentView. */
    public static void enableEdgeToEdge(AppCompatActivity activity) {
        EdgeToEdge.enable(activity);
    }

    /** For screens without a toolbar (login): pads the view clear of all system bars and the keyboard. */
    public static void applySystemBarInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    /** id → "Dr. First Last", for showing resident / attending names in lists. */
    public static Map<Long, String> nameMap(List<User> users) {
        Map<Long, String> map = new HashMap<>();
        for (User u : users) map.put(u.getId(), u.getDisplayName());
        return map;
    }

    /** Fills a Material exposed-dropdown ({@code AutoCompleteTextView}) with fixed choices. */
    public static void setDropdown(AutoCompleteTextView view, List<String> items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(view.getContext(),
                android.R.layout.simple_list_item_1, items);
        view.setAdapter(adapter);
    }
}
