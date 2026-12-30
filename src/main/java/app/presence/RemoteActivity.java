package app.presence;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/** Optional AFK reset signal. No node access, key filtering or section detection. */
public final class RemoteActivity extends AccessibilityService {
    static boolean connected;
    private void connection(boolean value){
        if(connected==value)return;
        connected=value;
        Listener.helperChanged(value);
    }
    @Override protected void onServiceConnected(){connection(true);}
    @Override public boolean onUnbind(android.content.Intent intent){
        connection(false);
        return super.onUnbind(intent);
    }
    @Override public void onDestroy(){
        connection(false);
        super.onDestroy();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(!connected || !Listener.enabled || Listener.active==null)return;
        CharSequence pkg=event.getPackageName();
        if(pkg==null || Policy.player(pkg.toString())<0 || Policy.player(pkg.toString())!=Policy.owner)return;
        switch(event.getEventType()){
            case AccessibilityEvent.TYPE_VIEW_CLICKED:
            case AccessibilityEvent.TYPE_VIEW_FOCUSED:
            case AccessibilityEvent.TYPE_VIEW_SELECTED:
            case AccessibilityEvent.TYPE_VIEW_SCROLLED:
            case AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED:
                if(Browsing.enabled(this) && Browsing.granted(this))Listener.onNavigation();
                break;
        }
    }
    @Override public void onInterrupt(){}
}
