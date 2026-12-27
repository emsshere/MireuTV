package app.presence;

import java.util.ArrayDeque;

// Confined to the main looper. A newer send supersedes earlier native callbacks.
final class Delivery {
    private final ArrayDeque<Long> attempts=new ArrayDeque<>();
    private String previous="";
    private long sent=-100000, start, retryAt;
    private boolean pending;
    private int failures;
    void clear(){
        previous="";pending=false;failures=0;retryAt=0;
    }
    void acknowledge(boolean ok,long now){
        if(!pending) return;
        pending=false;
        if(ok){failures=0;retryAt=0;}
        else{
            failures++;
            retryAt=now+Math.min(30000L,2000L << Math.min(4,failures-1));
        }
    }
    boolean stalled(){return failures>=3;}
    // -1 means no change. Positive delays are revisited against fresh player state.
    long delay(String key,long from,long now){
        if(pending && now-sent>=10000) acknowledge(false,now);
        boolean changed=Policy.changed(key,previous,from,start,now,sent)
            || (key.startsWith("browse/") && now-sent>=10000);
        if(!changed && (pending || failures==0)) return -1;
        while(!attempts.isEmpty() && now-attempts.peekFirst()>=20000) attempts.removeFirst();
        long due=sent+900;
        if(!changed) due=Math.max(due,retryAt);
        if(attempts.size()>=5) due=Math.max(due,attempts.peekFirst()+20000);
        return Math.max(0,due-now);
    }
    void record(String key,long from,long now){
        attempts.addLast(now);
        sent=now;start=from;previous=key;pending=true;
    }
}
