# MireuTV

Share what you’re watching on NVIDIA SHIELD TV as Discord Rich Presence. Choose Nuvio or Stremio with the remote. MireuTV follows playback, pauses and progress using the selected app’s media session.

**[Download MireuTV.apk](https://github.com/emsshere/MireuTV/releases/latest/download/MireuTV.apk)** · [Release notes and checksums](https://github.com/emsshere/MireuTV/releases/latest)

## Required SHIELD setup

> [!IMPORTANT]
> Before setting up MireuTV, enable Developer options and Network debugging on the NVIDIA SHIELD, and sideload the Discord Android app onto the SHIELD itself. Sign in to Discord on the TV.

1. Open **Settings → Device Preferences → About** and press **Build** seven times to unlock Developer options.
2. Go back to Device Preferences → **Developer options** and turn on **Network debugging**.
3. Sideload the Discord Android APK from a trusted source onto the SHIELD and sign in. A keyboard/mouse or the SHIELD TV remote app can help with the mobile Discord interface. I personally used shield TV the app myself and it worked.
4. Sideload MireuTV, open it and approve the debugging connection when prompted. Enable playback access and link Discord.
5. Choose Nuvio or Stremio, select **Share on Discord**, and start playing a movie or episode.

Network debugging is needed for ADB installation and MireuTV's playback-access setup. Approve only your own trusted debugging connection. Once playback access is granted and setup is finished, you can turn Network debugging off again.

Use **Stop sharing** to clear your activity. Switching players stops sharing until you start it again.

## What gets shared

Episode subtitles, artwork and browsing are optional. Artwork may send titles to Cinemeta or IMDb, show names and episode numbers to TVmaze, or use a public IMDb ID with MetaHub. Discord receives the public image link. Browsing uses Android usage access. Available details depend on the player.

## Build

See [BUILDING.md](BUILDING.md) for the local preview and Discord build requirements. The Discord SDK and signing material are excluded from this repository.

MireuTV is an independent companion app for Android TV.
