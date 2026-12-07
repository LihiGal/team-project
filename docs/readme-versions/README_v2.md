# UofTears: Survive the Semester

*README v1. Earlier versions are archived in [docs/readme-versions/](docs/readme-versions/).*

## Team Information

### Team Members
- Zixi – Environment & Navigation
- Lihi – Inventory, Persistence & Transcript
- Abdul – NPC Interactions, Combat & LLM
- Fion – Accounts, Game Rules & Challenges

---

## Project Description

### Domain

**Games / Simulation (survival adventure with mini-games).**

UofTears is a Java Swing game in which you play a University of Toronto student trying to survive one chaotic week. You manage four stats: **Energy**, **Money**, **Sanity** and **Academic Survival**. Each day begins with the **real Toronto weather**, which decides which buildings are open, how costly walking is, and how hard every challenge is. The player **navigates** a small campus map (Residence, Robarts, Bahen, Food Trucks, Exam Hall), **collects and uses items**, **talks to NPCs** whose replies are written by an **LLM**, and plays **challenges** such as a reaction race for a Robarts seat. Games, event logs and day-by-day transcripts are stored in a **local SQLite database**, so players can resume a game and review past runs.

*Noun/verb analysis (→ entities):* player, stats, day, time block, weather, location, item, inventory, buff, NPC, dialogue, challenge, outcome, game state, transcript, run, account. Verbs: start day, travel, pick up, buy, use, talk, choose, fight, play, unlock, save, load, review.

### Core Game Rules

These are the rules of the finished game. The roadmap below introduces them gradually, so early builds only implement the rules their stories need.

- 7 days; each day has **3 time blocks**, and each NPC conversation or challenge uses one. When blocks run out the day ends (sleep: Energy +20).
- Starting stats: Energy 100, Sanity 100, Academic Survival 50, Money $50. Stats are clamped to 0–100 (Money ≥ 0).
- **Lose** if Energy, Sanity or Academic Survival reaches 0. **Win** by finishing Day 7 with Academic Survival ≥ 60.
- **Weather** gives a Difficulty multiplier on challenges, an energy-loss multiplier, and closures:

| Weather | Difficulty | Energy-loss multiplier | Effect on map |
|---|---|---|---|
| Clear | 0.9 | 1.0 | All open |
| Cloudy | 1.0 | 1.0 | All open |
| Rain | 1.15 | 1.2 | All open |
| Snow | 1.3 | 1.5 | Food Trucks closed |
| Extreme temp (< -15 °C or > 30 °C) | 1.3 | 1.5 | Food Trucks closed |

| Location | What's there | Access rule |
|---|---|---|
| Residence | Free Coffee pickup | Always open |
| Robarts Library | Study-spot race; Earplugs pickup | Always open |
| Bahen Centre | Stressed TA (NPC); Cheat Sheet pickup (for the midterm) | Days 1–6 |
| Food Trucks | Shawarma Lady (NPC); item shop | Closed in Snow / Extreme temp |
| Exam Centre | Midterm from Hell (memory challenge) | Only Days 3 and 6 |

- Walking costs **5 Energy × weather multiplier**.
- **Buffs:** items can lower difficulty for one challenge type (Earplugs: race −0.2). Effective difficulty = weather difficulty + active buffs (min 0.5); a buff is consumed when used.

---

## Roadmap

We build the game in **three phases of four user stories**. Each member owns exactly one story per phase, so all four of us always work in parallel. Every story is deliberately tiny: ship the thinnest version that works from the screen down to the data layer, and enrich it later.

| Phase | Theme | Stories | What you can do at the end of the phase |
|---|---|---|---|
| **1** | Fundamentals: a game exists | 1–4 | Sign up, log in, start a new game, see your stats on Day 1, have one conversation that changes your stats, save, load, log out. |
| **2** | Core loop: a world with rules | 5–8 | Walk between the five buildings, pick up and use an item, talk to whoever is at your building, end days, and win or lose the week. |
| **3** | Features: what makes it UofTears | 9–12 | Real weather every day, LLM-voiced characters, the Robarts reaction race, and a transcript with past runs. |
| **4** | Extras: picked from the backlog | 13–16 | Sit a memory midterm at the Exam Centre on Days 3 and 6. See yourself and the people you talk to, hear what the week is about from your don before Day 1, and get a note from them every morning. |

| Story | Phase | Owner | Title |
|---|---|---|---|
| 1 | 1 | Member 4 | Sign up, log in and log out |
| 2 | 1 | Member 1 | Start a new game and see my stats |
| 3 | 1 | Member 2 | Save and load my game |
| 4 | 1 | Member 3 | Have my first conversation |
| 5 | 2 | Member 1 | Move around campus |
| 6 | 2 | Member 2 | Pick up and use an item |
| 7 | 2 | Member 3 | Talk to whoever is here |
| 8 | 2 | Member 4 | Survive a week (end the day, win or lose) |
| 9 | 3 | Member 1 | See the real weather |
| 10 | 3 | Member 2 | Review a transcript and past runs |
| 11 | 3 | Member 3 | Hear characters in their own voice (LLM) |
| 12 | 3 | Member 4 | Race for a Robarts seat |
| 13 | 4 | Member 3 | Sit the Midterm from Hell |
| 14 | 4 | Member 3 | See who I am and who I am talking to |
| 15 | 4 | Member 3 | Hear what the week is about before it starts |
| 16 | 4 | Member 3 | Get a note from my don every morning |

### How we work through the roadmap

- **One story = one feature branch = one Pull Request** (split into several PRs if it gets big). Review rotation: M1 reviews M2, M2 reviews M3, M3 reviews M4, M4 reviews M1.
- **Phase 0 (one meeting, before any code):** agree the entity APIs (`GameState.apply(Outcome)`, `GameStatus`), the DAO interfaces, `RandomProvider`, base ViewModel classes, the JSON content shapes, the first database schema, branch names and the PR template. Write the result into this README.
- **Story 2 merges first.** It contains the skeleton (entities, view manager, `AppBuilder`, `Main`). Until it lands, everyone codes against fakes and in-memory DAOs.
- **A phase is done only when all four stories are merged** and the phase's demo script (below) runs end to end. We demo it to each other before starting the next phase.
- A member who finishes early reviews PRs and writes tests. They start a next-phase story only once its dependencies are merged.

### Dependency map

```
Phase 1:  1 (login) ─────────────┐
          2 (new game, skeleton) ┼─→ 3 (save/load) needs 2 and 1
                                 └─→ 4 (first talk) needs 2

Phase 2:  5 (travel) needs 2          6 (items) needs 2, 3, 5
          7 (NPC at location) needs 4, 5      8 (week) needs 2, 3

Phase 3:  9 (weather) needs 2, 3, 5, 8     10 (transcript) needs 3, 8
          11 (LLM) needs 7 (and 9 for weather context)
          12 (Robarts race) needs 5, 6, 8 (and 9 for difficulty)

Phase 4:  13 (midterm) needs 5, 6, 8 and 9
```

---

## User Stories

### Phase 1: Fundamentals

*Goal: a player can get into the app, start a game, see something on screen, do one thing, and not lose it.*

#### Story 1: Sign up, log in and log out (Member 4)
**As a player, I want to sign up, log in and log out, so that the game knows who I am.**

- **Done when:** a new username and password creates an account; a duplicate username and a wrong password are rejected with a message; Log out returns to the login screen; accounts survive restarting the app.
- **Builds:** `User` entity; sign-up, log-in and log-out use cases; `LoginView`, `SignupView`, a bare `TitleView` (New Game, Load Game, Log out); salted password hashes.
- **Depends on:** nothing. Starts with an in-memory user DAO and switches to SQLite once Story 3's connection provider has merged.

#### Story 2: Start a new game and see my stats (Member 1)
**As a player, I want to start a new game and see my four stats and the current day, so that I know where I stand at the start of the week.**

- **Done when:** New Game opens a game screen showing Day 1 of 7 and Energy 100, Sanity 100, Academic Survival 50, Money $50; stats never leave their 0–100 range (Money never below 0).
- **Builds (the skeleton PR, merged first):** `Player`, `StatEffects`, `Outcome`, `GameState`, `GameStatus`; `ViewManager`, `AppBuilder`, `Main`; `StatsPanel`; the start-new-game use case.
- **Depends on:** nothing.

#### Story 3: Save and load my game (Member 2)
**As a player, I want to save my game and load it again later, so that I don't lose my progress when I close the app.**

- **Done when:** Save writes the day and the four stats to the local database under my account; Load restores them exactly; saving twice overwrites instead of duplicating; Load with no save shows a friendly message; the database file is created automatically on first run.
- **Builds:** `SqliteConnectionProvider`, `SchemaInitializer`, `SqliteGameDataAccessObject` (`users`, `runs`, `game_saves` tables); save and load use cases; Save and Load buttons.
- **Depends on:** Story 2 for the entities (use a fake until it merges); Story 1 for the username (use a fixed test username until then).

#### Story 4: Have my first conversation (Member 3)
**As a player, I want to talk to a character and pick one of two responses, so that my choices change my stats.**

