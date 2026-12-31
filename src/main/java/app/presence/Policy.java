package app.presence;
import java.nio.charset.StandardCharsets;

final class Policy {
    static final int UNKNOWN=-2, OTHER=-1, NUVIO=0, STREMIO=1, AUTO=2;
    static volatile int mode=NUVIO, owner=NUVIO;
    static boolean switchForCard(int player){return mode!=AUTO && mode!=player;}
    static int player(String pkg){
        if("com.stremio.one".equals(pkg))return STREMIO;
        if("com.nuvio.app".equals(pkg) || "com.nuvio.tv".equals(pkg))return NUVIO;
        return OTHER;
    }
    static String label(int player){
        return player==AUTO?"Auto Detect":player==STREMIO?"Stremio":"Nuvio";
    }
    static String source(){return owner<0?"Nuvio or Stremio":label(owner);}
    static boolean allowed(String pkg){
        int id=player(pkg);
        return id>=0 && (mode==AUTO || mode==id);
    }
    // With no foreground evidence only live playback can acquire ownership.
    // A paused or buffering session can retain it, never steal it.
    static int rank(int id,int front,boolean playing,boolean paused,boolean buffering){
        if(id<0 || (front!=UNKNOWN && front!=id))return 0;
        if(playing)return 4+(id==owner?1:0);
        if(front!=id && id!=owner)return 0;
        return paused?2:buffering?1:0;
    }
    static String clean(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\p{Cntrl}", " ").trim();
        if (s.matches("(?i).*(://|magnet:|www\\.|/storage/|token=|signature=).*")) return "";
        StringBuilder out = new StringBuilder();
        int bytes = 0;
        for(int i=0; i<s.length();) {
            int cp = s.codePointAt(i);
            String c = new String(Character.toChars(cp));
            bytes += c.getBytes(StandardCharsets.UTF_8).length;
            if(bytes > 125) break;
            out.append(c);
            i += Character.charCount(cp);
        }
        return out.toString().trim();
    }
    static int[] episode(String text){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile(
            "(?iu)^(?:[SMT]|Сезон|第) *([0-9]{1,4}) *(?:[EBT]|еп[.]?|季 *第) *([0-9]{1,5})(?![0-9])").matcher(text);
        if(!m.find()) return null;
        return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2))};
    }
    static String movieBase(String s){
        return s.trim().replaceFirst("\\s+\\((?:19|20)[0-9]{2}\\)$","").trim();
    }
    static String movieYear(String s){
        s=s.trim();
        if(s.matches("\\(?(19|20)[0-9]{2}\\)?")) return s.replace("(","").replace(")","");
        return movieBase(s).equals(s)?"":s.substring(s.length()-5,s.length()-1);
    }
    static String[] stream(String title,String sub){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile(
            "(?iu)^(.+?)\\s*(?:[-–—•|:]\\s*|\\s+)(S[0-9]{1,4} *E[0-9]{1,5}\\b.*)$").matcher(title);
        if(m.matches()) return new String[]{m.group(1).trim(),m.group(2)};
        if(episode(sub)==null && sub.matches("(?i)[0-9]{1,4}x[0-9]{1,5}\\b.*"))
            sub="S"+sub.replaceFirst("(?i)x","E");
        return new String[]{title,sub};
    }
    static String filmKey(String text){
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFKC)
            .replaceAll("[\\p{Cf}’‘ʼ'`´]","").replaceAll("[\\p{Z}\\s]+"," ").trim();
    }
    static boolean videoRelease(String type,String label){
        return "movie".equalsIgnoreCase(type) || "video".equalsIgnoreCase(type)
            || "tvMovie".equalsIgnoreCase(type) || "feature".equalsIgnoreCase(label)
            || "video".equalsIgnoreCase(label) || "TV movie".equalsIgnoreCase(label);
    }
    static boolean movie(String name,String sub){
        return sub.isEmpty() || (episode(sub)==null &&
            (filmKey(movieBase(name)).equalsIgnoreCase(filmKey(movieBase(sub))) || sub.matches("\\(?(19|20)[0-9]{2}\\)?")));
    }
    static String cardDetail(boolean paused,String title,String value){
        if(value.trim().isEmpty() || filmKey(title).equalsIgnoreCase(filmKey(value)))
            return paused?"Paused":"Playing on "+source();
        return detail(paused,value);
    }
    static String detail(boolean paused,String subtitle){
        return paused?clean(subtitle.isEmpty()?"Paused":"Paused • "+subtitle):subtitle;
    }
    static long[] times(boolean paused,long nowMs,long position,long duration,float speed){
        if(paused) return new long[]{0,0};
        double divisor=1000.0*speed;
        return new long[]{nowMs/1000-(long)(position/divisor),
            duration>0?nowMs/1000+(long)Math.ceil(Math.max(0,duration-position)/divisor):0};
    }
    static boolean changed(String key, String previous, long start, long last, long now, long sent) {
        return !key.equals(previous) || Math.abs(start-last)>4 || now-sent>=60000;
    }
}
