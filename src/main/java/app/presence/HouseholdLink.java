package app.presence;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Stable routing for one Android user, signing identity, TV and verified Discord account.
 * Never use a URL alone as proof of the viewer. PlaybackGrant checks the local media session.
 */
final class HouseholdLink {
    final String key,label;
    private HouseholdLink(String seed){
        key=digest("manifest",seed,32);
        label="mireutv-"+digest("host",seed,16);
    }
    static HouseholdLink create(String androidId,long account){
        if(account<=0 || androidId==null || !androidId.matches("[0-9a-fA-F]{1,16}") ||
            androidId.matches("0+") || "9774d56d682e549c".equalsIgnoreCase(androidId))return null;
        return new HouseholdLink(androidId.toLowerCase(Locale.ROOT)+"/"+account);
    }
    private static String digest(String purpose,String seed,int length){
        try{
            byte[] data=MessageDigest.getInstance("SHA-256").digest(
                ("MireuTV/household/v1/"+purpose+"/"+seed).getBytes(StandardCharsets.UTF_8));
            StringBuilder result=new StringBuilder(length);
            for(int i=0;i<length/2;i++)result.append(String.format(Locale.ROOT,"%02x",data[i]&255));
            return result.toString();
        }catch(NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
    static String manifest(AddonServer receiver,String key){
        if(receiver!=null){
            java.net.InetAddress ip=receiver.bound;
            if(ip!=null && ip.isSiteLocalAddress()){
                String alias=receiver.verifiedName;
                String host=alias!=null && alias.equals(receiver.localName)?alias:ip.getHostAddress();
                return "http://"+host+":"+AddonServer.PORT+"/"+key+"/manifest.json";
            }
        }
        // Only for the TV itself if no private IPv4 interface is available.
        return AddonServer.url(key);
    }
}
