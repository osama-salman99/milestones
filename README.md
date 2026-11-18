# milestones

A to-do list for the big things: what has to happen in the coming period but cannot be done in a
day and a night ("Learn to sail", "Plan a summer trip").

Page: https://milestones.example.test (behind the example.test sign-in).

Who may do what: the owner everything; anyone else only what osmosis-auth gives them. Any
`milestones:` privilege opens the page; `milestones:view` reads the list (and the notification key),
`milestones:edit` makes every change, a phone's notification sign-up included. Someone holding no
`milestones:` privilege sees a "no access" page. The service worker, manifest and icons stay public.

## How it works

- A **milestone** is one big thing. It can have a date to start on; until then the card says how
  long is left and sits a little quieter.
- **Stepping stones** break a vague milestone into concrete, tickable pieces. The card
  shows them as a row of stones, lit once crossed.
- A milestone is **reached** when you tick it yourself, not when its last stepping stone is crossed. Reached
  milestones move above the ones ahead, fading out towards the top the older they are, and can be reopened.
- As in Orders, the name and an **Ahead** button stay pinned to the top; as in Cart, the add field and its round
  **+** button sit pinned to the bottom, riding up over the keyboard. The page opens at Ahead, just
  under the top bar, with the latest reached milestones showing above it; ticking one off keeps the page where it is.
- Milestones still ahead can be reordered by holding one and dragging it; the order is yours. Ones whose start date is
  still to come sit below the rest, and crossed stepping stones rise above the ones still to do, fading out towards the top.
- **A notification on the day a milestone starts.** Start dates begin at 00:00 UTC, so that is when it goes out:
  one quiet notification with the milestone's name, once. As in Care, it goes straight to the home-screen app
  after you tap **Turn on** there (a browser tab never asks); until a phone has signed up it goes to ntfy instead,
  with the name left out because anyone can read that topic. If the service was down at midnight it is sent
  later that same day, never on a later day. No notification for a reached milestone, or for a start date set
  to today or earlier: you just typed it.

A brand-new database starts with an empty list; the page then points down to the add field. The
sample list the tests use lives in the tests only (`SampleList`).

## Running

Java 25, Spring Boot, auth-core and version-core as submodules. Ports 8270 (app) and 8271
(health), both on localhost. Data in the VPS's PostgreSQL (database `milestones`; tests use in-memory H2). Build with `./gradlew clean build --parallel`;
pushes to `master` are released and deployed.
