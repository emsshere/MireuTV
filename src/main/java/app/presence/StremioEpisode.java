package app.presence;

import java.util.*;
import java.util.regex.*;

final class StremioEpisode {
    private static final Pattern CODE=Pattern.compile(
        "(?iu)(?:^|[\\s:|•–—-])(?:S(?:eason)? *([0-9]{1,3})[ .,:–—-]*E(?:p(?:isode)?)?[. ]*([0-9]{1,4})|([0-9]{1,3})x([0-9]{1,4}))(?![\\p{L}0-9])");
    private static final Pattern ID=Pattern.compile("^(?:imdb:)?tt[0-9]{6,12}:([0-9]{1,3}):([0-9]{1,4})$");
    static String code(int season,int number){
        return String.format(Locale.ROOT,"S%02dE%02d",season,number);
    }
    static String line(String code,String name){
        return Policy.clean(code+(name.isEmpty()?"":" - "+name));
    }
    static String[] parse(String title,String subtitle,String mediaId,String... extras){
        String[] old=Policy.stream(title,subtitle);
        String show=old[0],name=old[1];
        // Never forward descriptions, IDs or filenames as activity text.
        String[] inputs=new String[2+extras.length];
        inputs[0]=title;inputs[1]=subtitle;
        System.arraycopy(extras,0,inputs,2,extras.length);
        for(int i=0;i<inputs.length;i++){
            String value=Policy.clean(inputs[i]);
            Matcher m=CODE.matcher(value);
            if(!m.find())continue;
            String prefix=value.substring(0,m.start()).replaceFirst("[ :|•–—-]+$","").trim();
            if(i==0 && prefix.isEmpty())continue;
            if(i==0 && !prefix.isEmpty())show=prefix;
            int k=m.group(1)==null?3:1;
            String tag=code(Integer.parseInt(m.group(k)),Integer.parseInt(m.group(k+1)));
            String tail=value.substring(m.end()).replaceFirst("^[ :|•–—-]+","").trim();
            if(i<=1 && !tail.isEmpty())name=tail;
            else if(i==0 && !CODE.matcher(subtitle).find())name=subtitle;
            else if(i<=1 && CODE.matcher(name).find())name="";
            if(name.equalsIgnoreCase(show))name="";
            if(i>1 && !prefix.isEmpty() && !prefix.equalsIgnoreCase(show) && !prefix.equalsIgnoreCase(name))continue;
            if(i>1 && !tail.isEmpty() && !name.isEmpty() && !tail.equalsIgnoreCase(name))continue;
            if(i==2 && !prefix.isEmpty() && name.isEmpty())name=tail;
            return new String[]{show,line(tag,name)};
        }
        Matcher id=ID.matcher(mediaId==null?"":mediaId);
        if(id.matches() && !show.isEmpty() && Policy.episode(name)==null)
            return new String[]{show,line(code(Integer.parseInt(id.group(1)),Integer.parseInt(id.group(2))),
                name.equalsIgnoreCase(show)?"":name)};
        return old;
    }
}
