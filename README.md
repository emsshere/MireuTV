# MireuTV

Share what you’re watching on NVIDIA SHIELD TV as Discord Rich Presence. Choose Nuvio or Stremio with the remote. MireuTV follows playback, pauses and progress using the selected app’s media session.

**[Download MireuTV.apk](https://github.com/emsshere/MireuTV/releases/latest/download/MireuTV.apk)** · [Release notes and checksums](https://github.com/emsshere/MireuTV/releases/latest)

## Set up on SHIELD

1. Sideload MireuTV and sign in to Discord on the TV. A keyboard or the SHIELD remote app can help with sign-in.
2. Open MireuTV, choose a player, enable playback access and link Discord.
3. Select **Share on Discord** and play a movie or episode in the selected app’s internal player.

Use **Stop sharing** to clear your activity. Switching players stops sharing until you start it again.

## What gets shared

Episode subtitles, artwork and browsing are optional. Artwork may send titles to Cinemeta or IMDb, show names and episode numbers to TVmaze, or use a public IMDb ID with MetaHub. Discord receives the public image link. Browsing uses Android usage access. Available details depend on the player.

## Build

See [BUILDING.md](BUILDING.md) for the local preview and Discord build requirements. The Discord SDK and signing material are excluded from this repository.

MireuTV is an independent companion app for Android TV.
