# milestones

A to-do list for the big things: what has to happen in the coming period but cannot be done in a
day and a night ("Learn to sail", "Plan a summer trip").

Page: https://milestones.example.test (behind the example.test sign-in).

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

A brand-new database starts with the list it was created with (2026-10-13). That happens once:
emptying the list later does not bring it back.

## Running

Java 21, Spring Boot, auth-core and version-core as submodules. Ports 8270 (app) and 8271
(health), both on localhost. Data in `./data` (H2). Build with `./gradlew clean build --parallel`;
pushes to `master` are released and deployed.
