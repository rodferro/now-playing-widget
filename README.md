# Now Playing widget

A Home screen widget for Android that shows what's playing and lets you control it. Built for Deezer first, it falls back to any other music or audio app that's playing.

It reads playback through Android's media session APIs, so it needs no account, API key or network access.

| Deezer | Spotify | YouTube Music |
|:---:|:---:|:---:|
| <img src="docs/screenshots/widget-deezer.png" alt="Now Playing widget with Deezer" width="280"> | <img src="docs/screenshots/widget-spotify.png" alt="Now Playing widget with Spotify" width="280"> | <img src="docs/screenshots/widget-youtube-music.png" alt="Now Playing widget with YouTube Music" width="280"> |

## Features

- **Now playing:** cover art, title, artist and album.
- **Controls:** previous, play/pause and next, for Deezer or whichever player is active.
- **Picks the right player:** Deezer first. If Deezer isn't playing, the widget shows any other app that is. When everything pauses, it stays on the last player you used.
- **Colors from the cover:** the card takes the cover's dominant color, darkened so the text stays readable, plus a matching accent for the play button.
- **App icon:** the playing app's icon sits in the top-right corner, and a tap on the cover or title opens that app.
- **When nothing plays:** just Deezer's icon in the middle of the card; a tap opens Deezer.
- **Fits in with One UI:** a 4x2 widget whose card lines up with Samsung's own widgets. The inset is adjustable per phone on the setup screen.
- **Remembers the last track:** after a restart, the widget keeps showing it instead of going blank.
- **Accessible:** TalkBack labels on every control.

## Requirements

- Android 12 (API 31) or later
- Notification access for the app. This is how Android lets an app see other apps' media sessions.

Tested on a Galaxy S25+ and a Galaxy S25 with One UI 9.0.

## Setup

1. Install the app and open **Now Playing**.
2. Tap **Open settings** and turn on Notification access for Now Playing.
   - If the toggle is greyed out, the APK was sideloaded. Go to **Settings → Apps → Now Playing → ⋮ → Allow restricted settings**, then try again.
3. Tap **Open battery settings** and set battery use to **Unrestricted**. Without it, Samsung phones can pause the app in the background and the widget lags behind the music.
   - On Samsung, also add Now Playing to **Settings → Battery → Background usage limits → Never auto sleeping apps**, if it's listed there.
4. Long-press the Home screen, tap **Widgets**, and add the **Now Playing** widget.
5. Play something in Deezer.
6. If the card's edges don't line up with your other widgets, adjust the inset sliders on the Now Playing setup screen.

## Building

The project uses Kotlin, Jetpack Glance and Gradle (Kotlin DSL).

```sh
./gradlew assembleDebug        # build
./gradlew installDebug         # install on a connected device
./gradlew testDebugUnitTest    # unit tests
```

Or open the project in Android Studio and run the `app` configuration.

Debug builds also accept the card inset over adb, which helps when lining the card up with screenshots. Values are in dp, clamped to the slider ranges. Leave out the extras to read the current values.

```sh
adb shell am broadcast -a io.github.rodferro.nowplaying.SET_INSET \
    -p io.github.rodferro.nowplaying --ei h 8 --ei v 19
```

## How it works

```
Deezer / other player ──MediaSession──▶ NotificationListenerService
                                              │ SessionSelector picks a session
                                              ▼
                                     NowPlayingRepository (StateFlow, saved)
                                              │
                                              ▼
                                     Glance widget (4x2)
                                              │ tap
                                              ▼
                          MediaController.transportControls ──▶ player
```

- **`media/`**: `SessionListenerService` holds the media sessions. `SessionSelector` picks which session to show, and `NowPlaying` is the state model.
- **`widget/`**: the Glance widget, its receiver, the control actions and the layout.
- **`setup/`**: the screen that requests Notification access and shows its status, plus the inset sliders.
- **`settings/`**: `CardInsetSettings` stores the per-phone card inset.
- **`colors/`**: `CardColors` derives the card, accent and text colors from the cover.

## Status

| Milestone | What | Status |
| --- | --- | --- |
| M1 | Session watcher and setup screen | Done |
| M2 | 4x2 widget with controls | Done |
| M3 | Album line, app icon, cover colors, insets | Done |
| M4 | Polish: rebind on disconnect, launcher icon, widget preview | In progress |

## Limitations

- **No like button:** Deezer's media session doesn't expose a usable like action.
- **Inset set by hand:** the card's edges don't line up with the neighboring widgets by themselves. On a new phone or after a grid or zoom change, adjust the inset sliders. Calibrated values: S25+ 14 × 27 dp, S25 8 × 19 dp.
- **Samsung's battery freezer:** on One UI, the app can be paused in the background, and the widget then keeps an old track until the app next wakes up. Setting the app's battery use to Unrestricted (setup step 3) prevents this.

## License

MIT. See [LICENSE](LICENSE).
