package app.presence;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.*;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.IOException;
import java.net.*;

final class PhoneCopy {
    static InetAddress address(Context context)throws IOException{
        ConnectivityManager manager=context.getSystemService(ConnectivityManager.class);
        Network net=manager.getActiveNetwork();
        NetworkCapabilities caps=manager.getNetworkCapabilities(net);
        LinkProperties links=manager.getLinkProperties(net);
        if(caps!=null && links!=null && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
            && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))){
            for(LinkAddress link:links.getLinkAddresses()){
                InetAddress a=link.getAddress();
                if(a instanceof Inet4Address && a.isSiteLocalAddress())return a;
            }
        }
        throw new IOException();
    }
    static Bitmap qr(String link)throws com.google.zxing.WriterException{
        BitMatrix m=new QRCodeWriter().encode(link,BarcodeFormat.QR_CODE,480,480);
        int[] pixels=new int[480*480];
        for(int y=0;y<480;y++)for(int x=0;x<480;x++)pixels[y*480+x]=m.get(x,y)?0xff000000:0xffffffff;
        return Bitmap.createBitmap(pixels,480,480,Bitmap.Config.ARGB_8888);
    }
}
