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

<p align="center">
  <img src="docs/showcase/downloader-code.svg" width="18" height="18" alt="" align="absmiddle">
  Open <strong>Downloader</strong> on your TV and enter <strong><code>8539913</code></strong> to download MireuTV.
</p>

## MireuTV 0.7.10-tv.1 • Build 51

**Still in beta** — Household Mode and automatic TV name detection are still being tested. Bugs may occur, especially when switching apps or profiles.

## How to update

- **On 0.7.9-tv.1** open **Settings → System → Check for updates**. Select **Update** and approve the Android installer.
- **On Beta 50** install this release’s **MireuTV.apk** over your current app once. The older beta cannot detect this update. Keep your app data and your existing addon.
- **From build 51** automatic checks follow regular releases. Use **Settings → System → Check for beta updates** to look for test builds separately.

## What's new

- **Auto Detect** on the **Apps** screen lets MireuTV switch between Nuvio and Stremio. Leave it off to choose one app yourself.
- **Household Mode** lets you share playback from chosen Nuvio profiles on a shared TV. Open **Apps → Nuvio** and select the **house icon** at the top right of Activity.
- **App Lock** under **Settings → Security** protects MireuTV with a four-digit PIN. Sharing continues while locked.
- **Settings → Browsing** lets you choose a browsing message. Nuvio browsing stays private when Household Mode is on. The old AFK accessibility helper has been removed.

## Set up Household Mode

1. Choose **On • Set up my addon**. Leave MireuTV open and scan the QR code on your phone using the same trusted home network. The code lasts 10 minutes. Select **Refresh QR code** if it expires.
2. Tap **Copy for Nuvio Mobile**. In Nuvio Mobile, select your own profile on the same account, open **Addons**, paste the link and tap **Install Addon**. Approve playback tracking if prompted.
3. Check that MireuRPC appears on that profile on the TV. Turn off primary addon sharing on profiles you want to keep private. Keep the QR code and addon link private.
4. Sign in to Discord in MireuTV and turn on **Share on Discord**. Test a movie on your profile and check that another profile stays private.

**Household Mode is off by default.** With it off, playback on any Nuvio profile can appear on Discord while sharing. This setting only applies to Nuvio.

## Known issues

- You can copy the link while the network check runs. If the TV cannot find its local name, the page uses the TV's current IP. If that address changes, replace the old MireuRPC addon with a freshly scanned link.
- Local name support is experimental. If installation fails, try **Mobile install failed? → Copy IP link for Nuvio Mobile** when available.

Please report issues with your TV model, Android version and the three network check results. Hide your QR code and private link in screenshots.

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

These screenshots show an earlier release. Some menus have moved.

Choose a player with your remote. MireuTV follows that app’s built-in player while you watch. Open **Activity** to preview your card or select **Stop sharing** to clear it.

![MireuTV Apps screen with Nuvio selected and Stremio available](docs/showcase/apps.png)

<details>
<summary><strong>See the Activity preview and browsing settings</strong></summary>

<p align="center">
  <img src="docs/showcase/activity.png" width="48%" alt="Local Activity preview waiting for playback in Nuvio">
  <img src="docs/showcase/settings.png" width="48%" alt="Browsing settings in an earlier version">
</p>

</details>

## Set up on SHIELD

1. **Prepare the TV.** Enable Developer options and turn on **Network debugging**. Sideload [This Discord](https://www.apkmirror.com/apk/discord/discord-chat-for-gamers/) through [termux](https://play.google.com/store/apps/details?id=com.termux) and sign in on the TV. A keyboard or the [SHIELD remote app](https://www.apkmirror.com/apk/nvidia/nvidia-shield-tv-2/) can help. [Guide to sideload apkm onto your shield](https://github.com/emsshere/MireuTV/blob/main/docs/SideloadHelp)
2. **Install MireuTV.apk** using code `8539913` in **Downloader** or download the APK from [GitHub Releases](https://github.com/emsshere/MireuTV/releases). Open MireuTV and choose Nuvio or Stremio.
3. **Enable playback access.** Approve the local debugging request once. When Account shows **Playback ready**, turn Network debugging off.
4. **Link Discord.** Approve the connection and check the account. On a shared TV, set up Household Mode before selecting **Share on Discord**. Start a movie or episode in the selected app’s internal player. External players are ignored.

<details>
<summary><strong>Check playback access</strong></summary>

<p align="center"><img src="docs/showcase/access.png" width="680" alt="Account screen showing Playback ready and Check playback access"></p>

Android grants broad notification access. MireuTV checks media sessions for your selected player and ignores notification text.

</details>

## Updates

Open **Settings → System** and select **Check for updates** for regular releases. **Check for beta updates** looks for a newer prerelease once. Android asks before installing an update.

## Browsing and privacy

Turn on **Browsing status** and grant usage access to show a general message while you choose something. The **🐉 Get MireuTV** button links to this project until playback starts.

For Household Mode, MireuTV runs a local receiver for Nuvio playback events. During setup, your phone can request the addon manifest. The addon link contains a private key. Nuvio may sync that link to other devices on your account. Avoid posting or sharing it.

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
