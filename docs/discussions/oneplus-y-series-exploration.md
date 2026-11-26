# OnePlus Y Series TV — exploration & fixes (session doc)

**Goal:** study the TV and this repo, pick what to apply, and fix the flaky phone-remote / cast
pairing and the misbehaving physical remote.
**Done when:** phone remote + cast connect first time, physical remote works, and a chosen
cleanup is applied (all reversible, logged).

Report page (with decision checklist): https://claude.ai/artifact/MUWr3WvB6iKJdiKD4uCq3V
Stock backup: `backup/2026-10-18-stock/` (gitignored) — getprop, packages, settings, home screenshot.

## 1. Connecting (2026-10-18)

- mDNS name **"Y Series"**, host `Android.local` → **192.168.1.2** (Mac 192.168.1.7).
- Blocker 1: macOS Local Network privacy for VS Code → every LAN connect `EHOSTUNREACH`.
  Fixed by enabling VS Code under Privacy & Security → Local Network + restart.
- Blocker 2: TV in standby — Wi-Fi chip answers ARP/mDNS (offload) but no TCP/ICMP. Woke TV.
- Blocker 3: stale `adb` server still blocked → `adb kill-server; adb start-server` then
  `adb connect 192.168.1.2:5555` → accepted "Allow USB debugging" on TV. Plain adb works;
  the repo's Python client isn't needed.

## 2. TV profile

- OnePlus Y Series, Skyworth-built, codename `shibuya`; MediaTek `m5621`, 4× Cortex-A53 (32-bit).
- **925 MB RAM**, `ro.config.low_ram=true`, 512 MB zram. 4.2 GB data, 2.1 GB free.
- Android TV 11, `RTO9.231122.002` (Nov 2023), patch 2023-12-01. UI 1280×720.
- Wi-Fi **2.4 GHz only** (Mac sees router on 5 GHz ch36; TV scan lists only 2.4 GHz).
  RSSI −50 dBm, latency 3–174 ms (power-save jitter). Has `eth0` (Ethernet port).
- 110 packages, 0 disabled, 1 user-installed (JioHotstar). Home = stock `com.google.android.tvlauncher`.
- Settings: animations 1×, Backdrop screensaver after 5 min, `sleep_timeout` 24 h, `network_wol=1`.
- Firmware notice "Serial console enabled — performance impacted" (bootloader-level, leave it).
- Default IME already Gboard (no Xiaomi-style keyboard bug).

## 3. Memory (8 min after wake)

MemAvailable 246 MB, swap used 240 MB, lmkd killing at wake. Top PSS: tvlauncher 108 MB,
Play Store ×3 71 MB (updating, temporary), system_server 71 MB, gms 64 MB, katniss 46 MB,
systemui 24, tv.settings 23, mediashell 22, tvcenter 17, tvrecommendations 16, Netflix 12,
tv.remote.service 11. Possible savings ≈150 MB (launcher swap ~85, voice off ~45, safe list ~25).

## 4. Diagnoses

- **Physical remote:** NOT Bluetooth-paired. Bonded: OnePlus Bullets Z2, Fenda F3800X, POCO M4 Pro.
  Input devices: only "MStar Smart TV IR Receiver" + keypad → remote is IR-only. Fix: batteries,
  Settings → Remotes & Accessories → Pair accessory. `com.airoha.ble.ota` = RC Upgrade (remote FW).
- **Phone remote (Google TV/Home):** uses Wi-Fi, not BT. Causes: (1) TV Google account shows
  "Sign in required"; (2) standby = advertised but unreachable; (3) RAM pressure. Ruled out:
  outdated service (7.00, updated 2026-09-19), signal, band split.
- **Cast:** mediashell 3.72 up to date; same suspects (2) and (3).
- Next: after quick wins, live `adb logcat` while user pairs / casts.

## 5. Safe-to-disable list (proposed, not applied)

fusion.android.tv.demo, com.smartdevice.common.demonow, com.Smartdevice.emanual,
com.google.android.play.games, com.google.android.videos, com.google.android.feedback,
android.autoinstalls.config.skyworth, com.google.android.leanbacklauncher.partnercustomizer,
com.google.android.tvrecommendations, com.google.android.backdrop (if screensaver off),
com.android.printspooler. User's call: katniss (voice), tvlauncher (only after replacement).

## 6. Repo fit

Launcher `config.xml` defaults already match: Live TV `com.mediatek.wwtv.tvcenter`, dock
Netflix/Prime/YouTube/Hotstar. Needs JDK 17 + Android SDK 34 to build.

## 7. "Standby" is really power-off

