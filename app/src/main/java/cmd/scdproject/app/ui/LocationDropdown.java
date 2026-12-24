package cmd.scdproject.app.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListPopupWindow;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import cmd.scdproject.app.R;
import cmd.scdproject.app.models.Place;
import cmd.scdproject.app.models.TransitNetwork.Station;
import cmd.scdproject.app.repository.OfflineLocationRepository;
import static cmd.scdproject.app.ui.Ui.*;

/** A bounded native popup. Typing never triggers a network lookup. */
public final class LocationDropdown extends BaseAdapter {
    private final EditText input;
    private final OfflineLocationRepository places;
    private final ListPopupWindow popup;
    private final List<Place> choices = new ArrayList<>();
    private boolean directory;

    public LocationDropdown(EditText input, OfflineLocationRepository places,
                            Consumer<Place> pick, Runnable online) {
        this.input = input;
        this.places = places;
        Context c = input.getContext();
        popup = new ListPopupWindow(c);
        popup.setAnchorView((View)input.getParent());
        popup.setBackgroundDrawable(shape(c, R.color.paper, 16, true));
        popup.setInputMethodMode(ListPopupWindow.INPUT_METHOD_NEEDED);
        popup.setAdapter(this);
        popup.setOnItemClickListener((parent, view, index, id) -> {
            if (index < choices.size()) {
                Place selected = choices.get(index);
                close();
                pick.accept(selected);
            } else if (index == choices.size()) {
                directory = !directory;
                update();
            } else {
                close();
                online.run();
            }
        });
        input.setOnKeyListener((v, code, event) -> {
            if (!popup.isShowing()) return false;
            if (event.getAction() == android.view.KeyEvent.ACTION_DOWN) return popup.onKeyDown(code, event);
            return event.getAction() == android.view.KeyEvent.ACTION_UP && popup.onKeyUp(code, event);
        });
    }

    public void close() {
        popup.dismiss();
        directory = false;
    }

    public void update() {
        String query = input.getText().toString().trim();
        if (!input.hasFocus() || query.length() < 3 || !input.isAttachedToWindow()) {
            close();
            return;
        }
        choices.clear();
        if (directory) {
            for (Station station : places.searchLocations(query, 10)) {
                choices.add(new Place(station.representative));
            }
        } else choices.addAll(places.savedPlaces(query));
        notifyDataSetChanged();
        popup.show();
        popup.getListView().setSelection(0);
        popup.clearListSelection();
    }

    @Override public int getCount() { return choices.size() + 2; }
    @Override public long getItemId(int index) { return index; }
    @Override public String getItem(int index) {
        if (index < choices.size()) return choices.get(index).name;
        if (index > choices.size()) return "Search places online";
        if (directory) return choices.isEmpty() ? "No stop found · Back to saved places" : "Back to saved places";
        return choices.isEmpty() ? "No saved match · Search all stops" : "Search all stops";
    }

    @Override public View getView(int index, View recycled, ViewGroup parent) {
        Context c = parent.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, 50));
        pad(row, 14, 6);
        boolean place = index < choices.size();
        icon(row, place ? R.drawable.ic_pin : R.drawable.ic_search, 18, R.color.muted);
        TextView name = text(row, getItem(index), 15, !place, R.color.ink, 0);
        weight(name);
        pad(name, 10, 4);
        if (place) {
            int routes = places.routeCount(choices.get(index));
            note(row, routes > 0 ? count(routes, "route") : "Place", 0).setTextSize(12);
        }
        return row;
    }
}
