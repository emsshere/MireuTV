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

## MireuTV 0.7.11-tv.1 • Build 58

- Sign in to Discord with a QR code or enter the TV code at discord.com/activate. You can still open Discord directly on the TV.
- Setup walks you through playback, usage and notification permissions before sign-in. On SHIELD, turn off Network debugging after playback access is granted.
- Browsing status now stays on while sharing. Household Mode keeps Nuvio browsing private.
- Share on Discord starts without a Household Mode prompt. With Household Mode off, any Nuvio profile can appear on Discord. Existing choices are preserved.
- Select the house icon on Nuvio Activity to limit sharing to profiles with MireuRPC. The new tip appears on your first visit and when you focus the icon.
- Install the addon by QR code or with the link on your TV. The new link can be restored after reinstalling on the same TV with the same Discord account. Older links can be upgraded from Household Mode.
- Fixed the narrow tooltip that hid the Household Mode instructions.

## How to update

Open **Settings → System → Check for updates**. Choose **Info** for the release notes or **Update** to start installation. If you're on a test build such as 0.7.11-tv.beta6 and no update appears, install the signed **MireuTV.apk** from [Releases](https://github.com/emsshere/MireuTV/releases) over your existing app. Keep your app data.

## Set up Household Mode

1. After linking Discord, open **Apps → Nuvio** and select the **Household Mode** icon before sharing. Choose **On • Set up my addon**.
2. Keep the setup screen open. Scan the QR code on the same home network or enter the displayed link in Nuvio. The QR code lasts 10 minutes. Select **Refresh QR code** if it expires.
3. On your own Nuvio profile, open **Addons**, paste the link, install MireuRPC and approve playback tracking if asked. Turn off primary addon sharing on profiles you want to keep private.
4. Check that the addon appears on the TV. Select **Share on Discord** and test playback on your profile and a private profile.

If you upgrade a legacy link, replace only the old MireuRPC entry. After reinstalling MireuTV, sign in with the same Discord account on the same Android TV user and enable Household Mode again. A link using a numeric IP may still need replacing if the TV address changes. Keep your QR code and link private.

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

1. **Install MireuTV.apk** using code `8539913` in **Downloader** or download the APK from [GitHub Releases](https://github.com/emsshere/MireuTV/releases).
2. **Enable playback access.** If prompted on SHIELD, enable Network debugging under Developer options. Approve the local connection once, then switch debugging off after setup. Follow the prompts for usage access and notifications.
3. **Link Discord.** Scan the QR code, enter the TV code at [discord.com/activate](https://discord.com/activate), or open Discord if it's installed on your TV.
4. **Choose what to share.** Select Nuvio or Stremio. On a shared TV, set up Household Mode for Nuvio before selecting **Share on Discord**. Use the app's internal player. External players are ignored.

<details>
<summary><strong>Check playback access</strong></summary>

<p align="center"><img src="docs/showcase/access.png" width="680" alt="Account screen showing Playback ready and Check playback access"></p>

Android grants broad notification access. MireuTV checks media sessions for your selected player and ignores notification text.

</details>

## Updates

Open **Settings → System** and select **Check for updates** for regular releases. **Check for beta updates** looks for a newer prerelease once. Android asks before installing an update.

## Browsing and privacy

While sharing is enabled, MireuTV uses usage access to show a browsing message for the selected apps. Nuvio browsing stays private in Household Mode. The **🐉 Get MireuTV** button links to this project until playback starts.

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
