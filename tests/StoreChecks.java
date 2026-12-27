package app.presence;
import javax.crypto.*;
import java.util.Arrays;
class StoreChecks {
 public static void main(String[] args) throws Exception {
    SecretKey k=KeyGenerator.getInstance("AES").generateKey();
    byte[] token="sample".getBytes();
    byte[] data=SessionStore.seal(k,123,456,token);
    SessionStore.Grant g=SessionStore.open(k,123,data);
    assert g.id==456 && Arrays.equals(g.token,token);
    assert !Arrays.equals(data,SessionStore.seal(k,123,456,token));
    for(int i=0;i<data.length;i++){
      byte[] bad=data.clone();bad[i]^=1;
      try{SessionStore.open(k,123,bad);throw new AssertionError();}
      catch(AEADBadTagException expected){}
    }
    try{SessionStore.open(k,124,data);throw new AssertionError();}
    catch(AEADBadTagException expected){}
    System.out.println("Storage checks passed");
 }
}
