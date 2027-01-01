package app.presence;
public final class SetupChecks {
    public static void main(String[] args) {
        for(int bits=0;bits<8;bits++){
            boolean playback=(bits&1)!=0,usage=(bits&2)!=0,notifications=(bits&4)!=0;
            SetupStep result=SetupStep.next(playback,usage,notifications);
            assert (result==SetupStep.PLAYBACK)==!playback;
            assert (result==SetupStep.USAGE)==(playback && !usage);
            assert (result==SetupStep.NOTIFICATIONS)==(playback && usage && notifications);
            assert (result==SetupStep.DISCORD)==(playback && usage && !notifications);
        }
        System.out.println("All setup order checks passed");
    }
}
