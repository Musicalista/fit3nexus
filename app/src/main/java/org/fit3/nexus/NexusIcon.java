package org.fit3.nexus;
import android.content.Context;import android.graphics.*;import android.view.View;
final class NexusIcon extends View{
 final String type;final int color;final Paint p=new Paint(3);
 NexusIcon(Context c,String t,int col){super(c);type=t;color=col;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 void line(Canvas c,float... xy){Path path=new Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,p);}
 void box(Canvas c,float l,float t,float r,float b,float radius){c.drawRoundRect(l,t,r,b,radius,radius,p);}
 protected void onDraw(Canvas c){super.onDraw(c);float scale=Math.min(getWidth(),getHeight())/32f;c.save();c.translate((getWidth()-32*scale)/2,(getHeight()-32*scale)/2);c.scale(scale,scale);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
 switch(type){case "apps":for(int x=8;x<=24;x+=16)for(int y=8;y<=24;y+=16)c.drawCircle(x,y,4,p);break;
 case "game":box(c,3,8,29,25,7);line(c,8,16,14,16);line(c,11,13,11,19);c.drawCircle(22,14,1,p);c.drawCircle(25,18,1,p);break;
 case "chat":box(c,3,4,29,25,10);line(c,8,24,5,29,15,25);break;
 case "keyboard":box(c,3,7,29,25,3);for(int x=8;x<28;x+=5)for(int y=12;y<=17;y+=5)c.drawPoint(x,y,p);line(c,10,21,22,21);break;
 case "music":line(c,12,23,12,7,26,4,26,20);line(c,12,12,26,9);c.drawOval(4,20,12,27,p);c.drawOval(18,17,26,24,p);break;
 case "heart":line(c,16,28,4,16,3,10,7,5,12,5,16,10,20,5,25,5,29,10,28,16,16,28);line(c,5,16,11,16,14,11,18,21,21,16,27,16);break;
 case "shield":line(c,16,3,28,8,26,21,16,29,6,21,4,8,16,3);line(c,10,16,14,20,22,11);break;
 case "drive":line(c,4,20,8,8,24,8,28,20);box(c,3,20,29,28,2);c.drawPoint(23,24,p);break;
 case "home":line(c,3,14,16,3,29,14,26,14,26,28,19,28,19,19,13,19,13,28,6,28,6,14);break;
 case "store":box(c,5,13,27,29,2);line(c,3,13,7,4,25,4,29,13,3,13);box(c,12,20,20,29,1);break;
 case "settings":c.drawCircle(16,16,11,p);c.drawCircle(16,16,4,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;line(c,16+11*(float)Math.cos(a),16+11*(float)Math.sin(a),16+14*(float)Math.cos(a),16+14*(float)Math.sin(a));}break;
 case "device":p.setStrokeWidth(1);p.setColor(0xff53595d);p.setStyle(Paint.Style.FILL);box(c,8,0,24,32,4);p.setColor(0xff111315);box(c,3,6,29,26,5);p.setStyle(Paint.Style.STROKE);p.setColor(0xffaeb4b8);box(c,3,6,29,26,5);p.setStyle(Paint.Style.FILL);p.setColor(color);box(c,9,21,23,22,1);p.setColor(0xfff5f6f7);p.setTextSize(4);p.setTextAlign(Paint.Align.CENTER);c.drawText("NEXUS",16,14,p);p.setTextSize(5);c.drawText("FIT3",16,19,p);break;
 default:box(c,11,1,21,7,2);box(c,11,25,21,31,2);box(c,7,7,25,25,5);line(c,16,11,16,16,20,18);break;}
 c.restore();}
}
