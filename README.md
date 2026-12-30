<p align="center">
  <img src="docs/showcase/mireu.png" width="160" alt="Mireu golden dragon">
</p>

<h1 align="center">MireuTV</h1>

<p align="center"><strong>Your TV. Your Discord presence.</strong></p>

<p align="center">
  Share what you watch in <strong>Nuvio</strong> and <strong>Stremio</strong> straight from your NVIDIA SHIELD TV.<br>
  No PC required.
</p>

<p align="center">
  <img alt="Android TV 9+" src="https://img.shields.io/badge/Android_TV-9%2B-238857">
  <img alt="NVIDIA SHIELD" src="https://img.shields.io/badge/NVIDIA-SHIELD-538300">
  <img alt="Discord Rich Presence" src="https://img.shields.io/badge/Discord-Rich_Presence-5865F2">
</p>

<p align="center">
  <strong><a href="https://github.com/emsshere/MireuTV/releases/latest/download/MireuTV.apk">Download latest APK</a></strong> ·
  <a href="#set-up-on-shield">Setup guide</a> ·
  <a href="https://discord.gg/YN63Vszd6J">Join our Discord</a>
</p>

## What your friends see

Press play on your TV and your Discord profile shows the cover, title and playback progress. Friends can tap **👀 FindIt** to look up the movie or series on IMDb.

<p align="center">
  <img src="docs/showcase/playing.png" width="520" alt="Midori Days on Discord, season 1 episode 5, The Power of Love, at 15:11 of 23:40">
</p>

**Movies** show the release year and up to three genres when available. **Series** show the season, episode number and episode title. Pause a movie and the genres give way to the exact pause position.

<p align="center">
  <img src="docs/showcase/browsing.png" width="48%" alt="Browsing Nuvio with the message Finding something to watch">
  <img src="docs/showcase/paused.png" width="48%" alt="Midori Days paused at 15:09 with the season and episode still visible">
</p>

## On your TV

Choose a player with your remote. MireuTV follows that app’s built-in player while you watch. Open **Activity** to preview your card or select **Stop sharing** to clear it.

![MireuTV Apps screen with Nuvio selected and Stremio available](docs/showcase/apps.png)

<details>
<summary><strong>See the Activity preview and browsing settings</strong></summary>

<p align="center">
  <img src="docs/showcase/activity.png" width="48%" alt="Local Activity preview waiting for playback in Nuvio">
  <img src="docs/showcase/settings.png" width="48%" alt="Settings for browsing status, usage access and the optional AFK helper">
</p>

</details>

## Set up on SHIELD

1. **Prepare the TV.** Enable Developer options and turn on **Network debugging**. Sideload [This Discord](https://www.apkmirror.com/apk/discord/discord-chat-for-gamers/) through [termux](https://play.google.com/store/apps/details?id=com.termux) and sign in on the TV. A keyboard or the [SHIELD remote app](https://www.apkmirror.com/apk/nvidia/nvidia-shield-tv-2/) can help. [Guide to sideload apkm onto your shield](https://github.com/emsshere/MireuTV/blob/main/docs/SideloadHelp)
2. **Install [MireuTV.apk](https://github.com/emsshere/MireuTV/releases/latest/download/MireuTV.apk).** Open MireuTV and choose Nuvio or Stremio.
3. **Enable playback access.** Approve the local debugging request once. When Account shows **Playback ready**, turn Network debugging off.
4. **Link Discord.** Approve the connection, check the account and select **Share on Discord**. Start a movie or episode in the selected app’s internal player. External players are ignored.

<details>
<summary><strong>Check playback access</strong></summary>

<p align="center"><img src="docs/showcase/access.png" width="680" alt="Account screen showing Playback ready and Check playback access"></p>

Android grants broad notification access. MireuTV checks media sessions for your selected player and ignores notification text.

</details>

## Updates

**Already on an older version?** Install [MireuTV.apk](https://github.com/emsshere/MireuTV/releases/latest/download/MireuTV.apk) over your existing app once to get the updater.

Starting with 0.7.9-tv.1, MireuTV checks GitHub for stable releases when you open it and periodically in the background. Choose **Info** for release notes, **Update** to download, or **Later** to hide that version. You can always check again under **Settings → System → Check for updates**.

If Android asks, allow installs from MireuTV and press Back. MireuTV checks the APK checksum, package, version and signing certificate before Android asks you to confirm installation. Reopen MireuTV after updating.

## Browsing and privacy

Turn on **Browsing status** and grant usage access to show a general message while you choose something. The **🐉 Get MireuTV** button links to this project until playback starts.

<details>
<summary><strong>Optional AFK detection</strong></summary>

To try the experimental helper, open **SHIELD Settings → Device Preferences → Accessibility → MireuTV remote activity**. After 30 seconds without detected navigation, your browsing status changes to AFK. The next detected interaction clears it.

The helper does not read screen content or intercept remote keys. If a short press opens the launcher menu, disable the helper. Browsing and playback work without it.

</details>

<details>
<summary><strong>Artwork and metadata</strong></summary>

MireuTV may send titles, movie IDs and episode details to Cinemeta, IMDb, TVmaze or MetaHub for posters and metadata. Discord receives the public artwork link.

</details>

---

<p align="center">
  <a href="https://github.com/emsshere/MireuTV/releases">Release notes</a> ·
  <a href="BUILDING.md">Build from source</a> ·
  <a href="https://github.com/emsshere/Mireu">Mireu for Android phones</a>
</p>
