# Mat Side

[![CI](https://github.com/jnagel33/matside/actions/workflows/ci.yml/badge.svg)](https://github.com/jnagel33/matside/actions/workflows/ci.yml)

A small sample app that shows a live wrestling event: a list of mats with live scores, and a bout screen with video and a scoreboard. The same app is implemented natively for iOS and Android.

Everything runs offline. The "live" data comes from a fake server inside the app that replays a bundled script (`feed.json`) on a 60-second loop, and the video is a bundled test clip. All names and events are fictional.

## Expected behavior

- The event has four mats. Scores come in live and only ever go up during the 1-minute loop.
- A TV icon next to the mat number means the mat is streamed. Mats 1, 2 and 4 are streamed; Mat 3 isn't.
- Mats 1, 2 and 4 always show a **Watch** button; it should never disappear. Tapping a mat opens its video and scoreboard.
- Live updates only include the fields that changed.
- The feed replays the same minute on a loop. The clock at the bottom of the list shows where you are in it, and **Restart** (↺) takes it back to the start.

## Running it

### iOS

- Xcode 16 or later (tested on Xcode 26), iOS 17+ simulator
- Open `ios/MatSide.xcodeproj` and run the `MatSide` scheme

### Android

- Android Studio Ladybug or later, JDK 17
- Open the `android/` folder and run the `app` configuration on an API 26+ emulator or device

## Layout

```
ios/
  MatSide/
    App/        app entry point
    Model/      bout, event, and live update models
    Live/       fake live server and the shared live connection
    Event/      event screen (list of mats)
    Bout/       bout screen (video + scoreboard)
    Resources/  feed.json, bout.mp4
  MatSideTests/
android/
  app/src/main/java/com/example/matside/
    model/  live/  event/  bout/
  app/src/main/assets/   feed.json, bout.mp4
```

## How the live feed works

`FakeLiveServer` plays the frames in `feed.json` at their `at` offsets (seconds into the loop), timed from app launch, so every connection sees the same timeline. Each frame is delivered as a raw JSON string, the way a WebSocket message would arrive:

```json
{ "type": "update", "update": { "seq": 12, "boutId": "b4", "redScore": 2, "blueScore": 0 } }
```

At the start of each loop the server sends a `snapshot` frame with the full list of bouts.
