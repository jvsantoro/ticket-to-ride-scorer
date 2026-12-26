# Ticket to Ride Scorer

An Android score keeper for the board game Ticket to Ride (Kotlin + Jetpack Compose).

## Features
- 2–5 players with names and train colors (remembers your last group)
- Maps: USA, Europe (stations), USA 1910 (Globetrotter), USA Mega
- Tap a route length to score it; trains left are tracked from 45 and the
  final-round warning appears at 2 or fewer
- Undo for any number of steps
- End-of-game entry: tickets (completed / not completed), Longest Path
  (ties allowed), unused stations
- Results with full breakdown and rulebook tiebreaks (most completed tickets,
  then Longest Path holder)
- Game history with win counts, share results as text
- In-progress game survives the app being closed; screen stays on while scoring

## Scoring rules
| Route length | 1 | 2 | 3 | 4 | 5 | 6 | 8 (Europe) |
|---|---|---|---|---|---|---|---|
| Points | 1 | 2 | 4 | 7 | 10 | 15 | 21 |

Map rules live in `app/src/main/java/com/jvsantoro/ttrscore/model/Rules.kt`.
Adding a map means adding an entry there.

## Getting the APK
Every push to `main` builds the app with GitHub Actions and publishes
`ttr-scorer.apk` on the repo's **Releases** page. Open that page on your phone,
download the APK, and allow installs from your browser when Android asks.

## Building locally
Open the folder in Android Studio (Ladybug or newer) and press Run.

## Look and fonts
The vintage railroad look (parchment, track strip, ticket stubs, train-car
buttons, locomotive badges and icon) is original artwork drawn in code; it does
not use any art from the Ticket to Ride game. Fonts: Playfair Display and
Source Sans 3, both under the SIL Open Font License (see `licenses/`).

## Sound and motion
- The final-round whistle (`app/src/main/res/raw/whistle.ogg`) is synthesized
  from scratch by `tools/whistle.py`. It plays at media volume and stays quiet
  when the phone is on silent or vibrate.
- A small train runs across a player's card when they claim a route, scores
  roll to their new totals, and confetti falls on the results screen. All of it
  is skipped when the phone's "Remove animations" setting is on.

## iPhone (web app)
`web/` is the same app as a web page, published by GitHub Actions to
https://jvsantoro.github.io/ticket-to-ride-scorer/ . On an iPhone, open it in
Safari, tap Share, then **Add to Home Screen**. It then opens full screen like an
app and works offline. Games are saved on the phone. iPhones don't let web apps
vibrate, so the buzzes are Android-only.
