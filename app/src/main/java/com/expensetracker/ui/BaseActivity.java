package com.expensetracker.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.StringRes;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.auth.ProfileActivity;
import com.expensetracker.auth.AppPinCredentialStore;
import com.expensetracker.auth.AppPinLockState;
import com.expensetracker.auth.ProfilePhotoStore;
import com.expensetracker.auth.ProfileViewModel;
import com.expensetracker.auth.PinUnlockActivity;
import com.expensetracker.budget.BudgetActivity;
import com.expensetracker.reports.DashboardActivity;
import com.expensetracker.reports.ReportsActivity;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.transaction.TransactionFormActivity;
import com.expensetracker.data.model.EntryType;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.shape.ShapeAppearanceModel;

/**
 * Shared behaviour of signed-in screens: the session guard, the toolbar, and adaptive navigation
 * between the four top-level screens. The Dashboard is the root of the back stack;
 * switching between the other tabs replaces the current screen so Back always returns to it.
 */
public abstract class BaseActivity extends HapticActivity {

    private NavigationBarView bottomNav;
    @IdRes
    private int selectedNavId;
    private boolean pinPromptShown;
    private ImageView profileAvatar;
    private TextView profileInitials;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
    }

    /** Sends the user to Login and returns false when nobody is signed in. */
    protected boolean requireSession() {
        if (!ExpensetrackerApp.from(this).getSessionManager().isSignedIn()) {
            Navigator.openLogin(this);
            return false;
        }
        return true;
    }

    protected void setUpToolbar(@StringRes int title, boolean showUp) {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        setTitle(title);
        // The month picker takes the title's place; the bottom bar already names the screen.
        if (findViewById(R.id.month_selector) != null && getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        if (showUp && getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        View root = ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        if (root == null) {
            return;
        }
        if ("light".equals(toolbar.getTag())) {
            toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.surface));
            EdgeToEdgeHelper.applyRootInsets(root, true, true);
            return;
        }
        // The green header runs under the status bar.
        ViewGroup.LayoutParams params = toolbar.getLayoutParams();
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        toolbar.setLayoutParams(params);
        toolbar.setMinimumHeight(Math.round(Ink.dp(this, 64)));
        useLightStatusIcons();
        int white = ContextCompat.getColor(this, R.color.on_green);
        if (showUp) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        }
        toolbar.setNavigationIconTint(white);
        ViewCompat.setOnApplyWindowInsetsListener(toolbar, (v, insets) -> {
            v.setPadding(v.getPaddingLeft(), insets.getInsets(
                    WindowInsetsCompat.Type.statusBars()).top,
                    v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        EdgeToEdgeHelper.applyRootInsets(root, false,
                findViewById(R.id.bottom_nav) == null);
    }

    /**
     * A main tab with its own header instead of a toolbar. The header's top padding grows by the
     * status bar; on a green header a green strip stays behind the status bar while scrolling.
     */
    protected void setUpHeader(View header, boolean green) {
        FrameLayout content = findViewById(android.R.id.content);
        int top = header.getPaddingTop();
        View scrim = new View(this);
        scrim.setBackgroundColor(ContextCompat.getColor(this,
                green ? R.color.green : R.color.surface));
        content.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0));
        if (green) {
            useLightStatusIcons();
        }
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            int bar = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            header.setPadding(header.getPaddingLeft(), top + bar,
                    header.getPaddingRight(), header.getPaddingBottom());
            ViewGroup.LayoutParams params = scrim.getLayoutParams();
            params.height = bar;
            scrim.setLayoutParams(params);
            return insets;
        });
        ViewCompat.requestApplyInsets(content);
        View profile = findViewById(R.id.header_profile);
        if (profile != null) {
            bindProfile(profile);
        }
    }

    protected void useLightStatusIcons() {
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }

    protected void setUpBottomNav(@IdRes int selectedItemId) {
        selectedNavId = selectedItemId;
        FrameLayout host = findViewById(R.id.bottom_nav);
        // Use the current window width so split-screen and desktop resizing can switch modes.
        boolean expanded = getResources().getConfiguration().screenWidthDp >= 600;
        if (!expanded) {
            host.removeAllViews();
            host.addView(new BottomBar(this, selectedItemId, this::navigateTo, this::addEntry),
                    new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
            host.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.BOTTOM));
            return;
        }
        bottomNav = expanded ? new NavigationRailView(this) : new BottomNavigationView(this);
        bottomNav.inflateMenu(R.menu.menu_bottom_nav);
        bottomNav.setBackgroundResource(R.drawable.bg_nav_bar);
        bottomNav.setElevation(getResources().getDimension(R.dimen.nav_elevation));
        ColorStateList navColors = AppCompatResources.getColorStateList(this, R.color.nav_icon);
        // The selected icons have their own brand accent, so keep their vector colors intact.
        bottomNav.setItemIconTintList(null);
        bottomNav.setItemTextColor(navColors);
        bottomNav.setItemActiveIndicatorEnabled(true);
        bottomNav.setItemActiveIndicatorWidth(
                getResources().getDimensionPixelSize(R.dimen.nav_indicator_width));
        bottomNav.setItemActiveIndicatorHeight(
                getResources().getDimensionPixelSize(R.dimen.nav_indicator_height));
        bottomNav.setItemActiveIndicatorColor(
                AppCompatResources.getColorStateList(this, R.color.nav_indicator));
        float indicatorCorner = getResources().getDimension(R.dimen.nav_indicator_corner);
        bottomNav.setItemActiveIndicatorShapeAppearance(
                ShapeAppearanceModel.builder().setAllCornerSizes(indicatorCorner).build());
        bottomNav.setItemTextAppearanceActive(R.style.TextAppearance_ExpenseTracker_NavLabel);
        bottomNav.setItemTextAppearanceInactive(R.style.TextAppearance_ExpenseTracker_NavLabel);
        bottomNav.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
        if (bottomNav instanceof BottomNavigationView) {
            ((BottomNavigationView) bottomNav).setItemHorizontalTranslationEnabled(false);
        }
        host.removeAllViews();
        host.addView(bottomNav, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                expanded ? ViewGroup.LayoutParams.MATCH_PARENT
                        : ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams hostParams = new FrameLayout.LayoutParams(
                expanded ? getResources().getDimensionPixelSize(R.dimen.nav_rail_width)
                        : ViewGroup.LayoutParams.MATCH_PARENT,
                expanded ? ViewGroup.LayoutParams.MATCH_PARENT
                        : ViewGroup.LayoutParams.WRAP_CONTENT,
                expanded ? android.view.Gravity.START : android.view.Gravity.BOTTOM);
        host.setLayoutParams(hostParams);
        View root = ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        if (expanded && root instanceof FrameLayout && ((FrameLayout) root).getChildCount() > 0) {
            View primary = ((FrameLayout) root).getChildAt(0);
            if (primary.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams params =
                        (ViewGroup.MarginLayoutParams) primary.getLayoutParams();
                params.setMarginStart(
                        getResources().getDimensionPixelSize(R.dimen.nav_rail_width));
                primary.setLayoutParams(params);
            }
        }
        bottomNav.setSelectedItemId(selectedItemId);
        bottomNav.setOnItemSelectedListener(item -> {
            Motion.tapHaptic(bottomNav);
            navigateTo(item.getItemId());
            return true;
        });
        installBottomAction(host);
    }

    /** Wide screens: the add button sits at the foot of the navigation rail. */
    private void installBottomAction(FrameLayout host) {
        FloatingActionButton add = new FloatingActionButton(this);
        add.setId(R.id.btn_add_transaction);
        add.setImageResource(R.drawable.ic_add);
        add.setContentDescription(getString(R.string.cd_add_transaction));
        add.setOnClickListener(this::addEntry);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
        params.bottomMargin = Math.round(Ink.dp(this, 16));
        host.addView(add, params);
    }

    private void addEntry(View v) {
        Motion.tapHaptic(v);
        startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_TYPE, EntryType.EXPENSE));
    }

    /** The lime button: photo or initials, and a tap that opens Profile. */
    private void bindProfile(View action) {
        profileInitials = action.findViewById(R.id.tv_avatar);
        profileAvatar = action.findViewById(R.id.iv_profile_avatar);
        action.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        new ViewModelProvider(this).get(ProfileViewModel.class).getUser().observe(this,
                user -> {
                    profileInitials.setText(user == null ? "" : Initials.of(user.fullName));
                    refreshProfileAvatar();
                });
    }

    /** Coming back to any screen is the moment recurring entries are brought up to date. */
    @Override
    protected void onStart() {
        super.onStart();
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        if (selectedNavId != 0 && app.getSessionManager().isSignedIn()) {
            app.postDueEntries();
            long userId = app.getSessionManager().getUserId();
            app.getIoExecutor().execute(() -> com.expensetracker.sms.SmsImporter.catchUp(
                    getApplicationContext(), app.getRepository(), userId));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Coming back with Back leaves the tapped tab highlighted; restore this screen's own.
        if (bottomNav != null) {
            bottomNav.getMenu().findItem(selectedNavId).setChecked(true);
        }
        refreshProfileAvatar();
        if (pinPromptShown) {
            pinPromptShown = false;
            return;
        }
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        if (app.getSessionManager().isSignedIn()
                && AppPinCredentialStore.hasPin(this, userId)
                && !AppPinLockState.isUnlocked()) {
            pinPromptShown = true;
            startActivity(new Intent(this, PinUnlockActivity.class));
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void refreshProfileAvatar() {
        if (profileAvatar == null || profileInitials == null) {
            return;
        }
        String uri = ProfilePhotoStore.load(this);
        if (uri == null) {
            profileAvatar.setVisibility(View.GONE);
            profileInitials.setVisibility(View.VISIBLE);
            return;
        }
        try {
            profileAvatar.setImageURI(Uri.parse(uri));
            profileAvatar.setVisibility(View.VISIBLE);
            profileInitials.setVisibility(View.GONE);
        } catch (RuntimeException unreadablePhoto) {
            ProfilePhotoStore.clear(this);
            profileAvatar.setVisibility(View.GONE);
            profileInitials.setVisibility(View.VISIBLE);
        }
    }

    private void navigateTo(@IdRes int itemId) {
        Class<?> target;
        if (itemId == R.id.nav_transactions) {
            target = TransactionListActivity.class;
        } else if (itemId == R.id.nav_budget) {
            target = BudgetActivity.class;
        } else if (itemId == R.id.nav_reports) {
            target = ReportsActivity.class;
        } else {
            target = DashboardActivity.class;
        }
        if (target != DashboardActivity.class) {
            startActivity(new Intent(this, target));
        }
        if (!(this instanceof DashboardActivity)) {
            finish();
        }
        overridePendingTransition(0, 0);
    }
}
