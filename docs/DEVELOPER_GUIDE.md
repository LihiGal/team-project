# UofTears developer guide

This is the technical companion to the [README](../README.md). The README says **what** the game does; this file says **how the code is put together**, story by story, for whoever has to change it next.

It was part of the README until the README was rewritten for readers who do not know the code. Nothing was dropped: the sections below are the same text, moved here. The README as it was before the move is archived in [readme-versions/README_v2.md](readme-versions/README_v2.md).

**Contents**

- [How we work](#how-we-work-through-the-roadmap) and the [dependency map](#dependency-map)
- [Skeleton contract (Story 2)](#skeleton-contract-story-2)
- [Talking to characters (Stories 4 and 7)](#talking-to-characters-stories-4-and-7) and [LLM-voiced replies (Story 11)](#llm-voiced-replies-story-11)
- [Moving around campus (Story 5)](#moving-around-campus-story-5) and [Real weather (Story 9)](#real-weather-story-9)
- [Midterm from Hell (Story 13)](#midterm-from-hell-story-13), [Items on screen (Story 6)](#items-on-screen-story-6), [Race for a Robarts seat (Story 12)](#race-for-a-robarts-seat-story-12)
- [Look and feel](#look-and-feel-viewtheme), [Faces and speech bubbles (Story 14)](#faces-and-speech-bubbles-story-14), [The intro (Story 15)](#the-intro-story-15), [The don's note (Story 16)](#the-dons-note-story-16)
- [Saving and loading (Story 3)](#saving-and-loading-story-3) and the [database tables](#database-tables)

---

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

---

### Saving and loading (Story 3)

Story 3 stores one SQLite snapshot per run in `data/uofteart.db`. A new playthrough has its own run ID, and saving a loaded playthrough updates that same run. The first save accepts an optional name. Later saves keep the name and refresh the last-saved time.

**Load Game** opens **Saved Games**, ordered newest first. Select a run to preview its day and four stats, then load it or delete its snapshot with confirmation. Deletion retains the underlying run record. List, load, and delete queries are scoped to the current username.

`SaveGameDataAccessInterface` exposes save, list, selected load, and delete operations. The existing Save and Load interactors handle gameplay snapshots. `ManageSavesInteractor` handles the list and deletion. The schema upgrade adds `save_name` and `saved_at` to `game_saves` and preserves existing snapshots.

Run `app.Main` in VS Code and use the existing Save and Load buttons. Run `mvn clean test` from the repository root.

### Database tables

The schema is created, and upgraded for older database files, by `data_access.SchemaInitializer`. The README has the same tables as a diagram.

| Table | Columns | Since |
|---|---|---|
| `users` | `username` PK, `password_hash`, `salt` | Story 1 |
| `runs` | `run_id` PK, `username`, `status`, `started_at`; for a finished run also `days_survived`, the four final stats, `grade_letter`, `finished_at` | Story 3 (finished-run columns: Story 10) |
| `game_saves` | `run_id` PK, `day`, the four stats, `current_location_id`, `saved_order`, `save_name`, `saved_at`, `remaining_time_blocks`, `buffs_json`, `forecast_json`, `midterm_sat_on_day` | Story 3 (more columns in Stories 8, 9, 12 and 13) |
| `inventory_items` | `run_id`, `slot`, `item_id` | Story 6 |
| `picked_up_today` | `run_id`, `item_id` | Story 6 |
| `event_log` | `id`, `run_id`, `day`, `source`, `message`, four stat deltas | Story 10 |
| `day_summaries` | `run_id`, `day`, `weather`, end-of-day stats | Story 10 |

The run and its snapshot are written in one transaction. SQLite tests use temporary database files, so they can check that reopening the database gives the same game back.
