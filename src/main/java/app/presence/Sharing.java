package app.presence;

import android.app.*;
import android.content.*;
import android.os.*;

public final class Sharing extends Service {
    private static final String CHANNEL="sharing", STOP="app.presence.STOP";
    private static Sharing current;

    static boolean notificationBlocked(Activity a){
        NotificationManager nm=a.getSystemService(NotificationManager.class);
        NotificationChannel channel=nm.getNotificationChannel(CHANNEL);
        return !nm.areNotificationsEnabled() ||
            (channel!=null && channel.getImportance()==NotificationManager.IMPORTANCE_NONE);
    }
    static boolean begin(Activity a){
        try{
            a.startForegroundService(new Intent(a,Sharing.class));
            return true;
        }catch(RuntimeException e){
            Listener.result="Cannot start background sharing • "+e.getClass().getSimpleName();
            return false;
        }
    }
    static void end(){
        if(current!=null){
            current.stopForeground(STOP_FOREGROUND_REMOVE);
            current.stopSelf();
            current=null;
        }
    }
    public IBinder onBind(Intent intent){return null;}
    public int onStartCommand(Intent intent,int flags,int id){
        current=this;
        if(intent==null || STOP.equals(intent.getAction()) || !Listener.enabled){
            Listener.stopSharing();
            return START_NOT_STICKY;
        }
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Discord sharing",NotificationManager.IMPORTANCE_LOW));
            PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
            PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Sharing.class)
                .setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder builder=new Notification.Builder(this,CHANNEL)
                .setContentTitle("MireuTV sharing is on")
                .setContentText("Sharing stays on after you close the app")
                .setSmallIcon(android.R.drawable.ic_media_play).setContentIntent(open)
                .setOngoing(true).setShowWhen(false)
                .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Stop sharing",stop).build());
            if(Build.VERSION.SDK_INT>=31)
                builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
            startForeground(52,builder.build());
        }catch(RuntimeException e){
            Listener.stopSharing();
            Listener.result="Background sharing unavailable • "+e.getClass().getSimpleName();
        }
        return START_NOT_STICKY;
    }
    // Removing the UI task leaves this foreground service and the linked session running.
    public void onDestroy(){
        if(current==this){current=null;Listener.stopSharing();}
        super.onDestroy();
    }
}
