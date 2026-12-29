package app.presence;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Random;

/** Small, resolution independent line icons. */
final class Glyph extends View {
    static final int MARK=0,SIGNAL=1,MIX=2,USER=3,NEXT=4,IMAGE=5,TEXT=6,BELL=7,SPARK=8,LOCK=9,APPS=10;
    final int kind;
    int ink;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    Glyph(Context c,int type,int color){
        super(c);kind=type;ink=color;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    void tint(int color){ink=color;invalidate();}
    protected void onDraw(Canvas c){
        c.scale(getWidth()/24f,getHeight()/24f);
        p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);path.reset();
        switch(kind){
        case APPS:
            for(int x:new int[]{3,14})for(int y:new int[]{3,14})c.drawRoundRect(x,y,x+7,y+7,2,2,p);
            break;
        case MARK:
            p.setStyle(Paint.Style.FILL);
            path.moveTo(3,5);path.quadTo(3,3,5,4);path.lineTo(15,10.5f);
            path.quadTo(17,12,15,13.5f);path.lineTo(5,20);path.quadTo(3,21,3,19);path.close();c.drawPath(path,p);
            p.setStyle(Paint.Style.STROKE);p.setColor(0xffbeb1ff);p.setStrokeWidth(2.4f);
            c.drawArc(6,3,22,21,-45,90,false,p);break;
        case SIGNAL:
            c.drawCircle(12,12,2,p);
            for(int r:new int[]{6,10})for(int a:new int[]{-43,137})
                c.drawArc(12-r,12-r,12+r,12+r,a,86,false,p);break;
        case MIX:
            for(int y=5;y<=19;y+=7){int x=y==12?16:8;c.drawLine(3,y,x-2.5f,y,p);c.drawLine(x+2.5f,y,21,y,p);c.drawCircle(x,y,2.4f,p);}break;
        case USER:
            c.drawCircle(12,7.5f,4,p);
            path.moveTo(4,21);path.cubicTo(4,12,20,12,20,21);c.drawPath(path,p);break;
        case NEXT:path.moveTo(9,6);path.lineTo(15,12);path.lineTo(9,18);c.drawPath(path,p);break;
        case IMAGE:
            c.drawRoundRect(3,3,21,21,4,4,p);c.drawCircle(8.5f,8.5f,1.3f,p);
            path.moveTo(4,18);path.lineTo(9,13);path.lineTo(12,16);path.lineTo(17,10);path.lineTo(21,14);c.drawPath(path,p);break;
        case TEXT:
            c.drawRoundRect(2,4,22,20,4,4,p);c.drawLine(6,11,18,11,p);c.drawLine(6,15,10,15,p);c.drawLine(14,15,18,15,p);break;
        case BELL:
            path.moveTo(4,17);path.quadTo(6,14,6,9);path.cubicTo(6,1,18,1,18,9);
            path.quadTo(18,14,20,17);path.close();c.drawPath(path,p);c.drawLine(10.5f,21,13.5f,21,p);break;
        case SPARK:
            path.moveTo(10,4);path.quadTo(11,12,19,13);path.quadTo(11,14,10,22);
            path.quadTo(9,14,1,13);path.quadTo(9,12,10,4);c.drawPath(path,p);
            c.drawLine(19,2,19,7,p);c.drawLine(16.5f,4.5f,21.5f,4.5f,p);break;
        case LOCK:
            c.drawRoundRect(4,10,20,21,3,3,p);c.drawArc(7,2,17,14,180,180,false,p);c.drawLine(12,14,12,17,p);break;
        }
    }
}

