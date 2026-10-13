# milestones

A to-do list for the big things: what has to happen in the coming period but cannot be done in a
day and a night ("Learn to sail", "Plan a summer trip").

Page: https://milestones.example.test (behind the example.test sign-in).

## How it works

- A **milestone** is one big thing. It can have a note (what "done" means, where it stands) and an
  optional date to reach it by; the card says how long is left, and turns red once it is late.
- **Steps** (stepping stones) break a vague milestone into concrete, tickable pieces. The card
  shows them as a row of stones, lit once crossed.
- A milestone is **reached** when you tick it yourself, not when its last step is done. Reached
  milestones move to their own folded list and can be reopened.
- Milestones still ahead can be moved up and down; the order is yours.

A brand-new database starts with the list it was created with (2026-10-13). That happens once:
emptying the list later does not bring it back.

## Running

Java 21, Spring Boot, auth-core and version-core as submodules. Ports 8270 (app) and 8271
(health), both on localhost. Data in `./data` (H2). Build with `./gradlew clean build --parallel`;
pushes to `master` are released and deployed.