- **Done when:** a Talk button on the game screen opens a short scripted conversation with the Shawarma Lady (a greeting and two response options); choosing one applies a stat change and the stats panel updates; the conversation text comes from `dialogues.json`.
- **Builds:** `NPC`, `DialogueNode`, `DialogueOption`; `JsonDialogueDataAccessObject`; the talk use case; `DialogueView`. No locations, time blocks or LLM yet.
- **Depends on:** Story 2 (`Outcome` and `GameState.apply`). This story sets the pattern every later action follows: build an `Outcome`, apply it, refresh the view.

**Phase 1 demo:** sign up → log in → New Game → see Day 1 stats → talk to the Shawarma Lady and watch a stat change → Save → quit → log in → Load → same stats → Log out.

### Phase 2: Core loop

*Goal: the game has a world, a clock and an ending. A full week can be played with only walking, items and talking.*

#### Story 5: Move around campus (Member 1)
**As a player, I want to choose which campus building to go to, so that I can see where I am and spend energy to get around.**

- **Done when:** a map shows the five buildings; selecting one moves me there, costs 5 Energy and shows my current location; a new game starts at Residence; I cannot travel without enough Energy; a closed building (Bahen on Day 7, Exam Hall outside Days 3 and 6) is greyed out on the map, shows the reason when clicked, and costs nothing.
- **Builds:** `Location`; `locations.json` and its DAO; the navigate use case; `MapView`, `LocationView`.
- **Depends on:** Story 2. Opening days are tested against a fixed day until Story 8 makes days advance.

#### Story 6: Pick up and use an item (Member 2)
**As a player, I want to pick up a free item where I'm standing and use it later, so that I can recover my stats when I need to.**

- **Done when:** the Residence offers a free Coffee; picking it up puts it in an inventory panel (maximum 5 items); Use applies its effect (Coffee: Energy +20, Sanity −5) and removes it; a full inventory or an already-taken pickup shows a message and changes nothing; saves also store the inventory.
- **Builds:** `Item`, `Inventory`; `items.json` and its DAO; collect and use use cases; `InventoryPanel`; the `inventory_items` table.
- **Depends on:** Story 2; Story 5 for locations (use a fake location until it merges); Story 3 for saving.

#### Story 7: Talk to whoever is here (Member 3)
**As a player, I want to talk to the character who is at my current building, so that exploring the map leads to different conversations.**

- **Done when:** the Shawarma Lady is at the Food Trucks and the Stressed TA at Bahen, each with a small branching scripted conversation; the Talk button appears only where someone is; each conversation uses one time block and is refused when none are left; at least one response gives the player an item.
- **Builds:** characters placed through `Location.npcIds`, multi-node dialogue trees, `start(npcId)` and `choose(optionId)` in the talk use case, the Talk button in `LocationView`.
- **Depends on:** Story 4; Story 5 for locations; Story 6 for the item reward; Story 8 for time blocks (`Outcome.timeBlocksUsed` is already in the contract, so this can be built before it merges).

#### Story 8: Survive a week (Member 4)
**As a player, I want to end my day and move on to the next, and to win or lose at the end of the week, so that the game has stakes and a finish line.**

- **Done when:** each day has 3 time blocks shown on screen; talking uses one; when they run out, or I click End Day, the day ends (sleep: Energy +20), the day number goes up, blocks reset, I return to Residence and pickups reset; after Day 7, Academic Survival ≥ 60 shows a win screen, otherwise a lose screen; any of Energy, Sanity or Academic Survival reaching 0 loses immediately; the game autosaves at the end of each day.
- **Builds:** `GameState.startNextDay`, `GameStatus` transitions, the end-day use case, `ResultView`, the End Day button, an autosave hook.
- **Depends on:** Story 2; Story 3 for autosave.

**Phase 2 demo:** log in → New Game → walk Residence → Bahen → Food Trucks → pick up Coffee and use it → talk to the NPC at each stop → end the day → play through to a win or loss screen.

### Phase 3: Features

*Goal: the things that make this UofTears and not a generic stat game.*

#### Story 9: See the real weather (Member 1)
**As a player, I want each day to start with the real Toronto weather, so that rain and snow make my week harder.**

- **Done when:** a new game fetches the 7-day forecast from Open-Meteo and stores it in the save; each day shows its weather and temperature; walking costs scale with the weather; the Food Trucks close in snow and extreme temperatures; if the API fails the game uses seeded fallback weather and tells the player; loading a game restores the same forecast.
- **Builds:** `Weather`, `WeatherCondition`; `WeatherDataAccessInterface` with the Open-Meteo and fallback implementations; the day banner; `GameState.effectiveDifficulty(kind)`; `forecast_json` in saves.
- **Depends on:** Stories 2, 3, 5 and 8.

#### Story 10: Review a transcript and past runs (Member 2)
**As a player, I want a day-by-day transcript and a letter grade when my run ends, plus a list of my past runs, so that I can see how my week went.**

- **Done when:** every applied outcome is logged and every day's end-of-day stats are recorded; the result screen opens a transcript table (day, weather, stats, what happened) with a letter grade based on Academic Survival; finished runs are archived; the title screen has a Past Runs list that opens any run's transcript.
- **Builds:** `EventRecord`, `DaySummary`, `RunSummary`; `event_log` and `day_summaries` tables; the view-transcript use case; `TranscriptView`; the Past Runs list.
- **Depends on:** Stories 3 and 8. The weather column shows the day's real weather (a dash for a game saved before Story 9).

#### Story 11: Hear characters in their own voice (Member 3)
**As a player, I want characters to reply in their own voice and react to the weather and my stats, so that conversations feel alive.**

- **Done when:** NPC replies (at most 40 words) are written by an LLM from the character's persona, today's weather, a short stats summary and the option I chose; outcomes still come only from the dialogue tree; with no key, no network, a timeout of about 4 seconds or an invalid response, the scripted line is used and the game never freezes; a typing indicator shows while waiting; keys come from an environment variable or a git-ignored `.env`.
- **Builds:** `NpcDialogueGeneratorInterface` with LLM, scripted and fallback implementations; a background worker and typing indicator in `DialogueView`; a manual test class for the real API.
- **Depends on:** Story 7; Story 9 for the weather context (until then the context says "unknown").

#### Story 12: Race for a Robarts seat (Member 4)
**As a player, I want to play a quick reaction game at Robarts, so that my skill decides whether my academic survival improves.**

- **Done when:** Robarts has a Play button; "Scanning for seats…" shows for a random 1–4 seconds and then a button turns green; clicking measures reaction time against thresholds divided by the effective difficulty (Great ≤ 300 ms, OK ≤ 500 ms); Great: Academic +10, Sanity +5; OK: Academic +5; a miss or early click: Sanity −10, Energy −10 (weather-scaled); it uses one time block; Earplugs (picked up at Robarts) lower the race difficulty by 0.2 for one race.
- **Builds:** `StudySpotInteractor`, `StudySpotView` (the view times the click, the interactor judges it); `Buff`, `consumeBuffs(kind)`; the Earplugs item as data.
- **Depends on:** Stories 5, 6 and 8; Story 9 for weather difficulty (the multiplier is 1.0 until then).

**Phase 3 demo:** log in → New Game → see today's real weather → travel to the Food Trucks → LLM-voiced conversation (and the scripted fallback with the network off) → race at Robarts with Earplugs → finish the week → read the transcript → find the run under Past Runs.

### Phase 4: Extras

*Goal: stories picked from the backlog once the first three phases are in. Phase 4 does not have to be four stories.*

#### Story 13: Sit the Midterm from Hell (Member 3)
**As a player, I want to sit a memory midterm at the Exam Centre, so that how well I remember decides whether my Academic Survival goes up or down.**

- **Done when:** the Exam Centre (open only on Days 3 and 6) has a "Sit the midterm" button; 8 random words show for 15 seconds divided by the effective difficulty (about 17 s on a clear day, 12 s in snow) and then disappear; I type back as many as I can, in any order and any letter case, and submit; 7–8 right: Academic +15, Sanity +5; 4–6 right: Academic +5; 3 or fewer: Academic −10, Sanity −10; it uses one time block and can be sat once per exam day; there is no way to leave once the words are showing; a Cheat Sheet (picked up at Bahen) is used up and keeps 2 of the words on screen while I answer.
- **Builds:** `Midterm`; `MidtermInteractor` with `start()` and `submit(...)`; `MidtermView` (the view runs the countdown, the interactor judges, the same split as Story 12); the word list in `midterm_words.json`; the day the midterm was sat, saved with the game.
- **Depends on:** Stories 5, 6 and 8; Story 9 for `effectiveDifficulty`. It does not need Story 12.

#### Story 14: See who I am and who I am talking to (Member 3)
**As a player, I want to see my own character and the people I talk to, so that the game feels like it is about people and not about four numbers.**

- **Done when:** my character's face is next to my stats on every in-game screen, and its expression follows how I am doing (worn out when Energy is low, frazzled when Sanity is low, worried when Academic Survival is low, cheerful when all is well) with one short thought in my own voice under the day; on the conversation screen the character I am talking to has a face, and what they say is in a speech bubble next to it; the Shawarma Lady and the Stressed TA each have their own look, and a character without one still gets a face.
- **Builds:** `Portrait` (a face drawn in code, so there are no image files), `PortraitLook`, `Portraits` (who looks like what), `SpeechBubble`, `SpeakerPanel` (a face with its bubble); `Mood` and the thought, worked out from the stats in `HudState`.
- **Depends on:** Stories 2 and 4; the theme from the clean-up PR.

