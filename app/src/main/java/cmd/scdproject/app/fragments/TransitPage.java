package cmd.scdproject.app.fragments;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import cmd.scdproject.app.MainActivity;
import cmd.scdproject.app.repository.RouteRepository;
import cmd.scdproject.app.viewmodel.HomeViewModel;
import cmd.scdproject.app.viewmodel.RouteSearchViewModel;

import static cmd.scdproject.app.ui.Ui.*;

abstract class TransitPage extends Fragment {
    protected HomeViewModel home;
    protected RouteSearchViewModel planner;
    protected RouteRepository routes;
    private final int layout;

    TransitPage(int layout) { this.layout = layout; }
    protected MainActivity host() { return (MainActivity) requireActivity(); }
    protected abstract void bind(View content);

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        FrameLayout root = new FrameLayout(requireContext());
        View page = inflater.inflate(layout,root,false);
        page.setVisibility(View.INVISIBLE);
        root.addView(page);
        LinearLayout loading = stack(requireContext());
        pad(loading,30,24);
        loading.setGravity(Gravity.CENTER);
        loading.addView(new ProgressBar(requireContext()));
        root.addView(loading,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.CENTER));
        return root;
    }

    @Override public void onViewCreated(View view, Bundle state) {
        ViewModelProvider provider = new ViewModelProvider(requireActivity());
        home = provider.get(HomeViewModel.class);
        planner = provider.get(RouteSearchViewModel.class);
        View content = ((FrameLayout)view).getChildAt(0);
        LinearLayout loading = (LinearLayout)((FrameLayout)view).getChildAt(1);
        home.loadError.observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            loading.removeAllViews();
            TextView desc = note(loading,message,0);
            desc.setGravity(Gravity.CENTER);
            button(loading,"Retry",true,16,v -> {
                loading.removeAllViews();
                loading.addView(new ProgressBar(requireContext()));
                home.load();
            });
        });
        home.repository.observe(getViewLifecycleOwner(), data -> {
            routes = data;
            bind(content);
            loading.setVisibility(View.GONE);
            content.setVisibility(View.VISIBLE);
        });
    }
}
