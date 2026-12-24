package cmd.scdproject.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.IntConsumer;

import cmd.scdproject.app.R;
import static cmd.scdproject.app.ui.Ui.*;

/** Raised rim, recessed track and one movable selection, measured against the actual tab bounds. */
public final class PillNavigation extends FrameLayout {
    private final View marker;
    private final LinearLayout[] tabs = new LinearLayout[4];
    private final TextView[] labels = new TextView[4];
    private final ImageView[] icons = new ImageView[4];
    private final int[] images = {R.drawable.ic_home,R.drawable.ic_search,R.drawable.ic_bus,R.drawable.ic_info};
    private int selected;
    private IntConsumer listener;

    public PillNavigation(Context c, AttributeSet attrs) {
        super(c,attrs);
        setBackground(shape(c,R.color.raised,60,true));
        setElevation(dp(c,12));
        setClickable(true);
        pad(this,6,6);
        FrameLayout track = new FrameLayout(c);
        track.setBackground(shape(c,R.color.track,52,false));
        pad(track,3,3);
        addView(track,new LayoutParams(MATCH,MATCH));
        marker = new View(c);
        marker.setBackground(shape(c,R.color.ink,48,false));
        marker.setElevation(dp(c,2));
        track.addView(marker,new LayoutParams(0,MATCH));
        LinearLayout strip = new LinearLayout(c);
        strip.setTranslationZ(dp(c,4));
        track.addView(strip,new LayoutParams(MATCH,MATCH));
        String[] items = getResources().getStringArray(R.array.tabs);
        for (int i = 0; i < items.length; i++) {
            int index = i;
            LinearLayout item = tabs[i] = stack(c);
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(dp(c,58));
            pad(item,1,6);
            item.setFocusable(true);
            item.setContentDescription(items[i]);
            strip.addView(item,new LinearLayout.LayoutParams(0,MATCH,1));
            icons[i] = icon(item,images[i],22,R.color.muted);
            labels[i] = text(item,items[i],11,true,R.color.muted,1);
            labels[i].setGravity(Gravity.CENTER);
            labels[i].setSingleLine();
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                labels[i].setAutoSizeTextTypeUniformWithConfiguration(8,11,1,TypedValue.COMPLEX_UNIT_SP);
            }
            item.setOnClickListener(v -> { if (listener != null) listener.accept(index); });
        }
        select(0,false);
    }

    public void onSelect(IntConsumer consumer) { listener = consumer; }

    @Override protected void onMeasure(int w, int h) {
        int width = Math.min(MeasureSpec.getSize(w),dp(getContext(),442));
        int height = dp(getContext(),76);
        int inset = getPaddingLeft() + ((View)marker.getParent()).getPaddingLeft();
        marker.getLayoutParams().width = Math.max(0,Math.round((width-2*inset)/4f));
        super.onMeasure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed,l,t,r,b);
        if (changed) position(false);
    }

    private void position(boolean animate) {
        marker.animate().cancel();
        float x = tabs[selected].getLeft();
        if (animate) marker.animate().translationX(x).setDuration(285)
                .setInterpolator(new PathInterpolator(.22f,.85f,.27f,1f)).start();
        else marker.setTranslationX(x);
    }

    public void select(int tab, boolean animate) {
        selected = tab;
        position(animate);
        for (int i = 0; i < tabs.length; i++) {
            boolean active = selected == i;
            int color = getContext().getColor(active ? R.color.paper : R.color.muted);
            tabs[i].setSelected(active);
            labels[i].setTextColor(color);
            icons[i].setColorFilter(color);
            labels[i].setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }
}