#### Story 15: Hear what the week is about before it starts (Member 3)
**As a new player, I want someone to tell me what the game is about before Day 1, so that I know what my stats mean and what I am trying to do.**

- **Done when:** New Game opens an intro in which Sam, my residence don, explains the week in a few short pages (the premise, the four stats and what happens at 0, days and time blocks, the weather, how to win), calling me by my username; I can go forward and back, or skip it; the last page starts the game; the main menu has **How to play**, which opens the same pages and comes back to the menu.
- **Builds:** `IntroPage`; `intro.json` and its DAO; the `view_intro` use case; `IntroView`.
- **Depends on:** Story 14 for the don's face and the speech bubble; Stories 1 and 2.

#### Story 16: Get a note from my don every morning (Member 3)
**As a player, I want a short note from my don on the game screen, so that what to do next comes from a person and not from a rule book.**

- **Done when:** the game screen shows the don with one or two sentences for today: a greeting on Day 1, what is open or closed today and why (the Exam Centre on exam days, the Food Trucks in bad weather), what a walk costs when the weather makes it dearer, and a nudge when a stat is nearly gone or the week is ending with Academic Survival under 60; the note changes when the day or my stats change; the main menu greets me by my username; the win and lose screens end with a line from the don.
- **Builds:** the `don_note` use case (the interactor picks what matters most today); `DonNoteViewModel`; the note on `GameView`.
- **Depends on:** Stories 14 and 15; Stories 5, 8 and 9 for buildings, days and weather.

### Backlog (not yet scoped)

Ideas from the original plan that we will revisit once Phase 3 is merged: the three-round fight with the Shawarma Lady, buying from the Food Trucks shop, unlocking the Bahen lab with a good midterm (the midterm itself is Story 13), the Duo Owl NPC, free-text haggling scored by the LLM, LLM-written professor's comments, a face the player picks for themselves, extra content and sound.

---

## Use Cases

Every use case that changes the game ends by building an **Outcome** (stat effects, items gained/lost, locations unlocked, time blocks used, message) and calling `GameState.apply(outcome)`. That one entity method handles clamping, weather scaling, logging, end-of-day and win/lose, so use cases don't duplicate rules and never call each other.

The use cases below describe the **finished behaviour**. The first version of each is the smaller one defined in its story above.

| Use case | Introduced by | Extended by |
|---|---|---|
| UC9 Sign Up / Log In / Log Out | Story 1 | |
| UC11 Start New Game | Story 2 | Story 9 (weather) |
| UC8 Save & Load | Story 3 | Stories 6, 8, 9 (more data saved) |
| UC4 Talk to an NPC | Story 4 | Stories 7, 11 |
| UC1 Navigate | Story 5 | Story 9 |
| UC2 Collect / UC3 Use Item | Story 6 | Story 12 (buffs) |
| UC12 End Day / Win or Lose | Story 8 | Story 10 |
| UC1b Start Day | Story 8 | Story 9 |
| UC10 View Transcript | Story 10 | |
| UC6 Robarts Study Spot | Story 12 | |
| UC7 Midterm from Hell | Story 13 | |
| UC5 Fight | Backlog | |

### Use Case 11: Start New Game (Member 1)
- **Preconditions:** player is logged in.
- **Main success scenario:** player selects New Game → system creates a game on Day 1 with the starting stats, an empty inventory and the player at Residence → system shows the game screen with the stats panel.
- **Later:** the system also fetches and stores the 7-day forecast (Story 9).

### Use Case 12: End Day / Win or Lose (Member 4)
- **Main success scenario:** the last time block is used, or the player selects End Day → system applies sleep (Energy +20), advances the day, resets time blocks and pickups, moves the player to Residence and autosaves → system shows the new day.
- **Alternate flows:** after Day 7, system compares Academic Survival with 60 and shows win or lose. Any of Energy, Sanity or Academic Survival at 0 ends the game immediately as a loss. The run is archived (Story 10).

### Use Case 1: Navigate to a Location (Member 1)
- **Primary actor:** Player. **Preconditions:** game in progress.
- **Main success scenario:**
  1. Player selects a building on the map.
  2. System validates accessibility (open today? closed by weather? unlocked?) and that the player has enough Energy.
  3. System deducts the travel cost and updates the current location.
  4. System displays the location's description and what is available there.
- **Alternate flows:** 2a. Closed → message and reason, no cost. 2b. Too tired → message. 3a. Energy reaches 0 → game over.

### Use Case 1b: Start Day (Member 4 with Member 1)
1. System takes today's weather from the 7-day forecast (fetched at New Game and stored with the game).
2. System sets difficulty, energy multiplier and closures, resets time blocks to 3, and moves the player to Residence.
3. System shows the day banner, weather and map.
- *Alt:* weather API failed at New Game → fallback pseudo-weather and a notice.

### Use Case 2: Collect or Buy an Item (Member 2)
- **Preconditions:** player is at a location with a pickup or shop.
- **Main success scenario:** player selects an item → system validates (available today, enough Money for shop items, inventory not full: max 5) → system adds it (and deducts Money) → display updates.
- **Alternate flows:** already taken today; too poor; inventory full → message, no change.

### Use Case 3: Use an Item (Member 2)
- **Main success scenario:** player selects an item and clicks Use → system validates (player has it; a buff is not already active) → system applies an instant effect (e.g. Coffee: Energy +20, Sanity −5) or adds a buff → item removed → stats and inventory refresh.

### Use Case 4: Talk to an NPC (Member 3)
- **Preconditions:** player is at the NPC's location and has a time block left.
- **Main success scenario:**
  1. Player selects an NPC.
  2. System shows the greeting and response options (authored in `dialogues.json`; the in-character wording comes from the LLM).
  3. Player picks a response.
  4. System resolves it: another node or a final **Outcome** (stat effects, item given/stolen, location unlocked).
  5. System uses one time block and displays the result.
- **Alternate flows:** 1a. No time blocks left → message. 2a/4a. LLM unavailable or too slow (> ~4 s) or returns invalid output → the scripted line is used instead.
- **Rule:** the LLM only writes flavour text; outcomes come from the authored dialogue tree.

### Use Case 6: Robarts Study Spot Challenge (Member 4)
- **Main success scenario:** "Scanning for seats…" for a random 1–4 s → button turns green → player clicks → system compares reaction time with thresholds divided by effective Difficulty (Great ≤ 300 ms, OK ≤ 500 ms) → applies Outcome.
- **Effects:** *Great:* Academic +10, Sanity +5. *OK:* Academic +5. *Miss:* Sanity −10, Energy −10 (weather-scaled).
- **Alt:** clicking before green is a false start = miss ("Snooze you lose").

### Use Case 7: Midterm from Hell (Member 3)
- **Main success scenario:** player at the Exam Centre clicks Sit the midterm → system checks the game (in progress, at the Exam Centre, not sat today, a time block left) → system picks 8 random words and a time to memorise them (15 s ÷ effective difficulty) → the words show, then disappear → player types what they remember and submits → system counts the matches, builds one Outcome (stat effects by score, one time block, the Cheat Sheet lost if carried) and applies it → the result shows; if that was the day's last time block the next day begins.
- **Alternatives:** already sat today / not at the Exam Centre → refused with a message, nothing changes. Cheat Sheet carried → 2 of the words stay visible while answering. A stat reaches 0 → the lose screen.

### Use Case 8: Save & Load Game (Member 2)
Player clicks Save (also automatic at the end of each day) → system writes the game state to the local database in one transaction. Load reads the latest saved run and restores it. On failure the state is unchanged and an error is shown.

### Use Case 9: Sign Up / Log In / Log Out (Member 4)
Player enters username/password → system creates or authenticates a local account (salted password hash) → title screen (New Game / Load Game / Past Runs / Log out). Log out returns to the login screen.

### Use Case 10: View Transcript (Member 2)
After a run ends (or from Past Runs) → system loads the run's day summaries and event log → displays a day-by-day table (weather, stats, what happened) and a final report card with a letter grade based on Academic Survival → a finished run is stored in the run history.

### Backlog use cases
- **UC5 Fight an NPC:** a three-round Strike / Block / Haggle bout against the Shawarma Lady, won with at least two round wins; difficulty and buffs apply.

Full descriptions: [docs/readme-versions/README_v0.md](docs/readme-versions/README_v0.md).

---

## Minimal Viable Product (MVP)

The MVP is the end of Phase 3: twelve stories merged and the Phase 3 demo running.

| Team Member | Phase 1 | Phase 2 | Phase 3 | Co-owns (integration point) |
|-------------|---------|---------|---------|-----------------------------|
| Member 1 | S2 New game and stats | S5 Move around campus | S9 Real weather | Items at locations (M2); days and unlocks (M4) |
| Member 2 | S3 Save and load | S6 Pick up and use an item | S10 Transcript and past runs | NPC rewards (M3); user table (M4) |
| Member 3 | S4 First conversation | S7 Talk to whoever is here | S11 LLM voices | Difficulty and buffs (M4) |
| Member 4 | S1 Sign up, log in, log out | S8 Survive a week | S12 Robarts race | Days and unlocks (M1); user table (M2) |

After the MVP, Phase 4 adds S13 Midterm from Hell (Member 3).

