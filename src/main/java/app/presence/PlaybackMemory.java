package app.presence;

// Some players briefly drop the episode and ID when leaving pause.
final class PlaybackMemory {
    private String previous="",episode="",id="";
    private long length,position,updated;
    private boolean paused,restoring;
    void clear(){previous=episode=id="";paused=restoring=false;}
    String[] update(String name,String sub,String mediaId,long duration,long pos,boolean pause,long now){
        String key=Policy.filmKey(name);
        String next=Posters.id(mediaId);
        boolean continuous=!key.isEmpty() && key.equalsIgnoreCase(previous) &&
            length==duration && duration>0 && Math.abs(pos-position)<5000 &&
            (pause || paused || restoring) && (next.isEmpty() || id.isEmpty() || next.equals(id));
        restoring=continuous && Policy.movie(name,sub) && now-updated<12000;
        if(restoring){
            if(!episode.isEmpty())sub=episode;
            if(next.isEmpty())next=id;
        }else updated=now;
        paused=pause;previous=key;length=duration;position=pos;
        episode=Policy.episode(sub)==null?"":sub;id=next;
        return new String[]{sub,next};
    }
}
