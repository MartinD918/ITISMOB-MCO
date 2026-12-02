package com.itismob.s01.dumpit.theodore.mco2;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.ListenerRegistration;
import com.itismob.s01.dumpit.theodore.mco2.data.FirestoreDataRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.NotificationRepository;
import com.itismob.s01.dumpit.theodore.mco2.data.SessionManager;
import com.itismob.s01.dumpit.theodore.mco2.data.UserRepository;
import com.itismob.s01.dumpit.theodore.mco2.model.User;
import com.itismob.s01.dumpit.theodore.mco2.ui.admin.AdminDashboardFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.admin.UserManagementFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.AttendingDashboardFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.attending.ResidentListFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.auth.LoginActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.cases.CaseFormActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.cases.CaseListFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.cases.CaseSearchActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.Refreshable;
import com.itismob.s01.dumpit.theodore.mco2.ui.common.UiUtils;
import com.itismob.s01.dumpit.theodore.mco2.ui.export.ExportSummaryActivity;
import com.itismob.s01.dumpit.theodore.mco2.ui.notifications.NotificationsFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.notifications.PhoneNotifier;
import com.itismob.s01.dumpit.theodore.mco2.ui.notifications.ReminderAlarm;
import com.itismob.s01.dumpit.theodore.mco2.ui.notifications.ReminderGenerator;
import com.itismob.s01.dumpit.theodore.mco2.ui.profile.ProfileFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.resident.ResidentDashboardFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.review.ReviewQueueFragment;
import com.itismob.s01.dumpit.theodore.mco2.ui.search.ResidentSearchActivity;

/**
 * Home host for all three roles. Shows the Universal Task Bar (BottomNavigationView)
 * for the logged-in role and swaps the matching tab Fragment into the container.
 * "(+) New Log" is not a tab — it opens the case form.
 */
public class MainActivity extends AppCompatActivity {

    private static final String STATE_TAB = "selected_tab";
    /** Intent extra: which tab to open (used by phone notifications). */
    public static final String EXTRA_OPEN_TAB = "open_tab";
    public static final String TAB_NOTIFICATIONS = "notifications";

    private BottomNavigationView bottomNav;
    private User user;
    private int currentTab;
    private ListenerRegistration cloudCaseListener;

