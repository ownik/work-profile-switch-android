![GitHub Release](https://img.shields.io/github/v/release/ownik/work-profile-switch-android)

# Work Profile Switch

<p align="center">
  <img height="460" src="screenshots/main-screen.png">
  <img height="460" src="screenshots/routines.png">
</p>

Lets you turn the **work profile** on/off from a shortcut — so **Samsung Modes
and Routines** can do it automatically on a schedule.

Samsung has a Quick Settings toggle for the work profile, but it can't
be picked as a Routine action. This app just exposes the toggle as two app
shortcuts (`Enable profile` / `Disable profile`) that Routines can target.

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.ownik.workprofileswitch"><img height="70" src="https://raw.githubusercontent.com/steverichey/google-play-badge-svg/refs/heads/master/img/en_get.svg"></a>
  <a href="https://github.com/ownik/work-profile-switch-android/releases/latest"><img height="70" src="https://raw.githubusercontent.com/rubenpgrady/get-it-on-github/refs/heads/main/get-it-on-github.png"></a>
</p>

## Setup

The toggle uses a system permission that needs a one-time manual grant:

```
adb shell pm grant com.ownik.workprofileswitch android.permission.MODIFY_QUIET_MODE
```

To set up without a computer on Android 11 or later:

1. [Install Shizuku](https://shizuku.rikka.app/download/).
2. [Start Shizuku via wireless debugging](https://shizuku.rikka.app/guide/setup/#start-via-wireless-debugging).
3. Open Work Profile Switch in the personal profile and select **How to grant permission**.
4. Tap **Set up with Shizuku** and allow access in the Shizuku prompt.

After setup, the main switch and shortcuts work even if Shizuku stops.
Reinstalling Work Profile Switch resets the permission, so repeat setup after reinstalling.

## Using it with Routines

1. **Modes and Routines** → new routine → condition = your schedule.
2. Action: **Open app** → this app → pick the **Enable profile** or
   **Disable profile** shortcut.
3. Make a second routine for the opposite action/time.

## Support development

The main screen includes **Buy the developer a coffee ☕** for optional one-time
contributions through Google Play. All features remain free.

## Known limitation

Enabling the profile only happens once the phone is unlocked — there's no way
around this, it's an Android security restriction (work-profile storage is
encrypted and only decryptable after unlock). So "enable" routines effectively
mean "enable as soon as you next unlock your phone" rather than at the exact
scheduled time. Disabling isn't affected and runs on schedule normally.