Longer reasoning, risks and the presentation split: [docs/PROJECT_SUMMARY.md](docs/PROJECT_SUMMARY.md).

---

## Entities

Plain Java; no Swing, JSON, SQL or API dependencies. Entities appear in the phase where they are first needed:

| Phase | Entities |
|---|---|
| 1 | Player, StatEffects, Outcome, GameState, GameStatus, User, NPC, DialogueNode, DialogueOption |
| 2 | Location, Item, Inventory |
| 3 | Weather, WeatherCondition, Buff, EventRecord, DaySummary, RunSummary |
| 4 | Midterm |

- **Player:** `energy, sanity, academicSurvival` (0–100), `money` (≥ 0); `applyEffects(StatEffects)`, `isOutOfStat()`.
- **StatEffects:** `energyDelta, sanityDelta, academicDelta, moneyDelta`; `withEnergyLossScaled(double)`.
- **Weather / WeatherCondition:** CLEAR, CLOUDY, RAIN, SNOW, EXTREME_TEMP; `temperatureC`; `getDifficulty()`, `getEnergyLossMultiplier()`, `closes(Location)`.
- **Location:** `id, name, description, openDays, closedInBadWeather, requiresUnlock, npcIds, challengeIds, pickupItemIds, shopPrices`.
- **Item / Buff / Inventory:** item has `id, name, description, instantEffects, buff`; buff has `ChallengeKind appliesTo` (REACTION, MEMORY, FIGHT) and `difficultyDelta`; inventory holds up to 5 items.
- **NPC / DialogueNode / DialogueOption:** NPC has `id, name, persona, startNodeId` (where it stands comes from `Location.npcIds`); node has `text, options`; option has `text` and either `nextNodeId`, a final `Outcome`, or `fightOpponentId`.
- **Outcome:** `effects, itemsGained, itemsLost, unlockedLocationIds, timeBlocksUsed, newLocationId, message`. Immutable; built with `Outcome.Builder` (unset parts default to no effect, empty lists, 0 blocks, `null` location = stay put, empty message).
- **GameState:** `day, timeBlocksLeft, player, forecast, inventory, activeBuffs, currentLocationId, unlockedLocationIds, pickedUpToday, eventLog, daySummaries`. Methods: `apply(Outcome) → GameStatus` (IN_PROGRESS, DAY_ENDED, WON, LOST), `effectiveDifficulty(kind)`, `consumeBuffs(kind)`, `startNextDay()`.
- **EventRecord / DaySummary / RunSummary:** a logged event (`day, source, message, effects`); an end-of-day snapshot (`day, weather, stats`); a finished run (`result, daysSurvived, finalStats, gradeLetter`).
- **User:** `username, passwordHash`.

---

### Skeleton contract (Story 2)

Merged in the Story 2 skeleton PR. Build your story against these; if you need to change one, say so in your PR and update this section.

**Entities (implemented now)**

| Class | What you can rely on |
|---|---|
| `StatEffects` | Immutable deltas `(energy, sanity, academic, money)`; `StatEffects.NONE`. |
| `Player` | `createNew()` = 100 / 100 / 50 / $50. `applyEffects(StatEffects)` clamps Energy, Sanity, Academic Survival to 0–100 and Money to ≥ 0. `isOutOfStat()` is true when Energy, Sanity or Academic Survival is 0 (Money 0 is not a loss). |
| `Outcome` | See above. Every use case that changes the game builds one. |
| `GameState` | `startNew()` = Day 1 of `TOTAL_DAYS` (7) at `START_LOCATION_ID` (`"residence"`). `apply(Outcome) → GameStatus`: applies effects, moves the player if `newLocationId != null`, sets `LOST` when a stat hits 0; once `WON`/`LOST` it ignores further outcomes. Time blocks, items, weather, logging and end-of-day are added to `apply` by later stories without changing its signature. |
| `GameStatus` | `IN_PROGRESS, DAY_ENDED, WON, LOST`. |

**Shared use case interface**

```java
package use_case;
public interface GameStateDataAccessInterface {
    void saveGameState(GameState gameState);  // replaces the current game
    GameState getGameState();                 // null before New Game
}
```

Implemented by `data_access.InMemoryGameStateDataAccessObject`. Interactors get the current game from it, call `apply(outcome)`, and never call each other. In tests, use your own small fake (see `NewGameInteractorTest`).

**Shared interface adapters and views**

- `interface_adapter.ViewModel<T>`: base class with `getViewName()`, `getState()/setState(T)`, `firePropertyChanged()` / `firePropertyChanged(String)` and `addPropertyChangeListener(...)`. The default property name is `"state"`.
- `ViewManagerModel`: its state is the card name on screen. To switch screens, call `show(viewName)`.
- `interface_adapter.hud.HudViewModel` / `HudState`: `day, totalDays, energy, sanity, academicSurvival, money`. **Every presenter whose use case changes stats updates this view model**, and `view.StatsPanel` redraws itself. Use `showStats(energy, sanity, academicSurvival, money)` (or the longer one that also takes the day and the time blocks) so the day and the weather are kept, and `showError(message)` for the game's error popup. A presenter that can end the game calls `ResultViewModel.showFinishedGame(...)` and then shows the result card. Later stories add fields here (time blocks in Story 8). The current location is shown by the map (Story 5), not the HUD.
- `view.GameView` (card `"game"`) holds the `StatsPanel` at the top; later stories fill its centre.
- `view.TitleView` (card `"title"`) is the main menu: New Game, Load Game, Past Runs and Log out.
- `app.AppBuilder`: each story adds its own `addXView()` and `addXUseCase()` methods and chains them in `Main`. Add views before the use cases that need them.

**Use case: `use_case/new_game/`**: `NewGameInputBoundary.execute(NewGameInputData)` → `NewGameInteractor` (creates the game with `GameState.startNew()`, saves it, presents it) → `NewGameOutputBoundary.prepareSuccessView(NewGameOutputData)` → `NewGamePresenter` (fills `HudViewModel`, switches to `"game"`). `NewGameInputData` is empty for now; Story 1 adds the username.

### Talking to characters (Stories 4 and 7)

Story 4 added the first conversation. Story 7 put characters at their buildings and let conversations branch. Story 11 (next section) lets an LLM write the replies.

**Entities (implemented now)**

| Class | What you can rely on |
|---|---|
| `NPC` | `id, name, startNodeId` and a list of nodes. `getNode(nodeId)` returns the node or `null`; `getStartNode()` is where every conversation begins. Where a character stands is **not** stored here: each `Location` lists its `npcIds` (see `locations.json`), so there is one source of truth. `persona` arrives with Story 11. |
| `DialogueNode` | `id, text` (what the character says) and its options. `getOption(optionId)` returns the option or `null`. |
| `DialogueOption` | `id, text` (the words on the button), an `Outcome` and a `nextNodeId`. If `leadsToAnotherNode()` is true the conversation continues at `nextNodeId` and the `Outcome` is not used. Otherwise the option ends the conversation and its `Outcome` is applied. |

**Content: `src/main/resources/dialogues.json`**

```json
{
  "npcs": [
    {
      "id": "stressed_ta",
      "name": "Stressed TA",
      "startNodeId": "greeting",
      "nodes": [
        {
          "id": "greeting",
          "text": "What the character says.",
          "options": [
            {
              "id": "ask_for_help",
              "text": "A response that keeps the conversation going",
              "nextNodeId": "help"
            },
            {
              "id": "ask_if_okay",
              "text": "A response that ends the conversation",
              "message": "What happens when the player picks it.",
              "energy": 0, "sanity": 5, "academic": 0, "money": 0,
              "itemsGained": ["protein_bar"]
            }
          ]
        },
        { "id": "help", "text": "...", "options": [] }
      ]
    }
  ]
}
```

- An option with `nextNodeId` leads to that node and changes nothing.
- Any other option ends the conversation. `message`, the four stat changes and `itemsGained` are optional (they default to an empty message, 0 and no items).
- A whole conversation costs **one time block**, however many nodes it goes through. Only the option that ends it uses the block.
- To put a character somewhere, add their id to that building's `npcIds` in `locations.json`. Adding a character or a response means editing these files only, with no code change. A test checks that every id in `npcIds` has a conversation and that no `nextNodeId` points to a missing node.

Right now the Shawarma Lady is at the Food Trucks and the Stressed TA is at Bahen.

**Use case: `use_case/talk_to_npc/`**: `TalkToNpcInputBoundary` has four methods.

- `lookAround()`: finds the characters at the player's building and presents them (`prepareNpcsHereView`) so the screen can show a Talk button for each. It never fails; with no game or nobody around the list is empty.
- `start(StartTalkInputData)`: presents the character's greeting and options (`prepareDialogueView`). Refused if the character is not at the player's building or there is no time block left. Changes nothing in the game.
- `choose(ChooseOptionInputData)`: finds the option by `npcId, nodeId, optionId`. If it leads to another node, that node is presented (`prepareDialogueView` again). If it ends the conversation, its `Outcome` goes to `GameState.apply` and the message and new stats are presented (`prepareResultView`). A response that costs more money than the player has is refused.
- `leave()`: goes back to the game screen (`prepareGameView`).

Anything that goes wrong (no game, game already over, character somewhere else, unknown option, not enough money) goes to `prepareFailView(message)` and changes nothing. Characters come from `DialogueDataAccessInterface.getNpc(npcId)`, implemented by `data_access.JsonDialogueDataAccessObject`; buildings come from the shared `LocationDataAccessInterface`.

