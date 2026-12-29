# MireuTV

Discord Rich Presence for NVIDIA SHIELD TV and compatible Android TV devices. Share what you watch in Nuvio or Stremio, including cover art, episode details, playback progress and pause status.

**[Download MireuTV.apk](https://github.com/emsshere/MireuTV/releases/latest/download/MireuTV.apk)** · [Release notes](https://github.com/emsshere/MireuTV/releases/latest) · [Discord community](https://discord.gg/YN63Vszd6J)

## Setup on SHIELD

1. Enable Developer options and **Network debugging** on your SHIELD.
2. Sideload Discord on the TV and sign in. A keyboard or the SHIELD remote app can help with sign-in.
3. Sideload MireuTV. Choose Nuvio or Stremio, then enable playback access and approve the local debugging connection if prompted.
4. Turn Network debugging off after playback access is granted.
5. Link Discord in MireuTV, select **Share on Discord**, and play something using the selected app's internal player.

Use **Stop sharing** to clear your activity. External players are ignored.

## Browsing and privacy

Enable Browsing status and grant usage access to show a general browsing message. The 🐉 Get MireuTV button links to this project while browsing. During playback, 👀 FindIt links to IMDb.

The experimental AFK helper is optional. If you want to test it, enable MireuTV remote activity under SHIELD Settings → Device Preferences → Accessibility. AFK appears after 30 seconds without detected navigation and clears when the helper detects activity. If short presses open the launcher menu, leave the helper disabled. Browsing and playback work without it.

Artwork lookups may send movie or show titles and episode details to Cinemeta, IMDb, TVmaze or MetaHub. Discord receives the public image link. The AFK helper does not read screen content or intercept remote keys.

## Build from source

See [BUILDING.md](BUILDING.md) for requirements. The Discord SDK and signing credentials are kept private.

MireuTV is an independent companion app.
