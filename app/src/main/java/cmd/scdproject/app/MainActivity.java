package cmd.scdproject.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import cmd.scdproject.app.fragments.AboutFragment;
import cmd.scdproject.app.fragments.BusRoutesFragment;
import cmd.scdproject.app.fragments.HomeFragment;
import cmd.scdproject.app.fragments.SearchFragment;
import cmd.scdproject.app.ui.PillNavigation;
import cmd.scdproject.app.ui.Ui;
import cmd.scdproject.app.viewmodel.HomeViewModel;
import cmd.scdproject.app.viewmodel.RouteSearchViewModel;

public final class MainActivity extends AppCompatActivity {
    public static final int HOME = 0, SEARCH = 1, ROUTES = 2, ABOUT = 3;
    private int tab, previous;
    private PillNavigation pill;
    private ImageButton toggle;
    private RouteSearchViewModel planner;
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { show(previous, HOME); }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_main);
        pill = findViewById(R.id.pill);
        toggle = findViewById(R.id.theme);
        Ui.insets(this,findViewById(R.id.windowRoot),pill);
        ViewModelProvider provider = new ViewModelProvider(this);
        provider.get(HomeViewModel.class);
        planner = provider.get(RouteSearchViewModel.class);
        getOnBackPressedDispatcher().addCallback(this,back);
        pill.onSelect(this::navigate);
        toggle.setOnClickListener(v -> {
            int mode = Ui.dark(this) ? 1 : 2;
            setAppearance(mode);
            Toast.makeText(this,getResources().getStringArray(R.array.appearance)[mode]
                    + " theme · Choose System in About",Toast.LENGTH_SHORT).show();
        });
        toggle.setOnLongClickListener(v -> { setAppearance(0); return true; });
        refreshToggle();
        if (saved == null) show(HOME,HOME);
        else {
            tab = saved.getInt("tab");
            previous = saved.getInt("previous");
            pill.select(tab,false);
            back.setEnabled(tab != HOME);
        }
    }

    public void setAppearance(int mode) {
        TransitApplication.choose(this, mode);
        refreshToggle();
        Fragment page = getSupportFragmentManager().findFragmentById(R.id.page);
        if (page instanceof AboutFragment) ((AboutFragment)page).refreshAppearance();
    }

    private void refreshToggle() {
        int choice = TransitApplication.appearance(this);
        toggle.setImageResource(choice == 0 ? R.drawable.ic_system :
                choice == 1 ? R.drawable.ic_sun : R.drawable.ic_moon);
        toggle.setContentDescription(getResources().getStringArray(R.array.appearance)[choice]
                + " theme. Tap to switch, hold for system.");
    }

    public void openRoute(String id) {
        planner.state.set("filter","");
        planner.state.set("service","");
        planner.state.set("openRoute",id);
        planner.state.set("jumpTo",id);
        show(ROUTES,SEARCH);
    }

    public void navigate(int target) {
        if (target != tab) show(target,HOME);
    }

    private void show(int target, int returnTo) {
        if (getSupportFragmentManager().isStateSaved()) return;
        View focus = getCurrentFocus();
        if (focus != null) Ui.hideKeyboard(focus);
        previous = returnTo;
        tab = target;
        back.setEnabled(tab != HOME);
        Fragment page;
        switch (tab) {
            case SEARCH: page = new SearchFragment(); break;
            case ROUTES: page = new BusRoutesFragment(); break;
            case ABOUT: page = new AboutFragment(); break;
            default: page = new HomeFragment();
        }
        getSupportFragmentManager().beginTransaction().setReorderingAllowed(true)
                .setCustomAnimations(android.R.anim.fade_in,android.R.anim.fade_out)
                .replace(R.id.page,page).commit();
        pill.select(tab,pill.isLaidOut());
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("tab",tab);
        out.putInt("previous",previous);
        super.onSaveInstanceState(out);
    }
}
