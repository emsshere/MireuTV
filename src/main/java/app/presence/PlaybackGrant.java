package app.presence;

import java.util.regex.*;

/** Main-thread state. No persisted grants. Only start may authorize a single playback. */
final class PlaybackGrant {
    private static final Pattern EP=Pattern.compile(".*:([0-9]{1,4}):([0-9]{1,5})$");
    private AddonServer.Event pending;
    private long received,lastSeen,length,pausedAt=-1,startedAt,resumeBy=-1;
    private Object token;
    private String item,identity;
    private boolean wasPaused;
    String reason="";
    private Object candidate;
    void clear(){
        candidate=null;pending=null;token=null;item=identity=null;wasPaused=false;pausedAt=resumeBy=-1;
    }
    void event(AddonServer.Event e,long now){
        if(e==null || "stop".equals(e.action)){clear();reason="";return;}
        if("pause".equals(e.action)){
            if(token==null || !e.id.equals(item))clear();
            if(token!=null)resumeBy=-1;
            return;
        }
        if(!"start".equals(e.action))return;
        if(!e.id.equals(item))clear();
        pending=e;received=now;candidate=null;reason="Waiting for TV session";
    }
    void unavailable(long now){
        if(token!=null){reason="Session ended";clear();}
        else if(pending!=null && now-received>5000){reason="Start expired before session matched";clear();}
    }
    boolean live(){return token!=null;}
    boolean accept(Object session,String fingerprint,String subtitle,long duration,long position,boolean paused,long now){
        if(session==null || fingerprint.isEmpty() || duration<=0 || position<0){
            unavailable(now);return false;
        }
        if(token!=null && (!token.equals(session) || !identity.equals(fingerprint)
                || Math.abs(length-duration)>2000 || now-lastSeen>6500
                || now-startedAt>duration+3600000L || (pausedAt>=0 && now-pausedAt>900000))){
            reason="Session changed • waiting for start";clear();return false;
        }
        if(pending!=null){
            if(candidate==null)candidate=session;
            if(!candidate.equals(session)){clear();reason="Session changed";return false;}
            long age=now-received;
            Matcher ep=EP.matcher(pending.id);
            int[] parts=Policy.episode(subtitle);
            boolean compatible=!ep.matches() || (parts!=null && Integer.parseInt(ep.group(1))==parts[0]
                    && Integer.parseInt(ep.group(2))==parts[1]);
            if(age>5000 || age<0){pending=null;reason="Start expired • "+reason;}
            else if(ep.matches() && parts==null){reason="Waiting for episode details";}
            else if(!compatible){pending=null;reason="Episode mismatch";}
            else if(pending.duration<=0 || Math.abs(pending.duration-duration)>2000)reason="Duration unavailable or different";
            else if(Math.abs(pending.position-position)>4000+age*2)reason="Position mismatch";
            else{
                if(token==null){startedAt=now;token=session;identity=fingerprint;length=duration;item=pending.id;}
                resumeBy=now+3500;pending=null;
            }
        }
        if(token==null)return false;
        // A paused session cannot silently become another viewer's active session.
        if(wasPaused && !paused && now>resumeBy){clear();reason="Waiting for resume event";return false;}
        if(paused && !wasPaused)pausedAt=now;
        if(!paused){pausedAt=-1;resumeBy=-1;}
        reason="Playback matched";wasPaused=paused;lastSeen=now;
        return true;
    }
}
