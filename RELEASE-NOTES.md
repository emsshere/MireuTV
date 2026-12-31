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