/** Original twilight landscape behind the local playback card. */
final class Dusk extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Random rand=new Random();
    private int palette;
    private float trail=1;
    private final Path clip=new Path();
    void palette(int value){palette=value;invalidate();}
    void launch(){
        android.animation.ValueAnimator movement=android.animation.ValueAnimator.ofFloat(0,1);
        movement.setStartDelay(70);movement.setDuration(640);
        movement.addUpdateListener(v->{trail=(Float)v.getAnimatedValue();invalidate();});
        trail=0;movement.start();
    }
    Dusk(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    private void wash(Canvas c,int[] colors,float[] at){
        p.setShader(new LinearGradient(0,0,0,236,colors,at,Shader.TileMode.CLAMP));
        c.drawRect(0,0,360,236,p);p.setShader(null);
    }
    private void pine(Canvas c,float x,float y,float size){
        path.reset();path.moveTo(x,y-size);
        for(int s=1;s>=-1;s-=2){
            for(int i=1;i<=5;i++){
                int k=s>0?i:6-i;
                float yy=y-size+k*size*.19f,w=k*size*.029f;
                if(s<0)path.lineTo(x+s*w*.5f,yy-size*.05f);
                path.lineTo(x+s*w,yy);
                if(s>0)path.lineTo(x+s*w*.5f,yy-size*.05f);
            }
            if(s>0)path.lineTo(x,y);
        }
        path.close();c.drawPath(path,p);
    }
    private void ridge(Canvas c,int color,float[] heights,float jitter,float trees){
        p.setColor(color);path.reset();path.moveTo(0,236);
        for(int x=0;x<=360;x+=2){
            int i=Math.min(x/30,11);float f=(x-30*i)/30f;
            float y=heights[i]*(1-f)+heights[i+1]*f+rand.nextFloat()*jitter;
            path.lineTo(x,y);if(trees>0)pine(c,x,y+2,trees*(.22f+rand.nextFloat()));
        }
        path.lineTo(360,236);path.close();c.drawPath(path,p);
    }
    protected void onDraw(Canvas c){
        rand.setSeed(4792);
        float rad=25*getResources().getDisplayMetrics().density;
        clip.reset();clip.addRoundRect(0,0,getWidth(),getHeight(),rad,rad,Path.Direction.CW);
        c.clipPath(clip);
        c.scale(getWidth()/360f,getHeight()/236f);
        int[] sky=palette==1?new int[]{0xff032332,0xff166070,0xff6fcbb9,0xffe6f4c2,0xff6497b5}:
            palette==2?new int[]{0xff492348,0xffa44768,0xfff48b7a,0xffffd6a5,0xffbf6171}:
            new int[]{0xff222154,0xff6566b6,0xffbc92d4,0xfffbbbab,0xff694c88};
        wash(c,sky,new float[]{0,.25f,.42f,.57f,1});
        for(int i=0;i<94;i++){
            int x=rand.nextInt(360),y=rand.nextInt(95);
            p.setColor(0xffffffff);p.setAlpha(70+rand.nextInt(180));c.drawCircle(x,y,rand.nextFloat()*.85f+.2f,p);
            if(i%18==0){c.drawLine(x-2,y,x+2,y,p);c.drawLine(x,y-2,x,y+2,p);}
        }
        p.setColor(0xffffffff);
        p.setShader(new RadialGradient(252,70,72,0xafffe3ce,0x00ffe3ce,Shader.TileMode.CLAMP));
        c.drawCircle(252,70,72,p);p.setShader(null);p.setColor(0xffffefdc);c.drawCircle(252,70,24,p);
        c.save();c.translate((1-trail)*109,(trail-1)*50);
        p.setShader(new LinearGradient(175,20,116,48,0x00ffffff,0xffffffff,Shader.TileMode.CLAMP));
        p.setStrokeWidth(1.1f);c.drawLine(175,20,116,48,p);p.setShader(null);c.drawCircle(116,48,1.25f,p);c.restore();
        ridge(c,palette==1?0xff388184:palette==2?0xffad5a76:0xff846ba5,new float[]{85,71,91,83,98,89,109,91,112,106,82,91,68},4,0);
        ridge(c,palette==1?0xff215561:palette==2?0xff713d61:0xff564884,new float[]{55,74,68,99,110,107,117,127,116,112,103,87,97},3,0);
        ridge(c,palette==1?0xff163447:palette==2?0xff43264e:0xff343061,new float[]{92,85,98,112,125,124,132,140,132,127,114,106,80},2,7);
        p.setShader(new LinearGradient(0,132,0,211,sky[2],0xff252648,Shader.TileMode.CLAMP));
        c.drawRect(0,133,360,236,p);p.setShader(null);
        for(int i=0;i<185;i++){
            float y=134+rand.nextFloat()*64,x=252+(rand.nextFloat()-.5f)*(y-92);
            p.setColor(0x77ffd5b1);c.drawLine(x,y,x+rand.nextFloat()*9,y,p);
        }
        ridge(c,0xff1a203f,new float[]{102,112,135,138,150,155,162,183,162,149,137,135,115},2,12);
        ridge(c,0xff10162e,new float[]{110,142,146,153,159,165,181,190,170,165,159,151,134},2,21);
        for(int i=0;i<8;i++){float x=rand.nextFloat()*40;pine(c,x,155,115-x*1.7f);pine(c,360-x,165,104-x*1.6f);}
        wash(c,new int[]{0x22101429,0x00101429,0xbd101528,0xff101528},new float[]{0,.32f,.63f,1});
    }
}
