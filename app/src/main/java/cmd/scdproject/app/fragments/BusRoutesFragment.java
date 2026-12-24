package cmd.scdproject.app.fragments;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import cmd.scdproject.app.R;
import cmd.scdproject.app.models.TransitNetwork.Route;
import cmd.scdproject.app.ui.RouteViews;
import static cmd.scdproject.app.ui.Ui.*;

public final class BusRoutesFragment extends TransitPage {
    private LinearLayout chips;
    private TextView coverage;
    private EditText filter;
    private View clear;
    private RecyclerView directory;
    private LinearLayoutManager layout;
    private final DirectoryAdapter adapter = new DirectoryAdapter();
    private List<Route> visible = new ArrayList<>();

    public BusRoutesFragment() { super(R.layout.fragment_bus_routes); }

    @Override protected void bind(View view) {
        filter = view.findViewById(R.id.filter);
        chips = view.findViewById(R.id.chips);
        coverage = view.findViewById(R.id.coverage);
        clear = view.findViewById(R.id.clearFilter);
        directory = view.findViewById(R.id.directory);
        layout = new LinearLayoutManager(requireContext());
        directory.setLayoutManager(layout);
        directory.setItemAnimator(null);
        directory.setAdapter(adapter);
        filter.setText(planner.value("filter"));
        clear.setOnClickListener(v -> filter.setText(""));
        watch(filter, text -> {
            planner.state.set("filter",text);
            refresh(true);
        });
        filter.setOnEditorActionListener((v,id,event) -> { hideKeyboard(v); return true; });
        filter.setOnFocusChangeListener((v,focused) -> {
            boolean compact = getResources().getConfiguration().screenHeightDp < 500;
            view.findViewById(R.id.directoryTitle).setVisibility(compact && focused ? View.GONE : View.VISIBLE);
            view.findViewById(R.id.serviceScroll).setVisibility(compact && focused ? View.GONE : View.VISIBLE);
        });
        buildChips();
        refresh(false);
        String target = planner.value("jumpTo");
        if (!target.isEmpty()) {
            planner.state.set("jumpTo","");
            for (int i=0;i<visible.size();i++) {
                if (visible.get(i).id.equals(target)) layout.scrollToPositionWithOffset(i,0);
            }
        } else {
            Integer pos = planner.state.get("listPosition");
            Integer offset = planner.state.get("listOffset");
            if (pos != null && pos < visible.size()) layout.scrollToPositionWithOffset(pos,offset == null ? 0 : offset);
        }
    }

    private void buildChips() {
        chips.removeAllViews();
        chip("", "All",routes.data.routes.size());
        for (Map.Entry<String,Integer> entry : routes.data.services.entrySet()) {
            chip(entry.getKey(),entry.getKey(),entry.getValue());
        }
    }

    private void chip(String key, String label, int count) {
        boolean selected = planner.value("service").equals(key);
        TextView chip = text(chips,label+"  "+count,13,true,selected ? R.color.paper : R.color.ink,0);
        chip.setGravity(Gravity.CENTER);
        chip.setSelected(selected);
        chip.setMinHeight(dp(requireContext(),44));
        chip.setBackground(shape(requireContext(),selected ? R.color.ink : R.color.surface,26,false));
        pad(chip,16,10);
        ((LinearLayout.LayoutParams)chip.getLayoutParams()).rightMargin = dp(requireContext(),8);
        if (selected) chip.post(() -> {
            if (chip.getParent() == null || chips == null) return;
            HorizontalScrollView track = (HorizontalScrollView)chips.getParent();
            track.smoothScrollTo(chip.getLeft()-dp(chip.getContext(),20),0);
        });
        action(chip,v -> {
            hideKeyboard(filter);
            planner.state.set("service",key);
            buildChips();
            refresh(true);
        });
    }

    private void refresh(boolean reset) {
        String term = planner.value("filter");
        visible = routes.filter(term,planner.value("service"));
        coverage.setText("Showing "+visible.size()+" of "+count(routes.data.routes.size(),"route"));
        clear.setVisibility(term.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
        if (reset) layout.scrollToPositionWithOffset(0,0);
    }

    private final class DirectoryAdapter extends RecyclerView.Adapter<Holder> {
        @Override public int getItemCount() { return Math.max(1,visible.size()); }
        @Override public Holder onCreateViewHolder(ViewGroup parent,int type) {
            LinearLayout body = stack(parent.getContext());
            body.setLayoutParams(new RecyclerView.LayoutParams(MATCH,WRAP));
            return new Holder(body);
        }

        @Override public void onBindViewHolder(Holder holder,int pos) {
            LinearLayout box = holder.box;
            box.removeAllViews();
            if (visible.isEmpty()) {
                title(box,"No matching routes",24);
                note(box,"Try another stop name, service or route code.",6);
                button(box,"Clear filters",false,14,v -> {
                    planner.state.set("service","");
                    filter.setText("");
                    buildChips();
                    refresh(true);
                });
                return;
            }
            Route line = visible.get(pos);
            boolean open = line.id.equals(planner.value("openRoute"));
            LinearLayout card = card(box,12,false);
            RouteViews.heading(card,line);
            divider(card,14);
            View.OnClickListener change = v -> {
                int index = holder.getBindingAdapterPosition();
                if (index == RecyclerView.NO_POSITION) return;
                String old = planner.value("openRoute");
                planner.state.set("openRoute",open ? "" : line.id);
                for (int i=0; i<visible.size(); i++) {
                    if (visible.get(i).id.equals(old) || i == index) notifyItemChanged(i);
                }
                layout.scrollToPositionWithOffset(index,0);
            };
            action(card,change);
            String label = line.stops.isEmpty() ? "No stop list" : count(line.stops.size(),"stop");
            RouteViews.disclosure(card,label + (open ? "  ·  Hide details" : "  ·  Show details"),open,change);
            if (open) {
                if (line.stops.isEmpty()) {
                    note(card,"The dataset has no stops for this route. It cannot be used for journey matching.",6);
                } else {
                    if (line.listed != line.stops.size()) note(card,"The source lists "+line.listed+
                            " stops. Only "+line.stops.size()+" are included below.",6);
                    RouteViews.timeline(card,line.stops,false);
                }
                button(card,"Collapse",false,8,change);
            }
        }
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final LinearLayout box;
        Holder(LinearLayout box) { super(box); this.box = box; }
    }

    @Override public void onDestroyView() {
        if (directory != null) {
            int index = layout.findFirstVisibleItemPosition();
            View first = layout.findViewByPosition(index);
            if (first != null) {
                planner.state.set("listPosition",index);
                planner.state.set("listOffset",first.getTop());
            }
            directory.setAdapter(null);
        }
        directory = null;
        layout = null;
        chips = null;
        coverage = null;
        filter = null;
        clear = null;
        super.onDestroyView();
    }
}
