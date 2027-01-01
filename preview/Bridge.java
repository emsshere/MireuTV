package app.presence;
class Bridge {
    static final boolean available=false, ready=false,busy=false;
    static boolean saved=false;
    static boolean recover(){return false;}
    static String note(){return "";}
    static void close(){}
    static void cancelRetry(){}
    static void resumeConnection(){}
    static String account="";
    static String code=""; static boolean pairing; static void phone(){} static void connect(){}
    static void disconnect(){} 
    static void init(android.app.Activity activity){}
    static void clear(){}
    static void send(String title,String sub,String image,String link,long start,long end){}
}
