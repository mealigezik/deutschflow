package com.bilgepanter.deutschnivo.preview;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/** The head of the flashcard handles gestures; the answer details remain vertically scrollable. */
final class SwipeCardSurface extends LinearLayout {
    interface Listener { void swipe(CardGesture.Direction direction); }
    private final Listener listener;
    private final float density,slop;
    private float startX,startY;
    private boolean tracking,moved;
    private int pointer=-1;

    SwipeCardSurface(Context context,Listener listener,Runnable tap){
        super(context);
        this.listener=listener;density=getResources().getDisplayMetrics().density;
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        setOrientation(VERTICAL);setClickable(true);setFocusable(true);
        setOnClickListener(v->tap.run());
    }
    private void reset(){
        tracking=false;pointer=-1;setTranslationX(0);setTranslationY(0);
        if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                tracking=true;moved=false;pointer=event.getPointerId(0);
                startX=event.getRawX();startY=event.getRawY();
                if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                reset();return true;
            case MotionEvent.ACTION_MOVE:
                if(!tracking||event.getPointerId(0)!=pointer)return true;
                float dx=event.getRawX()-startX,dy=event.getRawY()-startY;
                if(Math.max(Math.abs(dx),Math.abs(dy))>slop)moved=true;
                setTranslationX(Math.max(-24*density,Math.min(24*density,dx*.20f)));
                setTranslationY(Math.max(-16*density,Math.min(16*density,dy*.16f)));
                return true;
            case MotionEvent.ACTION_UP:
                if(!tracking)return true;
                float x=event.getRawX()-startX,y=event.getRawY()-startY;
                CardGesture.Direction direction=CardGesture.direction(x,y,42*density);
                boolean tap=!moved&&Math.max(Math.abs(x),Math.abs(y))<=slop;
                reset();
                if(direction!=CardGesture.Direction.NONE)listener.swipe(direction);
                else if(tap)performClick();
                return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){return super.performClick();}
}
