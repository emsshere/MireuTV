package app.presence;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.Arrays;

final class PinScreen extends FrameLayout {
    static final int UNLOCK=0,ENABLE=1,CHANGE=2,DISABLE=3;
    private final Main a;
    final int purpose;
    private final TextView heading,description,feedback;
    private final TextView[] slots=new TextView[4];
    private final Button[] keys=new Button[12];
    private final byte[] digits=new byte[4];
    private byte[] first;
    private int count;
    private boolean creating,dead,verified;
    boolean authorized(){return verified;}
    private long blockedUntil;
    private final Runnable tick=this::drawState;

    PinScreen(Main host,int action){
        super(host);a=host;purpose=action;creating=action==ENABLE;
        setSaveEnabled(false);setFilterTouchesWhenObscured(true);
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff241a42,0xff0c1020,0xff101f2a}));
        LinearLayout panel=a.box(true);a.pad(panel,28,26);
        panel.setBackground(a.shape(0xff14182a,26,0xff393454));
        panel.setElevation(a.dp(12));
        addView(panel,new FrameLayout.LayoutParams(a.dp(658),-2,Gravity.CENTER));
        LinearLayout left=a.box(false);a.put(panel,left,0,-2,1,0);
        LinearLayout brand=a.box(true);a.add(left,brand,0);
        ImageView logo=new ImageView(a);logo.setImageResource(R.drawable.mireu);
        a.put(brand,logo,36,36,0,0);a.gap(brand,10);
        a.put(brand,a.text("MireuTV",19,0xffffda8a,true),-2,-2,0,0);
        heading=a.label(left,"",25,Main.WHITE,true,22);
        description=a.label(left,"",15,Main.SOFT,false,8);
        LinearLayout dots=a.box(true);a.add(left,dots,20);
        for(int i=0;i<4;i++){
            if(i>0)a.gap(dots,10);
            TextView t=slots[i]=a.text("",21,Main.LILAC,true);
            t.setGravity(Gravity.CENTER);a.put(dots,t,46,52,0,0);
        }
        feedback=a.label(left,"",14,Main.ROSE,true,12);feedback.setMinLines(2);
        a.gap(panel,22);
        LinearLayout grid=a.box(false);a.put(panel,grid,276,-2,0,0);
        String[] names={"1","2","3","4","5","6","7","8","9","Clear","0","Delete"};
        for(int r=0;r<4;r++){
            LinearLayout row=a.box(true);a.add(grid,row,r==0?0:10);
            for(int c=0;c<3;c++){
                if(c!=0)a.gap(row,10);
                int i=r*3+c;
                Button key=keys[i]=new Button(a);
                key.setId(View.generateViewId());key.setText(names[i]);key.setAllCaps(false);
                key.setTextSize(names[i].length()==1?22:14);key.setLetterSpacing(0);
                key.setTypeface(Typeface.DEFAULT_BOLD);key.setStateListAnimator(null);
                key.setMinWidth(0);key.setPadding(0,0,0,0);
                a.put(row,key,0,56,1,0);
                style(key,false);
                key.setOnFocusChangeListener((v,f)->style(key,f));
                key.setOnClickListener(v->press(i));
            }
        }
        for(int i=0;i<12;i++){
            Button k=keys[i];
            k.setNextFocusLeftId(keys[i%3==0?i:i-1].getId());
            k.setNextFocusRightId(keys[i%3==2?i:i+1].getId());
            k.setNextFocusUpId(keys[i<3?i:i-3].getId());
            k.setNextFocusDownId(keys[i>=9?i:i+3].getId());
        }
        a.label(grid,"OK to enter   ·   Back to "+(action==UNLOCK?"exit":"cancel"),13,Main.SOFT,false,14).setGravity(Gravity.CENTER);
        if(!creating)try{block(a.pins.delay());}catch(Exception e){failure();}
        drawState();
    }
    void focus(){keys[4].requestFocus();}
    private void style(Button key,boolean focused){
        a.touch(key,focused?0xffab8bff:0xff252b44,16,focused?0xffddccff:0xff383f5b);
        key.setTextColor(focused?0xff120f23:Main.WHITE);
    }
    private void block(int seconds){
        blockedUntil=android.os.SystemClock.elapsedRealtime()+1000L*seconds;
    }
    private void drawState(){
        if(dead)return;
        a.h.removeCallbacks(tick);
        heading.setText(first!=null?"Confirm PIN":creating?"Create a PIN":purpose==UNLOCK?"Welcome back":purpose==CHANGE?"Change PIN":"Disable App Lock");
        description.setText(first!=null?"Enter the same four digits again.":creating?"Choose four digits you’ll remember.":purpose==UNLOCK?"Enter your PIN to unlock MireuTV.":"Enter your current PIN to continue.");
        for(int i=0;i<4;i++){
            slots[i].setText(i<count?"●":"");
            slots[i].setBackground(a.shape(i<count?0xff352957:0xff1e2339,13,i==count?Main.LILAC:0xff414761));
        }
        long left=blockedUntil-android.os.SystemClock.elapsedRealtime();
        if(left>0){
            feedback.setText("Try again in "+((left+999)/1000)+" seconds.");
            a.h.postDelayed(tick,Math.min(left,1000));
        }else if(blockedUntil>0){blockedUntil=0;feedback.setText("");}
    }
    boolean key(KeyEvent e){
        int k=e.getKeyCode(),digit=-1;
        if(k>=KeyEvent.KEYCODE_0 && k<=KeyEvent.KEYCODE_9)digit=k-KeyEvent.KEYCODE_0;
        if(k>=KeyEvent.KEYCODE_NUMPAD_0 && k<=KeyEvent.KEYCODE_NUMPAD_9)digit=k-KeyEvent.KEYCODE_NUMPAD_0;
        if(digit<0 && k!=KeyEvent.KEYCODE_DEL && k!=KeyEvent.KEYCODE_CLEAR)return false;
        if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0)
            press(digit<0?(k==KeyEvent.KEYCODE_DEL?11:9):digit==0?10:digit-1);
        return true;
    }
    private void clear(){Arrays.fill(digits,(byte)0);count=0;}
    void destroy(){
        dead=true;a.h.removeCallbacks(tick);clear();
        if(first!=null)Arrays.fill(first,(byte)0);
        first=null;
    }
    private void failure(){
        destroy();feedback.setText("PIN unavailable. Close and reopen MireuTV.");
    }
    private void press(int index){
        if(dead || count>=4 || a.pin!=this || !a.canEnterPin() || blockedUntil>android.os.SystemClock.elapsedRealtime())return;
        feedback.setText("");blockedUntil=0;
        if(index==9)clear();
        else if(index==11){if(count>0)digits[--count]=0;}
        else digits[count++]=(byte)(index==10?0:index+1);
        if(count==4){
            try{
                if(!creating){
                    if(!a.pins.verify(digits)){
                        block(a.pins.delay());feedback.setText("Incorrect PIN. Try again.");
                    }else if(purpose==CHANGE)creating=true;
                    else{
                        if(purpose==DISABLE)a.pins.disable();
                        else if(purpose==UNLOCK)verified=true;
                        a.pinComplete(this);return;
                    }
                }else if(first==null)first=digits.clone();
                else if(java.security.MessageDigest.isEqual(first,digits)){
                    a.pins.set(digits);a.pinComplete(this);return;
                }else{
                    Arrays.fill(first,(byte)0);first=null;
                    feedback.setText("PINs didn’t match. Start again.");
                }
            }catch(Exception e){failure();return;}
            clear();
        }
        drawState();
    }
}