**Screens**

- `interface_adapter.talk_to_npc.NpcsHereViewModel` / `NpcsHereState`: the ids and names of the characters at the player's building.
- `view.TalkPanel`: one "Talk to the ..." button per character in `NpcsHereState`, and nothing when nobody is around. `GameView` and `LocationView` each have one (`addTalkPanel`). `AppBuilder` calls `lookAround()` every time `HudViewModel` fires a new `HudState`, which is the same way the map keeps itself up to date.
- `interface_adapter.talk_to_npc.DialogueViewModel` / `DialogueState`: who is talking, what they said, the options, and after the last choice the result message. It fires `"state"` to redraw and `"error"` to show an error message.
- `view.DialogueView` (card `"dialogue"`) shows the `StatsPanel`, the speech and one button per option, then a Back button once the conversation has ended.

**Item rewards:** an option's `itemsGained` are read into its `Outcome` (the TA's protein bar is the first one), but `GameState.apply` does not store items yet. They will reach the player's inventory when Story 6 adds it; nothing else in the talk use case needs to change.

### LLM-voiced replies (Story 11)

Every time the player picks a response, the character's reply is written by a **dialogue generator**. With an API key that is an LLM; without one, or whenever the LLM fails, it is the scripted line from `dialogues.json`. The greeting is always scripted so a conversation opens instantly.

**The one rule:** the generator only chooses the *words*. Which node comes next, and what the `Outcome` does to the player, were already decided by the dialogue tree before the generator is asked. The LLM cannot change a price, hand out an item or skip a time block.

**Use case layer (`use_case/talk_to_npc/`)**

| Class | What you can rely on |
|---|---|
| `NpcDialogueGeneratorInterface` | `String generate(NpcDialogueRequest)`. Returns the line to show, or throws `NpcDialogueException` if it has no usable line. |
| `NpcDialogueRequest` | What the generator is told: `npcName`, `persona`, `weather`, `playerSummary` (day and the four stats, after the outcome), `playerChoice` (the words on the button) and `scriptedLine`. |
| `TalkToNpcInteractor` | Takes an optional generator as its last constructor argument. With `null`, or if the generator throws, the scripted line is used. `weather` is `"unknown"` (`TalkToNpcInteractor.WEATHER_UNKNOWN`) until Story 9 adds real weather; **Story 9 only needs to pass the real weather text here.** |

`NPC` now has a `persona` (an optional `"persona"` string per character in `dialogues.json`). The game rules never read it; it is only sent to the LLM.

**Data access (`data_access/`)**

| Class | What it does |
|---|---|
| `ScriptedNpcDialogueGenerator` | Returns the scripted line. Cannot fail. |
| `LlmNpcDialogueGenerator` | Asks an OpenAI GPT model for the line (see API Usage). Throws `NpcDialogueException` on any problem: no internet, bad key, rate limit, refusal, a reply that is not `{"reply": "..."}`, or a reply over 40 words (`NpcReplyParser`). |
| `FallbackNpcDialogueGenerator` | Wraps two generators (Decorator pattern). Tries the first with a time limit and uses the second if the first is slow, throws or returns nothing. It logs why, for whoever is running the game. |
| `LlmApiKey` | Finds the key: the `LLM_API_KEY` environment variable first, then an `LLM_API_KEY=...` line in a `.env` file. |

`AppBuilder` puts them together: with a key, `Fallback(Llm, Scripted)` with a 4-second limit; with no key, just `Scripted`, and the LLM is never contacted.

**Not freezing the window**

- `view.DialogueView` shows "… is thinking of what to say" and calls `controller.choose(...)` from a `SwingWorker`, so the wait happens on a background thread.
- `interface_adapter.talk_to_npc.SwingThreadTalkToNpcPresenter` wraps the real `TalkToNpcPresenter` and moves every call back onto Swing's thread, because only that thread may change what is on screen. The real presenter is unchanged.

**Testing**

- `mvn test` needs no key and no internet. `LlmNpcDialogueGeneratorTest` starts a small pretend LLM server on the local machine and checks both what we send and how we cope with good answers, errors, refusals, bad JSON and slow replies.
- To try the real LLM, set up a key and run `manual.TryTheLlm` (in `src/test/java`) by hand. It is not a JUnit test, so `mvn test` never runs it.

### Moving around campus (Story 5)

**Entity: `entity.Location`**: `id, name, description, openDays, closedInBadWeather, npcIds, pickupItemIds`. `isOpenOn(day)` is true on the open days (an empty set means every day). `closedReason(day)` returns a message for the player, e.g. "Exam Hall is closed today. It is only open on Days 3 and 6.", or `null` when open. `closedInBadWeather` is used by Story 9 (`GameState.closedReason(location)` adds the weather to the open days); `npcIds` and `pickupItemIds` are there for Stories 7 and 6. `GameState.travelEnergyCost()` is what a walk costs: 5 (`BASE_TRAVEL_ENERGY`), scaled by the weather since Story 9.

**Content: `src/main/resources/locations.json`**: the five buildings, in map order. Location ids for other stories to use: `residence`, `robarts`, `bahen`, `food_trucks`, `exam_hall`.

```json
{ "locations": [
  { "id": "exam_hall", "name": "Exam Centre", "description": "What the player reads on arrival.",
    "openDays": [3, 6], "closedInBadWeather": false, "npcIds": [], "pickupItemIds": [] }
] }
```

**Data access:** `use_case.LocationDataAccessInterface` (`getLocation(id)`, `getAllLocations()`) is shared by every use case that needs buildings; `data_access.JsonLocationDataAccessObject` implements it.

**Use case: `use_case/navigate/`**: `NavigateInputBoundary` has two methods.

- `execute(NavigateInputData(locationId))`: refuses, at no cost, when there is no game in progress, the building is unknown, it is closed today, or Energy is below the travel cost (`prepareFailView(message)`). Clicking the building the player is already in is not a walk: it opens that building's screen again for free (`energySpent` is 0 and the screen says "You are already here."). Otherwise it applies an `Outcome` (Energy −cost, `moveTo(locationId)`) and presents the arrival (`prepareSuccessView(NavigateOutputData)`). Walking does not use a time block. Walking with exactly enough Energy drops it to 0 and loses the game; that loss is autosaved.
- `showMap()`: presents every building with today's closures and where the player is (`prepareMapView(MapOutputData)`).

**Screens**

- `interface_adapter.navigate.MapViewModel` / `MapState` (fires `"state"` to redraw, `"error"` for a refused walk) and `view.MapView`, which fills the centre of `GameView`. Closed buildings are greyed out but clickable, so the player is told why. The map asks `showMap()` again whenever the HUD changes (new game, load, new day, a walk).
- `interface_adapter.navigate.LocationViewModel` / `LocationState` and `view.LocationView` (card `"location"`): the building's name, description and "Back to map". **Stories 6, 7, 12 and 13 add their buttons here** (pick up, talk, race for a seat, sit the midterm), each as its own small panel that is also on the game screen.
- `NavigatePresenter` updates `HudViewModel` after a walk, and shows the result screen if the walk lost the game.
- `AppBuilder.addNavigateUseCase()` builds all of this; call it after `addPersistenceUseCases()` so the autosave is available.

### Real weather (Story 9)

**Entities:** `entity.WeatherCondition` (`CLEAR`, `CLOUDY`, `RAIN`, `SNOW`, `EXTREME_TEMP`, each with the difficulty and energy-loss multiplier from the weather table) and `entity.Weather` (a condition plus the day's low and high in °C). Build one with `Weather.of(sky, lowC, highC)`: a low below −15 °C or a high above 30 °C makes it `EXTREME_TEMP`. `weather.closes(location)` is true in snow or extreme temperatures for buildings with `closedInBadWeather` (the Food Trucks). `describe()` gives the player's text, e.g. "Rain, 3 to 11 °C".

**`GameState`** holds the week's forecast (`setForecast`, `getForecast`; day *N* uses entry *N* − 1) and is the one place the weather rules live:

- `getWeatherToday()`: today's weather, or `null` for a game saved before Story 9. With no weather every rule behaves like a cloudy day.
- `travelEnergyCost()`: 5 × the energy-loss multiplier, rounded (clear/cloudy 5, rain 6, snow/extreme 8).
- `closedReason(location)`: the building's open days first, then the weather, e.g. "Food Trucks is closed today because of the weather (snow)." Navigate uses this for walks and the map.
- `effectiveDifficulty(kind)`: the weather's difficulty (clear 0.9 … snow 1.3), never below 0.5. **Story 12** lowers it with buffs for that `kind`; the race should read difficulty from here.

**Data access:** `use_case.WeatherDataAccessInterface.getForecast(days)` throws `WeatherUnavailableException` when it can't deliver. `data_access.OpenMeteoWeatherDataAccessObject` is the real forecast (Java's built-in `HttpClient` + org.json, 4-second time limit); `data_access.FallbackWeatherDataAccessObject` makes up a believable week, seeded with today's date, and never fails.

**Use case:** `NewGameInteractor` asks for the real forecast, and on any failure (or fewer than 7 days) uses the fallback and adds a notice to `NewGameOutputData`. New Game now runs on a background thread (`NewGameController.executeInBackground`) so the window doesn't freeze while the forecast loads; `SwingThreadNewGamePresenter` moves the presenter's updates back onto Swing's thread.