`boot_count=353`, every `sys.boot.reason=reboot`, uptime matched the session start. Standby powers
Android off; MediaTek's `networkproxy` keeps answering ARP/mDNS so phones still "see" the TV.
Phone app / cast connects to nothing until Wake-on-LAN triggers a ~1 min full boot → flaky pairing.
To check: a quick-start / power-on mode option in TV Settings → Device Preferences → Power.

## 8. Decisions (from report page, 2026-10-18)

Apps used: Netflix, Prime Video, YouTube, JioHotstar, YouTube Music (no USB media, Live TV, HDMI box).
Voice search: off. Home: repo launcher. Safe list: all. Screensaver: off. Sleep: keep 24 h.
Animations: off. Extras: none for now.
Mac build env OK: Corretto 17, `~/Library/Android/sdk` with android-34 + build-tools 34.0.0.

## Change log (what was changed on the TV, and how to undo)

| When | Change | Undo |
|---|---|---|
| 2026-10-18 09:52 | Disabled 12 packages in `examples/oneplus-y-series/debloat.txt` (`pm disable-user --user 0`) | `adb shell pm enable <pkg>` each, or `tools/restore.sh examples/oneplus-y-series/debloat.txt` |
| 2026-10-18 09:55 | Animations off: global `window_animation_scale`, `transition_animation_scale`, `animator_duration_scale` = 0 | set each back to `1.0` |
| 2026-10-18 09:58 | Screensaver off: secure `screensaver_enabled` 1 → 0; idle power-off: system `screen_off_timeout` 300000 → 1800000 (30 min) | `settings put secure screensaver_enabled 1`, `settings put system screen_off_timeout 300000`, `pm enable com.google.android.backdrop` |

| 2026-10-18 09:57 | Installed repo launcher `com.gathin.tvhome` (hidden tiles: tvcenter, mediaplayer, oneplus.tv.remote, airoha OTA), granted location, set as home | `pm enable com.google.android.tvlauncher`, `cmd package set-home-activity --user 0 com.google.android.tvlauncher/.MainActivity`, optionally `pm uninstall com.gathin.tvhome` |
| 2026-10-18 09:59 | Disabled stock launcher `com.google.android.tvlauncher` (after verifying new home on screen) | same as above |

| 2026-10-18 10:16 | Launcher update: `BootReceiver` (home to front 5 s after BOOT_COMPLETED, `home_after_boot` in config.xml) + photo wallpaper read from `/sdcard/Android/data/com.gathin.tvhome/files/wallpaper.jpg` | `adb shell rm` that file (back to black); set `home_after_boot` false and rebuild |

| 2026-10-18 10:27 | Background restriction (`cmd appops set <pkg> RUN_ANY_IN_BACKGROUND ignore`) on netflix.ninja, startv.hotstar, youtube.tv, amazonvideo.livingroom | `cmd appops set <pkg> RUN_ANY_IN_BACKGROUND allow` |
| 2026-10-18 10:28 | Disabled `com.google.android.tts` (added to debloat.txt) | `pm enable com.google.android.tts` |

Perf investigation (2026-10-18):
- #1 Quick start / power-on behaviour: not in this firmware. Settings → Device Preferences → Power
  has only Sleep timer, Picture off, Switch off timer, No-signal auto power off (15 min). Strings
  "Power on behavior" exist in TvSettingsPlus but no menu exposes them. Google Cast settings have
  only "Let others control your cast media". → BootReceiver stays the fix.
- #2 Boot auto-starts (from `Start proc` logs): Netflix `BootCompleteReceiver` + `PreAppRecoRefreshJobService`,
  Prime `BootUpReceiver` + datatransport job, YouTube `RecommendationsScheduler$Receiver`, Hotstar
  engagement `BootupReceiver`, TTS WorkManager. All feed launcher rows that no longer exist.
  Risk to check: casting into Netflix/YouTube still works with restriction on.
- #3 Play Store auto-update: Play Store opens Google sign-in (account expired, "Sync failed, last
  synced May 10") → blocked until user re-signs in.
- #4 TTS disabled. Launcher with photo 53 MB PSS (45 without); RGB_565 would save <2 MB with
  banding → skipped.

Play Store "Something went wrong, check your Wi-Fi, Try again" (2026-10-18 10:33): NOT network.
TV internet verified (ping 8.8.8.8 / google.com ~35 ms, DNS ok, clock ok, Wi-Fi VALIDATED).
Logs: Finsky `AuthFailureError: User needs to (re)enter credentials`; GMS `BAD_AUTHENTICATION …
Long live credential not available`. The account's stored login is revoked (password change or remote
sign-out, ~May 10). Fix: sign in again (or remove + re-add the account, via the phone/computer option).
Stock launcher's notification bell is gone, so use Settings → Accounts & Sign In.

Correction to §7: a quick remote off/on is sleep/resume (uptime kept counting, home shown 4 s after
wake). The 353 full boots probably come from switching off at the wall socket (to confirm with user).

