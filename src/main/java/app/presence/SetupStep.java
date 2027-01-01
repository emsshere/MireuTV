package app.presence;

enum SetupStep {
    PLAYBACK, USAGE, NOTIFICATIONS, DISCORD;
    static SetupStep next(boolean playback, boolean usage, boolean askNotifications){
        if(!playback)return PLAYBACK;
        if(!usage)return USAGE;
        return askNotifications?NOTIFICATIONS:DISCORD;
    }
}
