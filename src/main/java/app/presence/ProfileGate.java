package app.presence;

/** Legacy restrictions remain private until the user chooses a mode. */
final class ProfileGate {
    static final int ALL=0, ADDON=-37, UNSET=-38;
    static boolean allowed(int owner,int slot){
        // Only Stremio is exempt from a Nuvio restriction, including in Auto Detect.
        return owner==Policy.STREMIO || (owner==Policy.NUVIO && slot==ALL);
    }
}
