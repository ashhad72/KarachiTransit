package cmd.scdproject.app.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;
import java.util.function.Consumer;

import cmd.scdproject.app.R;

public final class Ui {
    private Ui() {}
    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    public static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    public static int dp(Context c, int value) {
        return Math.round(c.getResources().getDisplayMetrics().density * value);
    }

    public static boolean dark(Context c) {
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    public static void insets(Activity activity, View root, View pill) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        var controller = WindowCompat.getInsetsController(activity.getWindow(), root);
        controller.setAppearanceLightStatusBars(!dark(activity));
        controller.setAppearanceLightNavigationBars(!dark(activity));
        int l = root.getPaddingLeft(), t = root.getPaddingTop(), r = root.getPaddingRight(), b = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, in) -> {
            Insets bars = in.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + bars.bottom);
            if (pill != null) {
                int visibility = in.isVisible(WindowInsetsCompat.Type.ime()) ? View.GONE : View.VISIBLE;
                pill.setVisibility(visibility);
                root.findViewById(R.id.navFade).setVisibility(visibility);
            }
            return in;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static void hideKeyboard(View v) {
        InputMethodManager keyboard = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(v.getWindowToken(), 0);
        v.clearFocus();
    }

    public static GradientDrawable shape(Context c, int color, int radius, boolean stroke) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c.getColor(color));
        bg.setCornerRadius(dp(c,radius));
        if (stroke) bg.setStroke(Math.max(1,dp(c,1)), c.getColor(R.color.line));
        return bg;
    }

    public static void pad(View v, int x, int y) {
        int h = dp(v.getContext(), x), k = dp(v.getContext(), y);
        v.setPadding(h,k,h,k);
    }

    public static <T extends View> T add(LinearLayout box, T v, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                box.getOrientation() == LinearLayout.VERTICAL ? MATCH : WRAP, WRAP);
        lp.topMargin = dp(box.getContext(), top);
        box.addView(v, lp);
        return v;
    }

    public static void weight(View view) {
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) view.getLayoutParams();
        p.width = 0;
        p.weight = 1;
        view.setLayoutParams(p);
    }

    public static LinearLayout stack(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    public static LinearLayout row(LinearLayout box, int top) {
        LinearLayout line = add(box, new LinearLayout(box.getContext()), top);
        line.setGravity(Gravity.CENTER_VERTICAL);
        return line;
    }

    public static LinearLayout card(LinearLayout box, int top, boolean filled) {
        LinearLayout v = add(box, stack(box.getContext()), top);
        v.setBackground(shape(v.getContext(), filled ? R.color.surface : R.color.paper, 22, !filled));
        pad(v,18,18);
        return v;
    }

    public static TextView text(LinearLayout box, String title, int size, boolean bold, int color, int top) {
        TextView v = add(box, new TextView(box.getContext()),top);
        v.setText(title);
        v.setTextSize(size);
        v.setTextColor(v.getContext().getColor(color));
        v.setLineSpacing(dp(v.getContext(),2),1);
        if (bold) {
            v.setTypeface(Typeface.DEFAULT_BOLD);
            v.setLetterSpacing(size >= 20 ? -0.035f : -0.01f);
        }
        return v;
    }

    public static TextView title(LinearLayout parent, String label, int top) {
        TextView v = text(parent, label, 21, true, R.color.ink, top);
        ViewCompat.setAccessibilityHeading(v,true);
        return v;
    }

    public static TextView note(LinearLayout parent, String message, int gap) {
        return text(parent, message, 14, false, R.color.muted, gap);
    }

    public static ImageView icon(LinearLayout row, int icon, int size, int color) {
        Context c = row.getContext();
        ImageView v = new ImageView(c);
        v.setImageResource(icon);
        v.setColorFilter(c.getColor(color));
        row.addView(v,dp(c,size),dp(c,size));
        return v;
    }

    public static void action(View v, View.OnClickListener listener) {
        v.setFocusable(true);
        v.setOnClickListener(listener);
        Context c = v.getContext();
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(c.getColor(R.color.ripple)),
                null, shape(c,R.color.ink,16,false)));
    }

    public static TextView button(LinearLayout box, String label, boolean strong, int top, View.OnClickListener click) {
        Context c = box.getContext();
        TextView v = text(box, label, 15,true, strong ? R.color.paper : R.color.ink,top);
        v.setBackground(shape(c, strong ? R.color.ink : R.color.surface,16,false));
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(c,50));
        pad(v,12,12);
        action(v,click);
        return v;
    }

    public static void divider(LinearLayout box, int top) {
        View v = add(box,new View(box.getContext()), top);
        v.setBackgroundColor(v.getContext().getColor(R.color.line));
        v.getLayoutParams().height = Math.max(1,dp(v.getContext(),1));
    }

    public static void feature(LinearLayout box, int image, String title, String body) {
        LinearLayout row = row(box, 16);
        ImageView icon = icon(row,image,44,R.color.ink);
        pad(icon,10,10);
        icon.setBackgroundResource(R.drawable.bg_circle);
        LinearLayout copy = add(row,stack(box.getContext()),0);
        weight(copy);
        copy.setPadding(dp(box.getContext(),14),0,0,0);
        text(copy,title,16,true,R.color.ink,0);
        note(copy,body,2);
    }

    public static String distance(double km) {
        if (!Double.isFinite(km)) return "Unavailable";
        return km < 1 ? String.format(Locale.US,"%.0f m", km * 1000)
                : String.format(Locale.US,"%.2f km", km);
    }

    public static String count(int n, String noun) {
        return String.format(Locale.US,"%,d %s%s",n,noun,n == 1 ? "" : "s");
    }

    public static void watch(TextView field, Consumer<String> listener) {
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable value) { listener.accept(value.toString()); }
        });
    }
}
