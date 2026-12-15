package com.bilgepanter.deutschnivo.preview;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** Resolution-independent, consistent native outline icons. */
final class PremiumIcon extends Drawable {
 private final String key;private final int size;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 PremiumIcon(String key,int color,int size){this.key=key;this.size=size;p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 void line(Canvas c,float... xy){Path path=new Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,p);}
 void circle(Canvas c,float x,float y,float r){c.drawCircle(x,y,r,p);}
 @Override public void draw(Canvas c){c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);
 switch(key){
 case "home":line(c,3,11,12,3,21,11);line(c,5,10,5,21,10,21,10,15,14,15,14,21,19,21,19,10);break;
 case "cards":c.drawRoundRect(3,6,17,21,2.5f,2.5f,p);line(c,7,3,20,3,21,5,21,17);line(c,6,11,14,11);line(c,6,15,12,15);break;
 case "book":line(c,12,6,9,4,3,4,3,19,9,19,12,21,15,19,21,19,21,4,15,4,12,6,12,21);break;
 case "chart":line(c,3,3,3,21,21,21);line(c,8,17,8,11);line(c,13,17,13,6);line(c,18,17,18,9);break;
 case "spark":line(c,12,2,15,9,22,12,15,15,12,22,9,15,2,12,9,9,12,2);break;
 case "globe":circle(c,12,12,9);c.drawOval(8,3,16,21,p);line(c,3,12,21,12);break;
 case "sun":circle(c,12,12,4);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,12+(float)Math.cos(a)*7,12+(float)Math.sin(a)*7,12+(float)Math.cos(a)*10,12+(float)Math.sin(a)*10);}break;
 case "moon":{Path moon=new Path();moon.moveTo(20.8f,13.2f);moon.cubicTo(20.2f,18.1f,16.3f,21,12,21);moon.cubicTo(7,21,3,17,3,12);moon.cubicTo(3,7.7f,6.1f,3.8f,10.8f,3.2f);moon.cubicTo(9.4f,6.1f,10.1f,9.3f,12.4f,11.6f);moon.cubicTo(14.7f,13.9f,17.9f,14.6f,20.8f,13.2f);moon.close();c.drawPath(moon,p);break;}
 case "account":circle(c,12,7,3.5f);c.drawArc(4,13,20,25,180,180,false,p);break;
 case "left":line(c,15,6,9,12,15,18);break;case "right":line(c,9,6,15,12,9,18);break;
 case "up":line(c,6,15,12,9,18,15);break;case "down":line(c,6,9,12,15,18,9);break;
 case "speaker":line(c,3,9,7,9,12,5,12,19,7,15,3,15,3,9);c.drawArc(10,7,19,17,-65,130,false,p);c.drawArc(10,3,24,21,-62,124,false,p);break;
 case "again":c.drawArc(4,4,20,20,-140,300,false,p);line(c,3,4,3,11,10,11);break;
 case "hard":line(c,4,9,8,6,14,10,20,7);line(c,4,16,8,13,14,17,20,14);break;
 case "quiz":c.drawRoundRect(4,3,20,21,3,3,p);c.drawArc(9,6,15,12,190,245,false,p);line(c,12,12,12,14);circle(c,12,17,.4f);break;
 case "bookmark":line(c,6,3,18,3,18,21,12,17,6,21,6,3);break;
 case "calendar":c.drawRoundRect(3,5,21,21,2,2,p);line(c,3,10,21,10);line(c,7,3,7,7);line(c,17,3,17,7);break;
 case "circle":circle(c,12,12,7);break;
 case "mountain":line(c,2,20,10,7,14,13,17,9,22,20,2,20);line(c,7,12,10,7,13,12);break;
 case "fork":line(c,12,21,12,13,5,6);line(c,5,6,5,12);line(c,5,6,11,6);line(c,12,13,19,6,13,6);line(c,19,6,19,12);break;
 case "sprout":{line(c,12,21,12,11);Path leaf=new Path();leaf.moveTo(12,13);leaf.cubicTo(4,13,3,7,3,4);leaf.cubicTo(9,4,12,7,12,13);leaf.moveTo(12,11);leaf.cubicTo(13,5,17,3,21,3);leaf.cubicTo(21,9,17,12,12,11);c.drawPath(leaf,p);break;}
 case "balance":line(c,12,3,12,21);line(c,7,21,17,21);line(c,3,7,21,7);line(c,6,7,2,16,10,16,6,7);line(c,18,7,14,16,22,16,18,7);break;
 case "link":{c.save();c.rotate(-42,12,12);c.drawRoundRect(3,8,13,16,4,4,p);c.drawRoundRect(11,8,21,16,4,4,p);c.restore();break;}
 case "clock":circle(c,12,12,9);line(c,12,6,12,12,16,14);break;
 case "shield":line(c,12,3,20,6,20,13,17,18,12,21,7,18,4,13,4,6,12,3);line(c,8,12,11,15,16,10);break;
 case "check":line(c,4,12,9,17,20,6);break;
 }c.restore();}
 @Override public int getIntrinsicWidth(){return size;}@Override public int getIntrinsicHeight(){return size;}
 @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
