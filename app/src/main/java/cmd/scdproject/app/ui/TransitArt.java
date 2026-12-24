package cmd.scdproject.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

import cmd.scdproject.app.R;

/** Resolution-independent illustrations for the four pages. The diagram is decorative. */
public final class TransitArt extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int scene;
    private final int ink, light, mid, soft;
    public TransitArt(Context c) {
        super(c);
        ink = c.getColor(R.color.ink);
        light = c.getColor(R.color.paper);
        mid = Ui.dark(c) ? 0xff44474c : 0xffd3d7dc;
        soft = c.getColor(R.color.soft);
    }
    public void setScene(int value) { scene = value; invalidate(); }

    private void rect(Canvas c,int color,float x,float y,float w,float h,float radius) {
        paint.setColor(color);
        c.drawRoundRect(x,y,x+w,y+h,radius,radius,paint);
    }
    private void dot(Canvas c,int color,float x,float y,float r) {
        paint.setColor(color);
        c.drawCircle(x,y,r,paint);
    }
    private void line(Canvas c, int color, float width, float... xy) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        Path path = new Path();
        path.moveTo(xy[0],xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i],xy[i+1]);
        c.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float scale = Math.min(getWidth()/350f,getHeight()/168f);
        c.translate(getWidth()/2f - 175*scale,getHeight()/2f - 84*scale);
        c.scale(scale,scale);
        if (scene == 0 || scene == 3) cityBus(c,scene == 3);
        else diagram(c,scene == 1);
    }

    private void cityBus(Canvas c, boolean pink) {
        dot(c,soft,224,82,69);
        // Skyline and the distinctive domed silhouette of Mazar-e-Quaid.
        for (int i=0;i<15;i++) {
            int h = 15 + (i*19)%48;
            rect(c,mid,12+i*23,123-h,19,h,1);
            rect(c,soft,17+i*23,129-h,4,h-8,1);
        }
        dot(c,light,270,62,28);
        rect(c,light,230,61,80,62,1);
        rect(c,soft,250,72,40,68,19);
        rect(c,light,226,116,88,7,1);
        line(c,mid,2,12,128,340,128);
        line(c,mid,2,32,136,96,136,124,136);
        line(c,mid,2,215,136,321,136);
        paint.setColor(0x24000000);
        c.drawOval(57,125,287,144,paint);
        int body = pink ? 0xffe985ac : 0xfffdfdfd;
        int shade = pink ? 0xffb94477 : 0xffadb5be;
        int black = 0xff17191c;
        rect(c,shade,98,44,102,11,5);
        rect(c,black,66,49,214,77,12);
        rect(c,body,68,51,210,73,10);
        rect(c,black,68,57,210,44,8);
        // Tinted side windows, double doors and front windscreen.
        paint.setShader(new LinearGradient(70,58,99,98,0xff59626d,0xff252a34,Shader.TileMode.MIRROR));
        for (int i=0;i<5;i++) rect(c,0xffffffff,73+i*27,63,24,30,2);
        rect(c,0xffffffff,218,63,55,32,5);
        paint.setShader(null);
        rect(c,shade,68,106,143,14,2);
        rect(c,black,119,60,29,64,2);
        for (int i=0;i<2;i++) rect(c,0xff454b52,121+i*14,64,11,52,1);
        rect(c,black,193,61,17,62,1);
        rect(c,0xff525b64,195,64,12,51,1);
        line(c,0x60ffffff,2,236,65,222,84);
        line(c,0x60ffffff,2,245,65,225,92);
        line(c,0xff16181c,2,253,64,253,94);
        rect(c,black,235,52,28,6,2);
        rect(c,0xffffcf75,240,54,18,2,1);
        rect(c,black,215,112,64,10,4);
        rect(c,0xfffffbe1,219,113,11,5,2);
        rect(c,0xfffffbe1,263,113,11,5,2);
        rect(c,0xfff7ce60,241,119,15,5,1);
        rect(c,black,279,70,6,16,2);
        line(c,black,2,277,66,282,66,282,71);
        for (int x : new int[]{94,175,226,264}) {
            boolean front = x>200;
            if (front) rect(c,black,x,124,11,11,3);
            else {
                dot(c,black,x,122,15);
                dot(c,0xffa5abb3,x,122,8);
                dot(c,0xff484d53,x,122,4);
            }
        }
        line(c,ink,2,48,128,48,71);
        rect(c,ink,36,60,25,23,6);
        rect(c,light,41,65,15,11,2);
        rect(c,ink,43,66,11,5,1);
        dot(c,light,44,77,1.5f);
        dot(c,light,53,77,1.5f);
    }

    private void diagram(Canvas c, boolean pin) {
        c.save();
        c.clipRect(4,7,346,155);
        c.rotate(-13,175,88);
        for (int i=-2;i<10;i++) {
            line(c,mid,2,i*48,0,i*48,220);
            line(c,mid,2,-20,i*32,380,i*32);
        }
        line(c,soft,15,-2,14,98,113,198,113,292,12,385,12);
        line(c,light,8,-2,14,98,113,198,113,292,12,385,12);
        c.restore();
        line(c,ink,5,39,118,103,118,150,71,213,71,258,116,314,116);
        for (float[] point : new float[][]{{39,118},{103,118},{150,71},{213,71},{258,116},{314,116}}) {
            dot(c,ink,point[0],point[1],8);
            dot(c,light,point[0],point[1],4);
        }
        if (pin) {
            dot(c,0x25127aff,103,118,30);
            dot(c,light,103,118,13);
            dot(c,0xff2464cf,103,118,9);
            Path path = new Path();
            path.moveTo(258,111);
            path.cubicTo(254,104,222,77,222,54);
            path.cubicTo(222,6,294,6,294,54);
            path.cubicTo(294,77,262,104,258,111);
            paint.setColor(ink);
            c.drawPath(path,paint);
            dot(c,light,258,54,14);
        } else {
            rect(c,ink,130,19,103,34,17);
            line(c,light,3,154,36,209,36,201,28);
            line(c,light,3,209,36,201,44);
            rect(c,ink,304,106,20,20,3);
            rect(c,light,310,112,8,8,1);
        }
    }
}
