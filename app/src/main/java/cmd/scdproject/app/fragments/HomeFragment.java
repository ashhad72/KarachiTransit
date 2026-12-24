package cmd.scdproject.app.fragments;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import java.util.Locale;

import cmd.scdproject.app.MainActivity;
import cmd.scdproject.app.R;
import cmd.scdproject.app.models.TransitNetwork;
import cmd.scdproject.app.ui.TransitArt;
import cmd.scdproject.app.ui.PageDots;

import static cmd.scdproject.app.ui.Ui.*;

public final class HomeFragment extends TransitPage {
    private ViewPager2 pager;
    private final Runnable advance = () -> {
        if (pager != null && isResumed() && pager.isShown() &&
                pager.getScrollState() == ViewPager2.SCROLL_STATE_IDLE) {
            pager.setCurrentItem((pager.getCurrentItem()+1)%4,true);
        }
    };

    public HomeFragment() { super(R.layout.fragment_home); }

    @Override protected void bind(View content) {
        TransitNetwork data = routes.data;
        LinearLayout body = content.findViewById(R.id.homeBody);
        content.findViewById(R.id.find).setOnClickListener(v -> host().navigate(MainActivity.SEARCH));
        content.findViewById(R.id.explore).setOnClickListener(v -> host().navigate(MainActivity.ROUTES));
        setupPager(content);
        LinearLayout stats = card(body,22,false);
        text(stats,"Karachi’s network",17,true,R.color.ink,0);
        LinearLayout row = row(stats,12);
        metric(row,data.routes.size(),"Routes");
        metric(row,data.services.size(),"Services");
        metric(row,data.stations.size(),"Stop names");
        divider(stats,14);
        note(stats,count(data.withStops,"route")+" with stop lists  ·  "+data.withoutStops+" without",12);
        note(stats,String.format(Locale.US,"%,d stop entries",data.entries)+" across all services",3);

        title(body,"Plan with confidence",28);
        feature(body,R.drawable.ic_bus,"Route directory","Browse by service, route code or stop.");
        feature(body,R.drawable.ic_search,"Smart search","See how many routes serve each stop as you type.");
        feature(body,R.drawable.ic_gps,"Nearest stop","Use your location to find the closest listed stop.");
        feature(body,R.drawable.ic_route,"Journey timeline","Check the order of stops before you board.");
        feature(body,R.drawable.ic_women,"Pink Bus","Identify women-only services at a glance.");
        feature(body,R.drawable.ic_offline,"Offline access","Search saved routes without mobile data.");

        LinearLayout steps = card(body,28,true);
        title(steps,"How it works",0);
        step(steps,"1","Choose your start and destination.");
        step(steps,"2","Compare routes, stops and estimated fares.");
        step(steps,"3","Open the timeline and follow your stops.");
        button(body,"Plan a journey",true,20,v -> host().navigate(MainActivity.SEARCH));
    }

    private void metric(LinearLayout row,int value,String name) {
        LinearLayout item = add(row, stack(requireContext()),0);
        weight(item);
        text(item,String.format(Locale.US,"%,d",value),26,true,R.color.ink,0);
        note(item,name,0).setTextSize(12);
    }

    private void step(LinearLayout parent,String n,String label) {
        LinearLayout line = row(parent,14);
        TextView number = text(line,n,13,true,R.color.paper,0);
        number.setBackground(shape(requireContext(),R.color.ink,20,false));
        number.setGravity(Gravity.CENTER);
        number.setWidth(dp(requireContext(),30));
        number.setHeight(dp(requireContext(),30));
        TextView copy = text(line,label,15,false,R.color.ink,0);
        copy.setPadding(dp(requireContext(),14),0,0,0);
        weight(copy);
    }

    private void schedule() {
        pager.removeCallbacks(advance);
        AccessibilityManager am = (AccessibilityManager) requireContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (!am.isTouchExplorationEnabled() && (android.os.Build.VERSION.SDK_INT < 26 ||
                ValueAnimator.areAnimatorsEnabled())) pager.postDelayed(advance,6500);
    }

    private void setupPager(View view) {
        pager = view.findViewById(R.id.carousel);
        PageDots dots = view.findViewById(R.id.dots);
        dots.setOnClickListener(v -> pager.setCurrentItem((pager.getCurrentItem()+1)%4,true));
        String[] titles = getResources().getStringArray(R.array.slide_titles);
        String[] captions = getResources().getStringArray(R.array.slide_captions);
        TextView title = view.findViewById(R.id.slideTitle);
        TextView caption = view.findViewById(R.id.slideCaption);
        TextView number = view.findViewById(R.id.slideNumber);
        pager.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup p, int type) {
                TransitArt art = new TransitArt(p.getContext());
                art.setLayoutParams(new ViewGroup.LayoutParams(MATCH,MATCH));
                return new RecyclerView.ViewHolder(art) {};
            }
            @Override public void onBindViewHolder(RecyclerView.ViewHolder h, int position) {
                ((TransitArt)h.itemView).setScene(position);
                h.itemView.setContentDescription(titles[position] + ". Tap for next slide.");
                h.itemView.setOnClickListener(v -> pager.setCurrentItem((position + 1)%4,true));
            }
            @Override public int getItemCount() { return titles.length; }
        });
        ViewPager2.OnPageChangeCallback callback = new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int index) {
                if (pager == null) return;
                planner.state.set("slide",index);
                title.setText(titles[index]);
                caption.setText(captions[index]);
                number.setText(String.format(Locale.US,"%02d  /  %02d",index+1,titles.length));
                dots.display(index,titles.length);
                schedule();
            }
            @Override public void onPageScrollStateChanged(int state) {
                if (pager != null && state == ViewPager2.SCROLL_STATE_IDLE) schedule();
            }
        };
        Integer initial = planner.state.get("slide");
        pager.registerOnPageChangeCallback(callback);
        pager.setCurrentItem(initial == null ? 0 : initial,false);
        callback.onPageSelected(pager.getCurrentItem());
    }

    @Override public void onResume() { super.onResume(); if (pager != null) schedule(); }
    @Override public void onPause() { if (pager != null) pager.removeCallbacks(advance); super.onPause(); }
    @Override public void onDestroyView() {
        if (pager != null) { pager.removeCallbacks(advance); pager.setAdapter(null); pager = null; }
        super.onDestroyView();
    }
}
