# milestones

A to-do list for the big things: what has to happen in the coming period but cannot be done in a
day and a night ("Learn to sail", "Plan a summer trip").

It runs at `milestones.<your domain>`, behind the sign-in of [auth-core](https://github.com/<owner>/auth-core).

Who may do what: the owner everything; anyone else only what the sign-in service gives them. Any
`milestones:` privilege opens the page; `milestones:view` reads the list (and the notification key),
`milestones:edit` makes every change, a phone's notification sign-up included. Someone holding no
`milestones:` privilege sees a "no access" page. The service worker, manifest and icons stay public.

## What it does

- The page is one picture: a path winding up a meadow towards a far mountain, with every **milestone** as a stone
  beside it and a calico cat on the path at today. The garden scrolls under her: she walks as far as you scroll,
  seen from behind going up the path and from the front coming down, and sits facing you when the page stops.
  A tap on her walks back to today.
- Up the path from the cat is what lies ahead; a milestone with a date to start on has it carved at the top of its
  stone and waits further up, a little quieter, until that day. Those with a date always stand in date order, the
  soonest nearest; those without one, and those sharing a day, stand in your order. Down the path behind her are the
  milestones **reached**, greyed out, the latest nearest. A milestone is reached when you say so, not when its last
  stepping stone is crossed, and can be put back.
- **Stepping stones** break a vague milestone into concrete, tickable pieces. A stone shows them as a row of
  pebbles, filled once crossed.
- A tap on a stone opens its sheet from the bottom: the stepping stones (tick, add, rename, remove, reorder by
  holding), the start date, **Reached**, rename and remove. Crossed stepping stones rise above the ones still to do.
- Stones still ahead are reordered by holding one and carrying it along the path, never past one with another date.
- The add field and its round **+** button sit pinned to the bottom, riding up over the keyboard; a new milestone's
  stone rises beside the path and the page walks to it. With nothing ahead, a flag marks the next stone's place.
  On a phone held sideways the field folds into the **+** in the lower right corner; from 1120px wide it stands at the
  top right.
- Light is a summer day, dark the same garden at night with fireflies. The typefaces are Kiwi Maru (the name and the
  carved words) and M PLUS Rounded 1c, both served by the app itself.
- **A notification on the day a milestone starts.** Start dates begin at 00:00 UTC, so that is when it goes out:
  one quiet notification with the milestone's name, once. It goes straight to the home-screen app
  after you tap **Turn on** there (a browser tab and the app opened inside the launcher never ask); until a phone has signed up it goes to an ntfy topic
  instead, if one is set, with the name left out because anyone can read a topic. If the service was down at midnight it is sent
  later that same day, never on a later day. No notification for a reached milestone, or for a start date set
  to today or earlier: you just typed it.

A brand-new database starts with an empty list; a flag by the path then says "Nothing yet". The
sample list the tests use lives in the tests only (`SampleList`).

## How it works

A Spring Boot service (Java 25) with a plain web page and a service worker, so it installs as a home-screen
app. Milestones, stepping stones and phone sign-ups are kept in PostgreSQL. Start-day notifications go out
as standard Web Push, or to an ntfy topic, and every login is checked with the sign-in service (osmosis-auth).

## Running

Java 25 and Spring Boot 4, with auth-core and version-core as submodules
(`git clone --recurse-submodules`). Build with `./gradlew clean build --parallel`; tests use an in-memory database. To start it, give it a PostgreSQL database and the settings below, then run
`java -jar build/libs/milestones-1.0.0.jar`. Signing in needs osmosis-auth running too; its README shows how to
run the sign-in and the apps on one machine.

Settings, as environment variables:

| Setting | What it is |
|---|---|
| `BASE_DOMAIN` | Your domain; the sign-in page is `auth.<domain>` and this app `milestones.<domain>` |
| `MILESTONES_DB_URL` | PostgreSQL address (default `jdbc:postgresql://localhost:5432/milestones`) |
| `MILESTONES_DB_USER`, `MILESTONES_DB_PASSWORD` | Its login (user default `milestones`) |
| `MILESTONES_NTFY_URL` | Optional: an ntfy topic address for phones that have not turned notifications on |
| `MILESTONES_SITE_URL` | Optional: the app's address, if it is not `milestones.<domain>` |
| `MILESTONES_NOTIFICATIONS_ENABLED` | Set to `false` to send no start-day notifications (default `true`) |
| `OSMOSIS_AUTH_URL` | Optional: where the sign-in page is, when not at `https://auth.<domain>/` |

The push keys are made at first start and kept in the database. The app listens on 127.0.0.1:8270 with its health
check on 8271; put a web server with TLS in front. Pushes to `master` build a release.
The app holds no signing key and no owner name: it asks the sign-in service about every login cookie.

## Licence

MIT, see LICENSE.