    /** Android 13+ asks before an app may post phone notifications. */
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) PhoneNotifier.deliver(this, user.getId());
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Who is logged in? No session → back to login.
        SessionManager session = new SessionManager(this);
        user = session.isLoggedIn() ? new UserRepository(this).getUser(session.getUserId()) : null;
        if (user == null || !user.isActive()) {
            session.logout();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        // 1a. Keep the local cache updated with cases visible to this account.
        cloudCaseListener = new FirestoreDataRepository(this).listenForCases(user, this::onRemoteCasesUpdated);

        UiUtils.enableEdgeToEdge(this);
        setContentView(R.layout.activity_main);
        UiUtils.setupScreen(this, getString(R.string.app_name), false);

        // 2. Role-specific task bar.
        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.inflateMenu(user.isAdmin() ? R.menu.menu_nav_admin
                : user.isAttending() ? R.menu.menu_nav_attending : R.menu.menu_nav_resident);
        bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_new_log) {
                startActivity(new Intent(this, CaseFormActivity.class));
                return false;               // stay on the current tab
            }
            showTab(item.getItemId());
            return true;
        });

        // 3. Reminders (incomplete logs, evaluation dates) are refreshed on every app start,
        //    and once a day by ReminderAlarm; new ones are posted to the phone in onResume.
        ReminderGenerator.run(this, user);
        PhoneNotifier.createChannel(this);
        ReminderAlarm.schedule(this);
        askForNotificationPermission();

        int tab = savedInstanceState != null ? savedInstanceState.getInt(STATE_TAB, R.id.nav_dashboard) : R.id.nav_dashboard;
        if (savedInstanceState == null && TAB_NOTIFICATIONS.equals(getIntent().getStringExtra(EXTRA_OPEN_TAB))
                && bottomNav.getMenu().findItem(R.id.nav_notifications) != null) {
            tab = R.id.nav_notifications;
        }
        bottomNav.setSelectedItemId(tab);
        if (currentTab == 0) showTab(tab);   // setSelectedItemId does not fire if already selected
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav == null) return;
        PhoneNotifier.deliver(this, user.getId());
        refreshNotificationBadge();
    }

    /** Tapping a phone notification while the app is open jumps to the Notifications tab. */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        if (bottomNav != null && TAB_NOTIFICATIONS.equals(intent.getStringExtra(EXTRA_OPEN_TAB))
                && bottomNav.getMenu().findItem(R.id.nav_notifications) != null) {
            bottomNav.setSelectedItemId(R.id.nav_notifications);
        }
    }

    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
    }

    @Override
    protected void onDestroy() {
        if (cloudCaseListener != null) cloudCaseListener.remove();
        super.onDestroy();
    }

    private void onRemoteCasesUpdated() {
        if (isFinishing() || isDestroyed()) return;
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
        if (current instanceof Refreshable) ((Refreshable) current).refreshData();
        ReminderGenerator.run(this, user);
        refreshNotificationBadge();
    }

    /** Switches the visible tab. Public so a tab can jump to another (e.g. dashboard → My Cases). */
    public void showTab(int tabId) {
        bottomNav.getMenu().findItem(tabId).setChecked(true);
        currentTab = tabId;
        Fragment fragment;
        int title;
        if (tabId == R.id.nav_my_cases) {
            fragment = CaseListFragment.newInstance(user.getId());
            title = R.string.title_my_cases;
        } else if (tabId == R.id.nav_notifications) {
            fragment = new NotificationsFragment();
            title = R.string.title_notifications;
        } else if (tabId == R.id.nav_profile) {
            fragment = ProfileFragment.newInstance(user.getId());
            title = R.string.title_profile;
        } else if (tabId == R.id.nav_residents) {
            fragment = new ResidentListFragment();
            title = R.string.title_my_residents;
        } else if (tabId == R.id.nav_review) {
            fragment = new ReviewQueueFragment();
            title = R.string.title_review_queue;
        } else if (tabId == R.id.nav_users) {
            fragment = new UserManagementFragment();
            title = R.string.title_user_management;
        } else if (user.isAdmin()) {
            fragment = new AdminDashboardFragment();
            title = R.string.title_admin_dashboard;
        } else if (user.isAttending()) {
            fragment = new AttendingDashboardFragment();
            title = R.string.title_attending_dashboard;
        } else {
            fragment = ResidentDashboardFragment.newInstance(user.getId());
            title = R.string.title_resident_dashboard;
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(title);
        invalidateOptionsMenu();
    }

    /** Red count on the Alerts tab. Called on resume and by the Notifications page. */
    public void refreshNotificationBadge() {
        if (bottomNav.getMenu().findItem(R.id.nav_notifications) == null) return;
        int unread = new NotificationRepository(this).getUnreadCount(user.getId());
        if (unread > 0) {
            BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_notifications);
            badge.setNumber(unread);
            badge.setVisible(true);
        } else {
            bottomNav.removeBadge(R.id.nav_notifications);
        }
    }

    // ---- toolbar ------------------------------------------------------------------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main_toolbar, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // Search makes sense on case lists and the resident list only.
        boolean searchable = currentTab == R.id.nav_my_cases || currentTab == R.id.nav_residents
                || currentTab == R.id.nav_review;
        menu.findItem(R.id.action_search).setVisible(searchable);
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) {
            startActivity(new Intent(this, currentTab == R.id.nav_residents
                    ? ResidentSearchActivity.class : CaseSearchActivity.class));
            return true;
        }
        if (id == R.id.action_export) {
            startActivity(new Intent(this, ExportSummaryActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
