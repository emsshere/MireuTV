package app.presence;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.security.*;
import javax.crypto.*;

/** Private atomic record, with a non-exportable signing key. Never regenerate a missing key on unlock. */
final class PinStore {
    private static final String ALIAS="MireuTV.AppLock.v1";
    private final AtomicFile record;
    private final Context app;
    private final int boot;
    private static final int MAGIC=0x50494e31;
    PinStore(Context context){
        app=context.getApplicationContext();
        record=new AtomicFile(new File(app.getNoBackupFilesDir(),"app-lock-v1"));
        boot=Settings.Global.getInt(app.getContentResolver(),Settings.Global.BOOT_COUNT,-1);
    }
    boolean enabled(){
        File f=record.getBaseFile();
        return f.exists() || new File(f+".bak").exists() ||
            app.getSharedPreferences("lockGuard",0).getBoolean("required",false);
    }
    static final class State {
        byte[] salt=new byte[16],tag=new byte[32];
        int attempts,boot;
        long until;
    }
    private State load()throws IOException{
        State s=new State();
        try(DataInputStream in=new DataInputStream(record.openRead())){
            if(in.readInt()!=MAGIC)throw new IOException();
            in.readFully(s.salt);in.readFully(s.tag);
            s.attempts=in.readInt();s.boot=in.readInt();s.until=in.readLong();
            if(s.attempts<0 || s.attempts>=5 || s.until<0 || in.read()!=-1)throw new IOException();
        }
        return s;
    }
    private void save(State s)throws IOException{
        FileOutputStream stream=record.startWrite();
        try{
            DataOutputStream out=new DataOutputStream(stream);
            out.writeInt(MAGIC);out.write(s.salt);out.write(s.tag);
            out.writeInt(s.attempts);out.writeInt(s.boot);out.writeLong(s.until);
            out.flush();stream.getFD().sync();
            record.finishWrite(stream);
        }catch(IOException|RuntimeException e){record.failWrite(stream);throw e;}
        State check=load();
        if(!MessageDigest.isEqual(check.tag,s.tag) || !MessageDigest.isEqual(check.salt,s.salt)
            || s.attempts!=check.attempts || s.until!=check.until || s.boot!=check.boot)throw new IOException();
    }
    private byte[] sign(byte[] pin,byte[] salt,boolean create)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        Key key=ks.getKey(ALIAS,null);
        if(key==null && create){
            KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256,"AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN)
                .setDigests(KeyProperties.DIGEST_SHA256).setKeySize(256).build());
            key=gen.generateKey();
        }
        if(key==null || pin.length!=4)throw new GeneralSecurityException();
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(key);mac.update(salt);return mac.doFinal(pin);
    }
    private int remaining(State s)throws IOException{
        long now=SystemClock.elapsedRealtime();
        if(s.until>0 && (s.boot!=boot || s.until>now+30000)){
            s.boot=boot;s.until=now+30000;save(s);
        }
        return (int)Math.max(0,(s.until-now+999)/1000);
    }
    int delay()throws IOException{return remaining(load());}
    boolean verify(byte[] pin)throws Exception{
        State s=load();
        if(remaining(s)>0)return false;
        boolean ok=MessageDigest.isEqual(s.tag,sign(pin,s.salt,false));
        s.until=0;s.boot=boot;
        if(ok)s.attempts=0;
        else if(++s.attempts==5){s.attempts=0;s.until=SystemClock.elapsedRealtime()+30000;}
        save(s);
        return ok;
    }
    void set(byte[] pin)throws Exception{
        State s=new State();
        new SecureRandom().nextBytes(s.salt);
        s.tag=sign(pin,s.salt,!enabled());s.boot=boot;
        save(s);
        if(!app.getSharedPreferences("lockGuard",0).edit().putBoolean("required",true).commit())throw new IOException();
    }
    void disable()throws IOException{
        if(!app.getSharedPreferences("lockGuard",0).edit().putBoolean("required",false).commit())throw new IOException();
        record.delete();
        if(enabled())throw new IOException();
    }
}
