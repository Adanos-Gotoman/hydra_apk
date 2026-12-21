package com.example.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

// Local diagnostic surface. Touch selects a label, never generates an input report.
final class RemotePanel extends View {
    private static final int PAPER=0xffe6edf7, MUTED=0xff9cacc1, MINT=0xff58e4bd,
        AMBER=0xffffc369, LINE=0xff344256, DARK=0xff101722, FACE=0xff1a2331;
    private static final String[] KEYS={"REC","C1","C2","Фото","Назад","H","Ⅱ","C3","↑","←","5D","→","↓","C","N","S"};
    private static final int[] X={55,330,630,905,302,361,424,658,555,503,555,607,555,423,480,537};
    private static final int[] Y={35,35,35,35,132,132,132,132,112,162,162,162,212,69,69,69};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SharedPreferences prefs;
    private final int[] bits=new int[KEYS.length], axes=new int[6];
    private int selected=-1, previous;
    private boolean binding, live, mapped;
    private float scale, dx, dy;
    private Rm510Input.ViewData frame;

    RemotePanel(Context context, SharedPreferences prefs) {
        super(context);
        this.prefs=prefs;
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        for(int i=0;i<bits.length;i++) bits[i]=prefs.getInt("key.v1."+i,0);
        reload();
        setContentDescription("Проверка стиков, колёс и кнопок RM510B");
    }
    void reload() {
        mapped=true;
        int used=0;
        for(int i=0;i<6;i++) {
            int v=axes[i]=prefs.getInt("axis.v1."+i,0);
            if(v==0 || v < -6 || v>6 || (used & (1<<Math.abs(v)))!=0) mapped=false;
            used |= 1<<Math.abs(v);
        }
    }
    void cancelBinding() { selected=-1; binding=false; invalidate(); }
    void update(Rm510Input.ViewData data) {
        frame=data;
        live=data.live;
        if(!live) cancelBinding();
        if(selected>=0 && live) {
            if(data.pressed==0) binding=true;
            if(binding && previous==0 && data.pressed!=0) {
                if(Integer.bitCount(data.pressed)==1) {
                    SharedPreferences.Editor e=prefs.edit();
                    for(int i=0;i<bits.length;i++) {
                        if(i==selected || bits[i]==data.pressed) {
                            bits[i]=i==selected ? data.pressed : 0;
                            e.putInt("key.v1."+i,bits[i]);
                        }
                    }
                    e.apply();
                    cancelBinding();
                } else binding=false;
            }
        }
        previous=data.pressed;
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        if(!isEnabled() || !live || scale<=0) return false;
        if(event.getActionMasked()==MotionEvent.ACTION_UP) {
            performClick();
            float x=(event.getX()-dx)/scale, y=(event.getY()-dy)/scale;
            int hit=-1;
            for(int i=0;i<bits.length;i++) if(Math.hypot(x-X[i],y-Y[i])<26) hit=i;
            selected=hit==selected ? -1 : hit;
            binding=previous==0;
            invalidate();
        }
        return true;
    }
    @Override public boolean performClick() { super.performClick(); return true; }
    private void label(Canvas c,String s,float x,float y,float size,int color) {
        p.setColor(color); p.setTextSize(size); c.drawText(s,x,y-(p.ascent()+p.descent())/2,p);
    }
    private void box(Canvas c,float x,float y,float w,float h,float r,int color) {
        p.setColor(color); c.drawRoundRect(x-w/2,y-h/2,x+w/2,y+h/2,r,r,p);
    }
    private void dot(Canvas c,float x,float y,float r,int color) {
        p.setColor(color); c.drawCircle(x,y,r,p);
    }
    private float value(int i) {
        return live && mapped ? frame.deflection(axes[i]) : 0;
    }
    private void stick(Canvas c,int x,int i) {
        int y=156;
        float a=value(i), b=value(i+1);
        boolean active=live && mapped;
        dot(c,x,y,93,LINE); dot(c,x,y,91,DARK);
        dot(c,x,y,64,LINE); dot(c,x,y,63,DARK);
        box(c,x,y,178,1,0,LINE); box(c,x,y,1,178,0,LINE);
        for(int k=-3;k<=3;k++) {
            box(c,x+k*20,y,1,7,0,MUTED); box(c,x,y+k*20,7,1,0,MUTED);
        }
        if(active) {
            float px=x+a*70, py=y-b*70;
            p.setColor(MINT); p.setStrokeWidth(3); c.drawLine(x,y,px,py,p);
            dot(c,px,py,18,MINT); dot(c,px,py,13,FACE); dot(c,px,py,6,MINT);
        } else label(c,"—",x,y,24,MUTED);
        label(c,(i==0?"Левый":"Правый")+(active?"   X "+Math.round(a*100)+"   Y "+Math.round(b*100):" стик"),x,266,16,PAPER);
    }
    private void wheel(Canvas c,int x,int i) {
        box(c,x,35,202,36,12,DARK);
        for(int j=-9;j<=9;j++) box(c,x+j*10,35,2,j%3==0?22:14,1,LINE);
        if(live && mapped) box(c,x+value(i)*90,35,6,26,3,MINT);
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if(frame==null) return;
        scale=Math.min(getWidth()/960f,getHeight()/360f);
        dx=(getWidth()-960*scale)/2; dy=(getHeight()-360*scale)/2;
        c.save(); c.translate(dx,dy); c.scale(scale,scale);
        box(c,480,143,952,280,42,FACE);
        wheel(c,184,4); wheel(c,776,5);
        stick(c,160,0); stick(c,800,2);
        box(c,480,69,168,53,25,DARK);
        box(c,555,162,154,50,24,DARK); box(c,555,162,50,154,24,DARK);
        for(int i=0;i<bits.length;i++) {
            int x=X[i],y=Y[i];
            boolean down=live && (bits[i]&frame.pressed)!=0;
            int bg=selected==i?AMBER:down?MINT:bits[i]!=0?0xff285650:LINE;
            int fg=selected==i||down?DARK:PAPER;
            dot(c,x,y,23,bg);
            if(i==0) dot(c,x,y,10,0xffff525f);
            else if(i==3) {
                box(c,x,y,28,19,4,fg);box(c,x,y-10,13,6,2,fg);
                dot(c,x,y,7,bg);dot(c,x,y,4,fg);
            } else if(i==4) {
                p.setColor(fg);p.setStrokeWidth(3);
                c.drawLine(x-10,y,x+10,y,p);c.drawLine(x-10,y,x,y-9,p);c.drawLine(x-10,y,x,y+9,p);
            } else label(c,KEYS[i],x,y,18,fg);
        }
        for(int i=0;i<16;i++) {
            boolean on=live && (frame.pressed&(1<<i))!=0;
            box(c,30+60*i,339,54,33,7,on?MINT:(frame.seen&(1<<i))!=0?LINE:FACE);
            label(c,"B"+i,30+60*i,339,16,on?DARK:PAPER);
        }
        String tip=!isEnabled()?"Следуйте подсказкам над пультом":!live?"Нет свежих данных USB":selected>=0?
            KEYS[selected]+"  •  Отпустите кнопки и нажмите одну на пульте. Повторный тап — отмена":
            !mapped?"Нажмите «Оси», чтобы определить стики и колёса":
            "Для привязки коснитесь значка и нажмите кнопку на пульте";
        label(c,tip,480,302,17,selected>=0?AMBER:MUTED);
        c.restore();
    }
}
