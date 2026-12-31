package app.presence;
class ProfileChecks {
    public static void main(String[] args){
        for(int mode:new int[]{Policy.NUVIO,Policy.AUTO}){
            Policy.mode=mode;
            for(int slot:new int[]{-1,1,2,3,4,5,6,12,100}){
                assert !ProfileGate.allowed(Policy.NUVIO,slot);
                assert !ProfileGate.allowed(Policy.UNKNOWN,slot);
                assert ProfileGate.allowed(Policy.STREMIO,slot);
            }
            assert ProfileGate.allowed(Policy.NUVIO,0);
            assert ProfileGate.allowed(Policy.STREMIO,0);
            assert !ProfileGate.allowed(Policy.OTHER,0);
        }
        for(int tile:new int[]{Policy.NUVIO,Policy.STREMIO}){
            Policy.mode=Policy.AUTO;
            assert !Policy.switchForCard(tile);
            assert Policy.mode==Policy.AUTO;
            Policy.mode=tile;
            assert !Policy.switchForCard(tile);
            assert Policy.switchForCard(tile==Policy.NUVIO?Policy.STREMIO:Policy.NUVIO);
        }
        System.out.println("Profile privacy and app card checks passed");
    }
}
