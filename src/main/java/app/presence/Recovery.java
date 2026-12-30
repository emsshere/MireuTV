package app.presence;

final class Recovery {
    static long delay(int failures){
        return Math.min(300000L,3000L << Math.min(7,Math.max(0,failures)));
    }
}
