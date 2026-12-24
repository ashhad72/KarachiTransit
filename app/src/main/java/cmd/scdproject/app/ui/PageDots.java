package cmd.scdproject.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import cmd.scdproject.app.R;

/** Fixed bounds avoid rebuilding the carousel's children during a pager layout pass. */
public final class PageDots extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int index;
    private int total;

    public PageDots(Context c, AttributeSet attributes) {
        super(c,attributes);
    }

    public void display(int page, int pages) {
        index = page;
        total = pages;
        setContentDescription("Slide "+(index+1)+" of "+total+". Next slide");
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float x = 0, center = getHeight()/2f, radius = 3*density;
        for (int i=0;i<total;i++) {
            float width = (i == index ? 23 : 6)*density;
            paint.setColor(getContext().getColor(i == index ? R.color.ink : R.color.muted));
            paint.setAlpha(i == index ? 255 : 100);
            canvas.drawRoundRect(x,center-radius,x+width,center+radius,radius,radius,paint);
            x += width+7*density;
        }
    }
}
