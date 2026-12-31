package app.presence;

/** Silence alone is not an exit event. */
final class BrowseState {
    static final int LOCKED=-2, LEFT=-1, NONE=0, ENTERED=1;
    static final long EXIT_GRACE=4000, MAX_SILENCE=15000;
    private boolean foreground;
    private long started, newest=-1, pendingExit=-1, lastGood=-1;

    // Recover a foreground transition older than the normal polling window.
    // Bound the initial read to this boot and the last day. Never infer a
    // foreground app from a playing media session or a remote interaction.
    static long queryFrom(long through,long now,long elapsed){
        long earliest=now-Math.min(elapsed,86400000L);
        return through<=0 || through>now ? earliest : Math.max(earliest,through-60000L);
    }

    static int signal(int prior,boolean nuvio,boolean resumed){
        // Losing focus alone can be an overlay or an in-app transition.
        if(!resumed)return prior;
        return nuvio?ENTERED:LEFT;
    }
    void sampled(int signal,long eventTime,long elapsed){
        lastGood=elapsed;
        if(signal!=NONE && eventTime>newest){
            newest=eventTime;
            if(signal==LOCKED) leave();
            else if(signal==ENTERED){
                foreground=true;
                pendingExit=-1;
            }else if(foreground && pendingExit<0) pendingExit=elapsed;
        }
        if(pendingExit>=0 && elapsed-pendingExit>=EXIT_GRACE) leave();
    }
    boolean fresh(long elapsed){
        if(lastGood>=0 && elapsed-lastGood<MAX_SILENCE) return true;
        playback();
        return false;
    }
    private void leave(){foreground=false;playback();pendingExit=-1;}
    void reset(){leave();newest=lastGood=-1;}
    void playback(){started=0;}
    long since(boolean allowed,boolean idle,long seconds,long elapsed){
        if(!allowed || !idle || !foreground) playback();
        else if(started==0 && pendingExit<0){
            started=seconds;
        }
        return started;
    }
}
