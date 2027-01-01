package ma.evomind.seed;

import android.graphics.*;
import android.view.*;
import android.content.Context;
import android.os.SystemClock;

// An original floating ink-drop with independent gaze, fins and a luminous sprout.
final class EvoView extends View {
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path path=new Path();
  private final RectF box=new RectF();
  private final Shader coat=new LinearGradient(20,20,72,82,0xff77e6da,0xff4164e6,Shader.TileMode.CLAMP);
  private long joy,typing,active;
  private boolean thinking;
  EvoView(Context c){
    super(c);setContentDescription("إيفو، اضغط لفتح الدفتر");active=now();
  }
  long now(){return SystemClock.uptimeMillis();}
  void happy(){active=now();joy=active+1700;invalidate();}
  void listen(){active=now();typing=active+1300;invalidate();}
  void think(boolean state){thinking=state;active=now();invalidate();}
  void oval(Canvas c,int color,float x,float y,float w,float h){
    p.setColor(color);box.set(x-w,y-h,x+w,y+h);c.drawOval(box,p);
  }
  protected void onDraw(Canvas c){
    long ms=now();
    boolean still=!android.animation.ValueAnimator.areAnimatorsEnabled();
    float t=still?0:(ms%60000)/1000f;
    boolean smile=ms<joy&&!thinking, read=ms<typing&&!thinking&&!smile, sleep=ms-active>45000&&!thinking;
    float wave=(float)Math.sin(t*3.14),bob=smile?(float)Math.abs(Math.sin(t*10))*7:wave*2;
    c.save();c.scale(getWidth()/100f,getHeight()/100f);
    oval(c,0x20244db1,50,89,23-bob,4);
    c.translate(50,51-bob);c.rotate(sleep?-10:read?6:wave*3);
    int night=0xff142348, aqua=0xff6cebd0;
    for(int s=-1;s<=1;s+=2){
      c.save();c.translate(s*27,8);c.rotate(s*(smile?55+wave*30:-28+wave*8));
      oval(c,0xff4681dc,s*6,0,12,7);c.restore();
    }
    path.reset();path.moveTo(-32,6);path.cubicTo(-35,-18,-15,-31,5,-29);
    path.quadTo(12,-39,26,-39);path.quadTo(18,-32,20,-23);
    path.cubicTo(37,-10,40,29,9,31);path.cubicTo(-16,34,-31,25,-32,6);
    p.setShader(coat);c.translate(-50,-50);path.offset(50,50);c.drawPath(path,p);c.translate(50,50);p.setShader(null);
    oval(c,night,0,2,26,20);
    float x=thinking?wave*6:read?4:0,y=thinking?-4:read?5:0;
    for(int s=-1;s<=1;s+=2){
      float a=s*10+x;
      if(smile||sleep||(!still&&ms%4200<150)){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(aqua);
        box.set(a-4,y-5,a+4,y+3);c.drawArc(box,smile?205:25,130,false,p);p.setStyle(Paint.Style.FILL);
      }else oval(c,0xffeaffff,a,y,3.6f,6);
      oval(c,0xfffa9aae,s*17,8,3,1.6f);
    }
    if(sleep){p.setColor(night);p.setTextSize(14);c.drawText("z",26,-22,p);}
    else if(thinking)for(int i=0;i<3;i++)oval(c,aqua,(i-1)*5,11,1.5f,1.5f+(float)Math.sin(t*7+i));
    else oval(c,aqua,x/2,10,4,smile?3:1.2f);
    c.restore();
    if(!still&&isShown())postInvalidateDelayed(sleep?180:40);
  }
}
