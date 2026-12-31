package app.presence;

import android.app.job.*;
import android.content.*;
import java.util.concurrent.*;

public final class UpdateJob extends JobService {
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private Future<?> task;
    static final int ID=7901;
    static void schedule(Context c){
        try{
            JobScheduler scheduler=c.getSystemService(JobScheduler.class);
            if(scheduler.getPendingJob(ID)==null)
                scheduler.schedule(new JobInfo.Builder(ID,new ComponentName(c,UpdateJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(12*3600000L).build());
        }catch(RuntimeException ignored){}
    }
    static String fetch(Context c)throws Exception{
        return Release.metadata(Release.open(Release.API));
    }
    static java.io.InputStream download(Context c,Release r)throws Exception{
        return Release.open(r.apk);
    }
    // Never store opt-in prerelease results in the background updater's cache.
    static Release checkBeta(Context c)throws Exception{
        String version=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;
        return Release.betaFrom(Release.metadata(Release.open(Release.BETAS)),version);
    }
    static Release check(Context c,boolean force)throws Exception{
        SharedPreferences store=c.getSharedPreferences("updates",0);
        String version=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;
        long age=System.currentTimeMillis()-store.getLong("when",0);
        if(!force && age>=0 && age<1800000 && store.contains("data"))
            return Release.parse(store.getString("data",""),version);
        String data=fetch(c);
        Release release=Release.parse(data,version);
        store.edit().putString("data",data).putLong("when",System.currentTimeMillis()).apply();
        return release;
    }
    public boolean onStartJob(JobParameters params){
        task=worker.submit(()->{
            try{check(this,true);}catch(Exception ignored){}
            if(!Thread.currentThread().isInterrupted())jobFinished(params,false);
        });
        return true;
    }
    public boolean onStopJob(JobParameters params){
        if(task!=null)task.cancel(true);
        return false;
    }
}
