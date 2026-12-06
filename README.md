# milestones

A to-do list for the big things: what has to happen in the coming period but cannot be done in a
day and a night ("Learn to sail", "Plan a summer trip").

Page: https://milestones.example.test (behind the example.test sign-in).

Who may do what: the owner everything; anyone else only what osmosis-auth gives them. Any
`milestones:` privilege opens the page; `milestones:view` reads the list (and the notification key),
`milestones:edit` makes every change, a phone's notification sign-up included. Someone holding no
`milestones:` privilege sees a "no access" page. The service worker, manifest and icons stay public.

## How it works

- The page is one picture: a path winding up a meadow towards a far mountain, with every **milestone** as a stone
  beside it and a calico cat on the path at today. The garden scrolls under her: she walks as far as you scroll,
  seen from behind going up the path and from the front coming down, and sits facing you when the page stops.
  A tap on her walks back to today.
- Up the path from the cat is what lies ahead, in your order; a milestone with a date to start on has it carved at
  the top of its stone and waits further up, a little quieter, until that day. Down the path behind her are the
  milestones **reached**, greyed out, the latest nearest. A milestone is reached when you say so, not when its last
  stepping stone is crossed, and can be put back.
- **Stepping stones** break a vague milestone into concrete, tickable pieces. A stone shows them as a row of
  pebbles, filled once crossed.
- A tap on a stone opens its sheet from the bottom: the stepping stones (tick, add, rename, remove, reorder by
  holding), the start date, **Reached**, rename and remove. Crossed stepping stones rise above the ones still to do.
- Stones still ahead are reordered by holding one and carrying it along the path.
- The add field and its round **+** button sit pinned to the bottom, riding up over the keyboard; a new milestone's
  stone rises beside the path and the page walks to it. With nothing ahead, a flag marks the next stone's place.
- Light is a summer day, dark the same garden at night with fireflies. The typefaces are Kiwi Maru (the name and the
  carved words) and M PLUS Rounded 1c, both served by the app itself.
- **A notification on the day a milestone starts.** Start dates begin at 00:00 UTC, so that is when it goes out:
  one quiet notification with the milestone's name, once. As in Care, it goes straight to the home-screen app
  after you tap **Turn on** there (a browser tab never asks); until a phone has signed up it goes to ntfy instead,
  with the name left out because anyone can read that topic. If the service was down at midnight it is sent
  later that same day, never on a later day. No notification for a reached milestone, or for a start date set
  to today or earlier: you just typed it.

A brand-new database starts with an empty list; a flag by the path then says "Nothing yet". The
sample list the tests use lives in the tests only (`SampleList`).

## Running

Java 25, Spring Boot, auth-core and version-core as submodules. Ports 8270 (app) and 8271
(health), both on localhost. Data in the VPS's PostgreSQL (database `milestones`; tests use in-memory H2). Build with `./gradlew clean build --parallel`;
pushes to `master` are released and deployed.