**Screens:** `HudState` carries the week's forecast as text and shows today's entry, so every presenter that copies the HUD state keeps the right weather as days pass. `StatsPanel` has a **Weather** row; made-up weather is marked "(made up)" with the reason as a tooltip.

**Saves:** the forecast is stored in `game_saves.forecast_json` (`data_access.ForecastJson`), so a loaded game keeps its week. Older saves, or a forecast that can't be read, load with no weather.

**Other stories use it too:** the transcript's Weather column (Story 10) stores `getWeatherToday().describe()` for each day, and the LLM request (Story 11) carries the same text. Both fall back (a dash, `WEATHER_UNKNOWN`) for a game that has no forecast.

### Midterm from Hell (Story 13)

**Entity: `entity.Midterm`** is one sitting: the 8 words on the paper and the rules for marking. `countRecalled(answers)` ignores order, letter case and repeats; `getMissedWords(answers)` lists what was left out. The numbers live here as constants: `WORD_COUNT` 8, `BASE_SECONDS` 15, `GREAT_SCORE` 7, `PASS_SCORE` 4. `Midterm.secondsToMemorize(difficulty)` is 15 ÷ difficulty, rounded and never under 5 (clear 17 s, cloudy 15 s, rain 13 s, snow 12 s). `Midterm.effectsFor(score)` gives the stat changes:

| Score | Result | Effects |
|---|---|---|
| 7–8 | Great | Academic +15, Sanity +5 |
| 4–6 | Pass | Academic +5 |
| 0–3 | Fail | Academic −10, Sanity −10 |

**`GameState`** remembers the day the midterm was last sat (`markMidtermSat()`, `hasSatMidtermToday()`), so there is one midterm per exam day. It needs no reset at the end of the day: when the day number moves on, the remembered day no longer matches.

**Content: `src/main/resources/midterm_words.json`** is the word list, `{"words": ["recursion", "syllabus", ...]}`. Every word must be a single word (answers are split on spaces and commas). Add as many as you like; a paper is 8 picked at random.

**Use case: `use_case.midterm.MidtermInteractor`**

- `lookAround()`: is the player at the Exam Centre (location id `exam_hall`) in a game that is still going, and has today's midterm been sat? The "Sit the midterm" button is drawn from this.
- `start()`: refuses with a message if there is no game, the game is over, the player is somewhere else, today's midterm has been sat, or no time block is left. Otherwise it shuffles the word list (with the `Random` it was given, so tests can fix the paper), takes 8 words, and works out the time from `gameState.effectiveDifficulty("midterm")`. With a Cheat Sheet in the inventory, the first 2 words are sent along to stay on screen. Nothing in the game changes yet.
- `submit(words, answers)`: checks the same things again, marks the paper, and builds **one** `Outcome` (the effects for the score, one time block, source `"midterm"`, the Cheat Sheet lost if it was carried). It marks the midterm as sat and calls `GameState.apply`, then autosaves if that ended the day or the game, the same as a conversation. The words come back in the input data, so the interactor keeps nothing between the two calls.
- `leave()`: back to the game screen.

**Screens**

- `MidtermPanel` is the "Sit the midterm" button. Like `TalkPanel`, there is one on the game screen and one on the location screen, both listening to `MidtermEntryViewModel`. After the midterm it shows "You have sat today's midterm." instead.
- `MidtermView` has three steps: the words with a countdown, the answer box with **Hand in**, and the result with **Leave the Exam Centre**. The view runs the clock (a Swing `Timer`) and the interactor does the marking, the same split as Story 12. There is no Back button until the result is up.
- `MidtermController.submit` cuts the typed text into words (spaces, new lines, commas or semicolons). `MidtermPresenter` updates the HUD, adds "You missed: ..." to the result, and goes to the win or lose screen if the midterm ended the game.
- `AppBuilder.addMidtermUseCase()` builds all of this; call it after `addPersistenceUseCases()` and `addNavigateUseCase()`.

**Saves:** the day the midterm was sat is stored in `game_saves.midterm_sat_on_day` (0 = never), so loading a save does not hand out a second paper. Older saves load as "never sat".

**Transcript:** the result goes through `GameState.apply` like everything else, so Story 10 logs it with no extra code, e.g. "You sat the Midterm from Hell and remembered 5 of the 8 words. Not pretty, but it is a pass."

**The Cheat Sheet** was taken out of the game for a while because nothing used it. This story brings it back (`items.json`, and as a pickup at Bahen in `locations.json`), since the midterm is its use. `MidtermContentTest` fails if it goes missing again.

**The Cheat Sheet is not a buff.** It is handled here as a plain rule (carried means 2 words stay visible, then it is taken away), so it has no "Use" button: the inventory only names it. It could become a `Buff` for the `"midterm"` kind one day, like the Earplugs are for the race; `effectiveDifficulty("midterm")` is already where the time comes from.

### Items on screen (Story 6)

**Use cases:** `use_case/collect_item/` and `use_case/use_item/`, both behind `interface_adapter.item.ItemController` and `ItemPresenter`.

- `CollectItemInteractor.lookAround()` describes what the player is carrying and what can still be picked up here today. Something already taken today is left out, so its "Pick up" button goes away. `execute(itemId)` refuses an item that is not at this building, was already taken today, or does not fit (the inventory holds 5).
- `UseItemInteractor.execute(itemId)` applies the item's stat effects, gets its buff ready (the Earplugs) and removes it. An item with neither effect nor buff, like the Cheat Sheet, is refused with its description. A second item with the same kind of buff is refused while the first is still waiting, so only one pair of Earplugs counts in a race.
- Both hand the screens `use_case.ItemOutputData` (`id, name, description, usable`), so **no view looks an item up itself**.

**Screens:** `InventoryPanel` and `PickupPanel`, one of each on the game screen and on the location screen, listening to `InventoryViewModel` and `PickupViewModel`. A usable item is a "Use" button; one that works on its own is only named. The inventory row also says what just happened ("You picked up Coffee.").

### Race for a Robarts seat (Story 12)

**Entity: `entity.Buff`** is a `kind` and a `difficultyModifier`. An item can carry one in `items.json` (`"buffKind": "study_spot", "difficultyModifier": -0.2` for the Earplugs). `GameState.addBuff`, `getBuffModifier(kind)` and `consumeBuffs(kind)` keep the ones that are ready, and `effectiveDifficulty(kind)` adds them to the weather's difficulty (never below 0.5). They are saved in `game_saves.buffs_json`.

**Use case: `use_case.study_spot.StudySpotInteractor`**, shaped like the midterm:

- `lookAround()`: is the player at Robarts (`ROBARTS_ID`) in a game that is still going? The "Race for a seat" button is drawn from this.
- `start()`: opens the race screen, or refuses with a message. Nothing in the game changes yet.
- `execute(reactionTime, earlyClick)`: judges the click. On a normal day 300 ms or less is **Great** (Academic +10, Sanity +5), 500 ms or less is **OK** (Academic +5), and anything slower or an early click is a **Miss** (Sanity −10, Energy −10 scaled by the weather). Both limits are divided by `effectiveDifficulty("study_spot")`. It uses one time block, uses up the Earplugs' buff, and autosaves if that ended the day or the game.
- `leave()`: back to the game screen.

**Screens:** `StudySpotPanel` is the "Race for a seat" button (one on the game screen, one on the location screen, both listening to `StudySpotEntryViewModel`). `StudySpotView` runs the timers: a random 1 to 4 second wait, then the button turns green and the click is timed. The view measures and the interactor judges. `AppBuilder.addStudySpotUseCase()` builds all of this; call it after `addPersistenceUseCases()` and `addNavigateUseCase()`.

### Look and feel (`view.Theme`)

Every screen gets its colours, fonts and parts from `view.Theme`, so the look is changed in one file:

- `Theme.primaryButton(text)`, `button(text)` and `dangerButton(text)` make a `RoundButton` (the one main action of a screen, an ordinary action, and one that throws work away).
- `Theme.title`, `heading`, `label`, `note` and `errorLabel` make text; `card()` is a white panel with a thin outline; `readOnlyText()` is a wrapping text area that never reads its text as HTML.
- `StatBar` is a stat's coloured bar (red at 20 or lower) and `Chip` is a small tag (weather, money, an item with no button).
- `Theme.install()` is called once by `Main`, before any screen is built, so text boxes, tables and popups look the same on every computer.

**A new screen should not call `new JButton` or pick a colour**; ask `Theme` instead.

### Faces and speech bubbles (Story 14)

Nobody in the game is a picture file. `view.Portrait` draws a face in a round frame with Java 2D, from a `PortraitLook` (skin, hair, clothes and background colours, one of four hair styles, glasses or not, and the expression the character usually has). Everything is measured in hundredths of the portrait's size, so the same drawing works at 58 pixels next to the stats and larger on the conversation screen.