| 2026-10-18 11:25 | Launcher: `AppLinkActivity` handles `market://launch?id=<pkg>` (phone remotes launch apps with it; the stock launcher used to, so it broke when disabled) | remove the activity and rebuild |

Phone-remote protocol probe (2026-10-18, `~/Desktop/personal/tv-remote/pairing/`): paired with no
typing (code read via uiautomator). Keys, volume feedback, YouTube/Netflix https app links work;
`market://launch` failed with ActivityNotFound until AppLinkActivity was added. Two clients with
the same cert stay connected at once. Gotcha: androidtvremote2 drops the connection on any
`remote_error`, so commands after a failed app link are silently lost.

Wallpaper: source photo + output live only in `backup/wallpaper/` (gitignored), never in the APK
or repo. Built by a local, non-generative script (white balance, highlight roll-off, local
contrast, +12% saturation, sharpening, framing with feathered edges over a blurred fill, UI scrims).
To swap: `adb push new.jpg /sdcard/Android/data/com.gathin.tvhome/files/wallpaper.jpg`, press Home.

Blank screen after `adb reboot`: Android drew everything (display ON, backlight 100), but the panel
stayed dark. MediaTek seems to boot quietly after a software reboot. Fix: remote Power off/on.
Don't use `adb reboot` for verification on this TV; ask for a remote power cycle instead.

Gotcha: `set-home-activity` alone doesn't win while the stock launcher is enabled. Its HOME
filter has priority 2, so it must be disabled for Home to land on the new launcher.

Why 30 min: with dreams off, Android TV goes to sleep at `screen_off_timeout`, and sleep = full
power-off on this TV. User picked "no screensaver, off at 30 min" over keeping 24 h.

Note: a `while read` loop around `adb shell` only ran the first command, because `adb shell`
consumes stdin. Use `adb shell -n … </dev/null`. Likely the real cause of the README's
"chained pm commands stop after the first" gotcha.

## 9. Restart check (2026-10-18 10:07, uptime 485 s, same point as baseline)

- All 13 disabled packages stayed disabled; all 5 settings held; HOME resolves to `com.gathin.tvhome`.
- Memory (kB/1000), before → after:
  - Android "Used RAM": 750 MB → 605 MB (−145 MB)
  - Android "Free RAM" (incl. cached apps): 211 MB → 363 MB (+73%)
  - Kernel MemAvailable: 246 MB → 282 MB (+37 MB)
  - Swap used: 240 MB → 214 MB
- The difference between those numbers: Android now keeps Netflix (93 MB), Hotstar (62), YouTube (27) and Prime (16) cached.
- New launcher PSS 45 MB vs stock 108 MB (−63 MB; estimate was −85).
- **Open issue:** after boot the TV lands on Live TV, not the new home. Cause: MediaTek
  `com.mediatek.tv.agent.LiveTVLauncher` (in `com.mediatek.tv.service`) sends
  `ACTION_REQUEST_TOP_RESUME` to tvcenter at boot. Home button works. Fix options: TV setting (not
  found yet) or a BOOT_COMPLETED hook in the launcher that brings home to front.
- Gotcha: `screencap` returns 0 bytes while Live TV is in front (video plane).

## 10. Status at end of session 1 (2026-10-18 ~10:40)

Confirmed by user: TV is switched off **at the wall** at night → every morning is a cold boot
(explains boot_count 353). Remote off/on during the day = sleep/resume.

Pending (in order):
1. **Cold-boot test** (wall off → on → remote Power): expect Live TV briefly, then home + photo
   ~5 s later (BootReceiver). At uptime ~485 s compare memory with 605 MB used / 363 MB free, and
   check `Start proc` lines: the 4 restricted apps + TTS should no longer start at boot.
   Don't use `adb reboot` (panel stays dark).
2. **Google sign-in**: user chose "later". Options: remove + re-add via "Use your phone or computer"
   (recommended), own account, or retype password. Until then Play Store can't update anything,
   so #3 (auto-update off) is moot. Do it right after sign-in.
3. **Remote pairing** (fresh AAA batteries; Settings → Remotes & Accessories → Pair accessory).
4. **Live log test** of the phone remote + casting (incl. YouTube/Netflix casting with background
   restriction on; lift it per app if casting breaks).
5. **Own phone-remote app:** design approved 2026-10-18. Spec:
   `~/Desktop/personal/tv-remote/docs/superpowers/specs/2026-10-18-tv-remote-v1-design.md`.
   Next: fresh session in `~/Desktop/personal/tv-remote` → writing-plans → build v1.

## Parked for later

- (Phone-remote app moved out of "parked": design approved, see §10 item 5.)
