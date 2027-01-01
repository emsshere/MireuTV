package app.presence;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Temporary static page. The QR fragment is used to form the Shield manifest URL. */
final class CopyPage implements Closeable {
    private static final String HTML="<!doctype html><html lang=en><meta charset=utf-8>"
        +"<meta name=viewport content='width=device-width, initial-scale=1'><title>MireuTV</title>"
        +"<style>body{background:#101627;color:#f4f6ff;font:18px/1.5 system-ui;max-width:28em;margin:2vh auto;padding:20px}"
        +"button,textarea{width:100%;border:0;border-radius:14px;padding:14px;box-sizing:border-box;font-size:17px}"
        +"button{background:#86f1d4;color:#101627;font-weight:bold}textarea{background:#202d44;color:white}</style>"
        +"<h1>Install MireuRPC</h1><p>Keep MireuTV open on your TV. Use the same trusted home network.</p>"
        +"<p id=clock style='color:#86f1d4'></p><p id=mode role=status></p><button id=copy hidden>Copy for Nuvio Mobile</button>"
        +"<textarea aria-label='Mobile addon link' id=url readonly rows=3 hidden></textarea>"
        +"<p role=status id=msg>Missing setup key. Scan a new QR code from MireuTV.</p>"
        +"<div style='background:#202d44;padding:12px;border-radius:12px;font-size:15px'>"
        +"<strong>Home network</strong><br>TV publisher • <span id=pub>PUBLISH_STATE</span>"
        +"<br>TV lookup • <span id=dns>LOOKUP_STATE</span><br>Phone • <span id=phone>Waiting</span></div>"
        +"<button hidden id=retry>Check again</button>"
        +"<ol><li>Open Nuvio Mobile on your own profile.</li>"
        +"<li>Open Addons, paste the copied link and tap Install Addon.</li>"
        +"<li>Approve playback tracking if asked. Use the same profile on TV.</li></ol>"
        +"<p>Keep this link private. Replace only an older MireuRPC link. If the link matches, leave it installed.</p>"
        +"<details id=backup hidden><summary>Mobile install failed?</summary>"
        +"<p>Try the TV’s current IP. You may need to reinstall if its IP changes.</p>"
        +"<button id=ip>Copy IP link for Nuvio Mobile</button></details>"
        +"<details id=alt hidden><summary>Advanced • Nuvio TV web setup only</summary>"
        +"<p>This option survives TV address changes. It cannot be installed in Nuvio Mobile. "
        +"Copy below, then open Addons in Nuvio on TV, scan its web setup QR, paste in the browser, save and approve on TV.</p>"
        +"<button id=tv>Copy for TV web setup only</button>"
        +"<textarea aria-label='TV web setup only' id=local readonly rows=3 hidden></textarea><p id=tvmsg></p></details>"
        +"<script>const key=location.hash.slice(1),el=id=>document.getElementById(id),u=el('url'),b=el('copy'),msg=el('msg');"
        +"if(/^[a-f0-9]{8,32}$/.test(key)){history.replaceState(null,'',location.pathname);"
        +"const expires=Date.now()+REMAINING_MS;"
        +"u.value='http://'+location.hostname+':"+AddonServer.PORT+"/'+key+'/manifest.json';"
        +"const fallback=u.value,alias='TV_ALIAS',mode=el('mode');el('alt').hidden=false;"
        +"function copy(field,status,hint){field.hidden=false;field.focus();field.select();field.setSelectionRange(0,field.value.length);let ok=false;"
        +"try{ok=document.execCommand('copy')}catch(e){}status.textContent=ok?hint:'Press and hold the selected link to copy it.';}"
        +"function check(){const left=Math.max(0,Math.ceil((expires-Date.now())/1000));"
        +"el('clock').textContent=left?'Time left '+Math.floor(left/60)+':'+String(left%60).padStart(2,'0'):'Setup expired';"
        +"if(left)return true;b.disabled=true;el('retry').disabled=true;el('ip').disabled=true;u.hidden=true;msg.textContent='Select Refresh QR code on the TV and scan again.';return false;}"
        +"const retry=el('retry');let round=0,locked=false;"
        +"b.hidden=u.hidden=false;u.onfocus=()=>{locked=true;};"
        +"mode.textContent='Checking the TV name. Wait for the result to avoid relying on an IP address.';msg.textContent='Paste the link into Nuvio Mobile → Addons.';"
        +"function readTV(){return fetch(location.pathname+'/status',{cache:'no-store',credentials:'omit',redirect:'error'}).then(r=>r.json()).then(s=>{"
        +"el('pub').textContent=s.publisher;el('dns').textContent=s.lookup;return s.ready===true;});}"
        +"function run(tvOK){const id=++round;let done=false;retry.hidden=true;"
        +"el('phone').textContent='Checking';"
        +"function finish(phoneOK,reason){if(done||round!==id||!check())return;done=true;el('phone').textContent=reason;"
        +"if(tvOK&&phoneOK){if(!locked){u.value=fallback.replace(location.hostname,alias);mode.textContent='Local name verified. Use this link on the same home network.';el('backup').hidden=false;}"
        +"else if(u.value===fallback)mode.textContent='Current IP selected. Local name also passed. Scan again to use it.';}"
        +"else{mode.textContent=phoneOK&&!tvOK?'Phone connected. TV lookup failed. Use the IP link below.':'Using the current TV address.';"
        +"mode.textContent+=' If the TV IP changes, replace the addon link.';retry.hidden=false;}"
        +"}"
        +"if(!alias||!window.fetch){finish(false,'Check unavailable');return;}"
        +"let phoneOK=false,reason='Timed out',inFlight=false;"
        +"function probe(){if(inFlight||phoneOK||done||id!==round)return;inFlight=true;"
        +"fetch('http://'+alias+':'+location.port+'/reach',{credentials:'omit',redirect:'error',referrerPolicy:'no-referrer'})"
        +".then(r=>r.ok?r.text():Promise.reject('http')).then(proof=>{phoneOK=proof==='TV_PROOF';"
        +"reason=phoneOK?'Passed':'Wrong response';}).catch(e=>{reason=e==='http'?'Request rejected':'Name or connection failed';})"
        +".then(()=>{inFlight=false;if(done||id!==round)return;el('phone').textContent=reason;if(tvOK)finish(phoneOK,reason);});}"
        +"function poll(){if(done||id!==round||!check())return;readTV().then(ok=>{if(done||id!==round)return;"
        +"tvOK=ok;if(ok&&phoneOK)finish(true,reason);else{probe();if(!ok)setTimeout(poll,800);}}).catch(()=>finish(false,reason));}"
        +"setTimeout(()=>finish(phoneOK,reason),5500);probe();if(!tvOK)setTimeout(poll,650);}"
        +"check();setInterval(check,1000);run(TV_READY);"
        +"retry.onclick=()=>{if(!check()||!window.fetch)return;retry.disabled=true;"
        +"readTV().then(ok=>{retry.disabled=false;run(ok);}).catch(()=>{retry.disabled=false;"
        +"msg.textContent='Select Refresh QR code on the TV and scan again.';});};"
        +"el('ip').onclick=()=>{if(check()){locked=true;u.value=fallback;mode.textContent='Using current IP • reinstall if the TV address changes.';"
        +"copy(u,msg,'IP link copied for Nuvio Mobile.');}};"
        +"b.onclick=()=>{if(check()){locked=true;copy(u,msg,'Copied. Paste into Nuvio Mobile → Addons.');}};"
        +"el('tv').onclick=()=>{const t=el('local');t.value='"+AddonServer.url("KEY")+"'.replace('KEY',key);"
        +"copy(t,el('tvmsg'),'Copied for TV web setup only.');};}"
        +"</script></html>";
    private final String path="/copykey/"+UUID.randomUUID().toString().replace("-","");
    private volatile ServerSocket listener;
    private volatile boolean closed;
    private String host;
    private final String proof=UUID.randomUUID().toString();
    private AddonServer receiver;
    String open(InetAddress address,String key,AddonServer receiver)throws IOException{
        if(!(address instanceof Inet4Address) || !(address.isSiteLocalAddress() || address.isLoopbackAddress())
            || !address.equals(receiver.bound) || !receiver.acceptsPhone() || AddonServer.PROBE.equals(key)
            || !key.matches("[0-9a-f]{8,32}"))throw new IOException();
        ServerSocket s=new ServerSocket();
        listener=s;
        try{
            if(closed)throw new IOException();
            s.bind(new InetSocketAddress(address,0),4);
            this.receiver=receiver;
            host=address.getHostAddress()+":"+s.getLocalPort();
            return "http://"+host+path+"#"+key;
        }catch(IOException|RuntimeException e){close();throw e;}
    }
    void serve(long millis){
        long until=System.nanoTime()+millis*1000000L;
        try{
            while(!closed && System.nanoTime()<until){
                if(!receiver.acceptsPhone() || !listener.getInetAddress().equals(receiver.bound))return;
                listener.setSoTimeout((int)Math.min(1000,Math.max(1,(until-System.nanoTime())/1000000L)));
                try(Socket client=listener.accept()){
                    client.setSoTimeout(1200);
                    if(!client.getInetAddress().isSiteLocalAddress() && !client.getInetAddress().isLoopbackAddress())continue;
                    try{reply(client,until);}catch(IOException ignored){}
                }catch(SocketTimeoutException ignored){}
            }
        }catch(IOException ignored){}finally{close();}
    }
    private void reply(Socket client,long until)throws IOException{
        InputStream input=new BufferedInputStream(client.getInputStream());
        StringBuilder head=new StringBuilder();
        long limit=Math.min(until,System.nanoTime()+2000000000L);
        while(true){
            int c=input.read();
            if(c<0 || closed || head.length()>=8192 || System.nanoTime()>=limit)return;
            head.append((char)c);
            int n=head.length();
            if(c==10 && n>=4 && head.substring(n-4).equals("\r\n\r\n"))break;
        }
        String[] lines=head.toString().split("\r\n");
        String alias=receiver.localName;
        if(alias==null || !alias.matches("mireutv-[a-f0-9]{16}[.]local"))alias="";
        String target=alias.isEmpty()?"":alias+":"+client.getLocalPort();
        boolean probe=!alias.isEmpty() && lines[0].equals("GET /reach HTTP/1.1");
        boolean status=lines[0].equals("GET "+path+"/status HTTP/1.1");
        boolean valid=probe || status || lines[0].equals("GET "+path+" HTTP/1.1");
        int hosts=0,origins=0;
        for(String line:lines){
            if(line.regionMatches(true,0,"Host:",0,5)){
                hosts++;valid&=line.substring(5).trim().equalsIgnoreCase(probe?target:host);
            }
            if(line.regionMatches(true,0,"Origin:",0,7)){
                origins++;valid&=line.substring(7).trim().equals("http://"+host);
            }
        }
        valid&=hosts==1 && (!probe || origins==1) && receiver.acceptsPhone() && client.getLocalAddress().equals(receiver.bound);
        // Only this temporary page can read the proof. Neither the QR path nor the addon key
        // is sent to the candidate hostname during the browser's check.
        String pub=receiver.publisherState,lookup=receiver.resolverState;
        String ready=Boolean.toString(!alias.isEmpty() && alias.equals(receiver.verifiedName));
        String info="{\"publisher\":\""+pub+"\",\"lookup\":\""+lookup+"\",\"ready\":"+ready+"}";
        String result=!valid?"":status?info:probe?proof:HTML.replace("REMAINING_MS",Long.toString(receiver.remainingMillis()))
            .replace("TV_READY",ready).replace("PUBLISH_STATE",pub).replace("LOOKUP_STATE",lookup)
            .replace("TV_ALIAS",alias).replace("TV_PROOF",proof);
        byte[] body=result.getBytes(StandardCharsets.UTF_8);
        if(closed || System.nanoTime()>=until)return;
        String connect=target.isEmpty()?"'self'":"'self' http://"+target;
        OutputStream out=client.getOutputStream();
        out.write(("HTTP/1.1 "+(valid?"200 OK":"404 Not Found")+"\r\nContent-Type: "+(probe?"text/plain":status?"application/json":"text/html")+"; charset=utf-8\r\n"
            +(valid && probe?"Access-Control-Allow-Origin: http://"+host+"\r\n":"")
            +"Referrer-Policy: no-referrer\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\n"
            +"Content-Security-Policy: default-src 'none'; connect-src "+connect+"; script-src 'unsafe-inline'; style-src 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'\r\n"
            +"Connection: close\r\nContent-Length: "+body.length+"\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);out.flush();
    }
    public void close(){
        closed=true;
        ServerSocket s=listener;
        if(s!=null)try{s.close();}catch(IOException ignored){}
    }
}