- **Who looks like what** is in `view.Portraits.lookFor(characterId)`. The player (`Portraits.PLAYER_ID`), the don (`Portraits.DON_ID`), the Shawarma Lady and the Stressed TA have their own looks, under the same ids as in `dialogues.json`. **A new character needs nothing**: a look is put together from their id, so they always come out the same. To give them their own face, add a line to `lookFor`.
- **Expressions** come from `interface_adapter.hud.Mood`: `CHEERFUL`, `OKAY`, `WORN_OUT`, `FRAZZLED`, `WORRIED`. The eyes, eyebrows and mouth change with it.
- **The player's mood** is worked out in `HudState.getMood()`: a stat at 30 or lower decides it (Energy is worn out, Sanity is frazzled, Academic Survival is worried, and the lowest wins when several are low); with Energy and Sanity at 70 or more and Academic Survival at 60 or more the player is cheerful; otherwise okay. `HudState.getThought()` is one line in the player's voice for that mood. `StatsPanel` shows both, so every presenter that updates the HUD also updates the face.
- **`SpeechBubble`** is a rounded box with a tail, and **`SpeakerPanel`** is a face with its bubble. `DialogueView` uses one for the character being talked to. When the conversation is over the text is what happened, not something said, so the bubble loses its tail (`setSpoken(false)`).

### The intro (Story 15)

Before Day 1, Sam, the residence don, explains the week in six short pages. The same pages are behind **How to play** on the main menu.

**Content: `src/main/resources/intro.json`**. Rewrite the intro here; no code changes. `{name}` is replaced by the player's username.

```json
{ "guideName": "Sam, your residence don",
  "pages": [ { "title": "Welcome to UofT", "text": "Hey {name}! I'm Sam, your residence don. ..." } ] }
```

**Entity: `entity.IntroPage`** (`title`, `text`). **Data access:** `use_case.view_intro.IntroDataAccessInterface` (`getGuideName()`, `getPages()`, always at least one page), implemented by `data_access.JsonIntroDataAccessObject`, which leaves out a page with no text and refuses a file with no pages.

**Use case: `use_case.view_intro.ViewIntroInteractor`**

- `execute(ViewIntroInputData(beforeNewGame))`: reads the pages, puts the username in (or "there" if nobody is logged in) and presents them. `beforeNewGame` says why the intro was opened, so the screen knows what its last button does.
- `leave()`: back to the main menu.

**Screens**

- `IntroView` (card `"intro"`) shows the don with one page in a speech bubble, **Back** and **Next**, and "2 of 6". The view only turns the pages. Opened from New Game it has **Skip intro**, and the last page's button is **Start my week**, which calls `NewGameController.executeInBackground(...)`, the same call the menu used to make. Opened from How to play, the last button is **Back to menu**.
- `TitleView`'s **New Game** opens the intro when it has a `ViewIntroController`; without one (the app built without this story) it starts the game directly, as before.
- `AppBuilder.addIntroUseCase()` builds all of this; call it after `addNewGameUseCase()`.

### The don's note (Story 16)

Above the map, Sam says one or two sentences about what matters most right now. It is written again every time the stats panel is refreshed.

**Use case: `use_case.don_note.DonNoteInteractor.lookAround()`** only reads the game. It picks the first of these that applies:

1. **A stat at 30 or lower** (the lowest, if several are): a warning that says which one, why it matters, and what to do. For Energy it includes what a walk costs today.
2. **Day 6 or 7 with Academic Survival under 60**: how many days are left and what is needed.
3. **Otherwise, today**: a greeting (Day 1 and Day 7 have their own), then what is different about the day. A building that is open on fewer than half the days is pointed out when it is open (the Exam Centre). One that is usually open is pointed out when it is shut, with the weather named if that is why (the Food Trucks in snow). Then what a walk costs if the weather makes it dearer, or that it is a clear day.

With no game, or a game that is over, the note is empty and the panel hides itself. The output says whether the note is a warning, and `DonNotePanel` gives the don a worried or a cheerful face to match. `AppBuilder.addDonNoteUseCase()` builds all of this.

**Two more places the player is spoken to:**

- The main menu says "Good to see you, alice." `TitleView.greetWhoeverLogsIn(loginViewModel)` listens for the username the login presenter already stores.
- The result screen ends with a line from the don. `ResultState.forFinishedGame(...)` picks it together with the message (`WON_DON_LINE`, `STAT_ZERO_DON_LINE`, `LOW_ACADEMIC_DON_LINE`), so every presenter that can end the game gets it for free.

## API Usage

**API Name:** Open-Meteo (weather forecast, free, no API key)

**Documentation:** https://open-meteo.com/en/docs

