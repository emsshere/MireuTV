package app.presence;

import android.content.Context;
import android.content.SharedPreferences;

final class NuvioProfiles {
    static SharedPreferences prefs(Context context){
        return context.getSharedPreferences("nuvioSharing",Context.MODE_PRIVATE);
    }
    static int slot(Context context){
        // Only a missing preference defaults to sharing all profiles.
        return prefs(context).getInt("slot",ProfileGate.ALL);
    }
    static void discardDirectory(Context context){
        // Keep the previous restriction and addon key, even for obsolete numeric slots.
        prefs(context).edit().remove("householdAnswered").remove("directory").remove("selected").remove("display").apply();
    }
}