**How it is used in the program:**
- When a new game starts, one request fetches the 7-day Toronto forecast (St. George campus: lat 43.6629, lon −79.3957): `daily=weather_code,temperature_2m_max,temperature_2m_min`, `timezone=America/Toronto`. Game day *N* uses forecast day *N*; the forecast is stored with the save.
- WMO weather codes are mapped to our `WeatherCondition` (0–1 clear; 2–3, 45, 48 cloudy; 51–67, 80–82, 95–99 rain; 71–77, 85–86 snow). Extreme temperatures override.
- Accessed through `WeatherDataAccessInterface` (use case layer) implemented by `OpenMeteoWeatherDataAccessObject` (Java's built-in `HttpClient` + org.json, so no new dependency), with a `FallbackWeatherDataAccessObject` for offline play. The request has a 4-second time limit and runs off the UI thread.
- **Status:** *in use since Story 9. See [Real weather (Story 9)](#real-weather-story-9).*

**API Name:** OpenAI API (Chat Completions), called with Java's built-in `HttpClient` + org.json like the weather API, so no extra dependency. Requires a key, supplied via the `LLM_API_KEY` environment variable or a git-ignored `.env` file.

**Documentation:** https://platform.openai.com/docs/api-reference/chat

**How it is used in the program:**
- NPC replies in Talk to an NPC (UC4). Each time the player picks a response, one request is sent to the Chat Completions API (`POST /v1/chat/completions`) with the character's name and persona, a short summary of the day and the player's stats, the response the player picked, and the scripted line for that moment. Today's weather is added once Story 9 provides it.
- The model is `gpt-6-luna`, the smallest and cheapest model in OpenAI's current GPT-6 family. The replies are one short line and the player is waiting, so speed matters most. The model name is one constant in `LlmNpcDialogueGenerator`.
- The response is asked for as JSON `{"reply": "..."}` using the API's structured output option (`response_format` with a strict JSON schema), and `NpcReplyParser` still checks it: a missing, empty or over-40-word reply is rejected.
- The LLM never decides outcomes. `NpcDialogueGeneratorInterface` has an LLM implementation and a scripted implementation; `FallbackNpcDialogueGenerator` uses the scripted line on a timeout (4 seconds), any error, a refusal, invalid output or a missing key.
- Calls run off the UI thread (`SwingWorker` in `DialogueView`).
- Because everything goes through `NpcDialogueGeneratorInterface`, switching to a different provider later means writing one new class.
- **Status:** *built in Story 11 (Member 3). The automatic tests use a pretend server, so the game and `mvn test` work with no key. The real API has been tried with `manual.TryTheLlm` and answers in about one to two seconds. It first used the Claude API and was switched to OpenAI, which only changed `LlmNpcDialogueGenerator` and its test.*

**Persistence:** local SQLite database (`org.xerial:sqlite-jdbc`) in `data/uofteart.db`; see Design Diagrams → Database.

---

## Design Diagrams

### UI Design (Java Swing)

One `JFrame` with a `CardLayout`; `ViewManager` shows the card named in `ViewManagerModel` (same pattern as the course login example). In-game screens show a shared `StatsPanel` (the day, weather, time blocks left, money and a `StatBar` for each of Energy, Sanity and Academic Survival) and an `InventoryPanel`, driven by view models that every presenter updates. All screens are styled through `view.Theme` (see "Look and feel"). The mockups below are the original plan; the built screens follow the same layout with the stats in a strip along the top.

```
LOGIN                         TITLE
+----------------------+      +--------------------------+
| UofTears             |      |        UofTears          |
| Username [_________] |      |      [ New Game ]        |
| Password [_________] |      |      [ Load Game ]       |
| [Log in] [Sign up]   |      |      [ Past Runs ]       |
+----------------------+      |      [ Log out ]         |
                              +--------------------------+
MAP VIEW
+---------------------------------------------------------------+
| Day 3/7  Blocks 3   E[#######---] $35  S[#####-----] A[###---] |
+--------------------------------------------+------------------+
| Rain, 4 °C  Difficulty x1.15 (energy x1.2) | Inventory        |
|   [Bahen]            [Robarts]             |  Coffee   [Use]  |
|        [Residence]   [Food Trucks]         |  Earplugs [Use]  |
|                      [Exam Centre-closed]  |  [Save]          |
|  (walking costs 6 Energy today)            |                  |
+--------------------------------------------+------------------+

LOCATION VIEW (Robarts)               DIALOGUE VIEW
+----------------------------------+  +----------------------------------+
| StatsPanel                       |  | StatsPanel                       |
| "Silence. Rows of glazed eyes."  |  | Shawarma Lady (LLM):             |
| [Pick up Earplugs]               |  | "Snow AND you're broke? Ten bucks|
| [Play: Find a Seat]              |  |  or walk, kid."                  |
| [Back to map]                    |  | ( ) Pay full price  ( ) Haggle   |
+----------------------------------+  |                        [Choose]  |
                                      +----------------------------------+
ROBARTS RACE                         TRANSCRIPT (report card)
+------------------------------+  +---------------------------------+
| GRAB IT! (green button)      |  | Day Weather  E   S   A   $      |
|                              |  |  1  Clear   90  95  55  45      |
|                              |  |  2  Rain    70  80  60  30  ... |
|                              |  | Grade: B   (Academic 72)        |
+------------------------------+  +---------------------------------+
```

- Timed behaviour (Robarts delay) uses `javax.swing.Timer`; the **view measures time**, the **interactor decides the outcome**.
- Network calls (weather, LLM) and database access run off the UI thread in a `SwingWorker`; presenters update view models on the Event Dispatch Thread.
- Views talk only to controllers and listen (`PropertyChangeListener`) to view models. Presenters never reference views.
- Randomness is injected (`RandomProvider`) so tests are deterministic.

### UML Class Diagram

PlantUML source will be kept in `docs/class-diagram.puml`. Package layout (dependencies point inward):

```
entity/            Player, StatEffects, Weather, WeatherCondition, Location, Item, Buff, Inventory,
                   NPC, DialogueNode, DialogueOption, Outcome, GameState, GameStatus,
                   EventRecord, DaySummary, RunSummary, Midterm, User
use_case/
  new_game/ navigate/ collect_item/ use_item/ talk_to_npc/ end_day/ study_spot/ midterm/
  save_game/ load_game/ view_transcript/ login/ signup/ logout/
  (each with Input/OutputBoundary, InputData, OutputData, Interactor)
  DAO interfaces: WeatherDataAccessInterface, LocationDataAccessInterface, ItemDataAccessInterface,
    DialogueDataAccessInterface, NpcDialogueGeneratorInterface, MidtermWordDataAccessInterface,
    SaveGameDataAccessInterface, TranscriptDataAccessInterface, UserDataAccessInterface,
    GameStateDataAccessInterface, RandomProvider
interface_adapter/ per use case: Controller, Presenter, State, ViewModel; ViewManagerModel, HudViewModel, InventoryViewModel
data_access/       OpenMeteoWeatherDataAccessObject, FallbackWeatherDataAccessObject,
                   LlmNpcDialogueGenerator, ScriptedNpcDialogueGenerator, FallbackNpcDialogueGenerator,
                   Json{Location,Item,Dialogue,MidtermWord}DataAccessObject,
                   SqliteConnectionProvider, SchemaInitializer, SqliteGameDataAccessObject, SqliteUserDataAccessObject,
                   InMemoryGameStateDataAccessObject
view/              LoginView, SignupView, TitleView, GameView, MapView, LocationView, DialogueView,
                   StudySpotView, MidtermView, TranscriptView, ResultView, StatsPanel, InventoryPanel,
                   the Talk/Pickup/StudySpot/Midterm button panels, Theme, RoundButton, StatBar, Chip
app/               Main, AppBuilder (dependency injection)
```

### Story 3 — Save Management Enhancements

Story 3 stores one SQLite snapshot per run in `data/uofteart.db`. A new playthrough has its own run ID, and saving a loaded playthrough updates that same run. The first save accepts an optional name. Later saves keep the name and refresh the last-saved time.

**Load Game** opens **Saved Games**, ordered newest first. Select a run to preview its day and four stats, then load it or delete its snapshot with confirmation. Deletion retains the underlying run record. List, load, and delete queries are scoped to the current username. The current build uses Story 3's temporary profile while Story 1 is on its own branch.

`SaveGameDataAccessInterface` exposes save, list, selected load, and delete operations. The existing Save and Load interactors handle gameplay snapshots. `ManageSavesInteractor` handles the list and deletion. The schema upgrade adds `save_name` and `saved_at` to `game_saves` and preserves existing snapshots.

Run `app.Main` in VS Code and use the existing Save and Load buttons. Run `mvn clean test` from the repository root. See the [persistence guide](docs/story-3-persistence.md) for the full demo and account integration details.

### Database (SQLite)

| Table | Key columns | Arrives in |
|---|---|---|
| `users` | `username` PK, `password_hash`, `salt` | Story 1 / 3 |
| `runs` | `run_id` PK, `username`, `status`, `days_survived`, final stats, `grade_letter`, `started_at`, `finished_at` | Story 3 (finished-run fields: Story 10) |
| `game_saves` | `run_id` PK, `day`, 4 stats, `current_location_id`, `saved_order`, `save_name`, `saved_at`. Later columns include `time_blocks_left`, `forecast_json`, `midterm_sat_on_day`, `buffs_json`, `unlocked_json`, `picked_up_today_json`. | Story 3 (more columns in Stories 5, 6, 8, 9, 12) |
| `inventory_items` | `run_id`, `slot`, `item_id` | Story 6 |
| `event_log` | `id`, `run_id`, `day`, `source`, `message`, 4 stat deltas | Story 10 |
| `day_summaries` | `run_id`, `day`, `weather`, end-of-day stats | Story 10 |

Story 3 writes the run and snapshot in one transaction. SQLite tests use temporary database files so they can verify reopening the database. See [Story 3 persistence and account integration](docs/story-3-persistence.md) for the shared schema and startup wiring.

### Sequence Diagrams

Use Case 1 – Navigate (Story 5):
```plantuml
@startuml
actor Player
Player -> MapView : click "Food Trucks"
MapView -> NavigateController : execute(locationId)
NavigateController -> NavigateInteractor : execute(inputData)
NavigateInteractor -> GameStateDataAccessInterface : getGameState()
NavigateInteractor -> LocationDataAccessInterface : getLocation(id)
NavigateInteractor -> GameState : canAccess(location) / energy check
alt closed or too tired
  NavigateInteractor -> NavigatePresenter : prepareFailView(message)
else open
  NavigateInteractor -> GameState : apply(Outcome: travel cost, new location)
  NavigateInteractor -> NavigatePresenter : prepareSuccessView(outputData)
  NavigatePresenter -> LocationViewModel : setState / firePropertyChanged
  NavigatePresenter -> HudViewModel : update stats
end
LocationViewModel --> MapView : property change -> ViewManagerModel shows LocationView
@enduml
```

Use Case 4 – Talk to an NPC, LLM with fallback (Story 11):
```plantuml
@startuml
actor Player
Player -> DialogueView : choose "Haggle"
DialogueView -> TalkController : choose(optionId)
TalkController -> TalkInteractor : choose(inputData)
TalkInteractor -> DialogueDataAccessInterface : getOption(optionId)
TalkInteractor -> NpcDialogueGeneratorInterface : generate(request: persona, stats, choice, scripted line)
alt LLM answers in time
  NpcDialogueGeneratorInterface --> TalkInteractor : reply written by the LLM
else timeout / error / invalid
  NpcDialogueGeneratorInterface --> TalkInteractor : the scripted line
end
TalkInteractor -> GameState : apply(Outcome)  (if option is final)
TalkInteractor -> TalkPresenter : presentReply(outputData)
TalkPresenter -> DialogueViewModel : setState / firePropertyChanged
@enduml
```

Sequence diagrams for the remaining use cases follow the same pattern and will be added by their story owners.

---

## Docs

Everything beyond this README lives in [docs/](docs/):

```
docs/
  PROJECT_SUMMARY.md        reasoning, risks, TA questions, presentation split
  TeamContract.md           team norms and communication
  readme-versions/
    README_v0.md            original template-based spec
    README_v1.md            roadmap version (snapshot of this file)
  class-diagram.puml        PlantUML class diagram (to be added)
```

This README is the single source of truth for scope, stories and ownership. When it changes meaningfully, add a new snapshot to `docs/readme-versions/`.

---

## How to Run

1. Requires JDK 17 or newer and Maven. `pom.xml` compiles with `release 17` and uses JUnit 5 (Surefire 3.2.5). Java 17 is still to be confirmed with the TA.
2. Clone the repository and open it in IntelliJ (or run `mvn compile`).
3. Weather needs no key. For LLM-written NPC replies, each of us uses our own OpenAI API key: copy `.env.example` to `.env` and paste the key after `LLM_API_KEY=` (or set an `LLM_API_KEY` environment variable). `.env` is git-ignored. Without a key the game uses the scripted dialogue. To check a key works, run `manual.TryTheLlm`.
4. Run `app.Main`. Choose **New Game** to see the Day 1 stats, or **Load Game** to resume. The game screen has **Save Game**, **Load Game**, and the conversation button. The database file `data/uofteart.db` is created automatically on first run.
5. Run tests with `mvn test` (no network or key needed).

---

## Notes

- **Process:** feature branch + Pull Request for every story, reviewed by a teammate (rotation: M1→M2→M3→M4→M1). PRs that change the design update this README.
- **Testing:** every interactor is tested with in-memory fakes, a fixed `RandomProvider`, fake weather and fake LLM; DAO tests use in-memory SQLite. Goal: full coverage.
- **Design points to justify in the presentation:** use cases never call each other (shared `Outcome` + `GameState.apply`); everything external is behind an interface owned by the use case layer; content is data (JSON) for Open/Closed; Observer, Dependency Injection/Factory, Strategy, Decorator (LLM fallback).
- **Security note:** passwords are stored as salted hashes, which is adequate for a course project but not production-grade. API keys are never committed.
- **Risks:** weather or LLM unavailable → fallbacks; merge conflicts on `GameState` → Story 2 skeleton first; scope → twelve small stories before any backlog item.
