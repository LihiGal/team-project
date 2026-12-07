<h1 align="center">UofTears: Survive the Semester</h1>

<p align="center">
  <em>One week at the University of Toronto. Four stats. Real Toronto weather.<br>
  Get to the end of Day 7 with your grades, and your sanity, intact.</em>
</p>

<p align="center">
  <img src="docs/images/game.png" alt="The game screen: your stats, a note from your don, the campus map, your inventory" width="860">
</p>

<p align="center">
  <a href="#team-information">Team</a> ·
  <a href="#project-description">Description</a> ·
  <a href="#user-stories">User stories</a> ·
  <a href="#use-cases">Use cases</a> ·
  <a href="#minimal-viable-product-mvp">MVP</a> ·
  <a href="#entities">Entities</a> ·
  <a href="#api-usage">APIs</a> ·
  <a href="#design-diagrams">Diagrams</a> ·
  <a href="#how-to-run">How to run</a> ·
  <a href="#notes">Notes</a>
</p>

---

## Team Information

### Team Members

| Member | GitHub | Looks after | User stories |
|---|---|---|---|
| **Zixi** | [lingzixi101-maker](https://github.com/lingzixi101-maker) | The campus, getting around it, and the weather | 2, 5, 9 |
| **Lihi** | [LihiGal](https://github.com/LihiGal) | Items, saving and loading, the transcript | 3, 6, 10 |
| **Abdul** | [A-Fatir](https://github.com/A-Fatir) | Characters, conversations and the LLM, the midterm | 4, 7, 11, 13, 14, 15, 16 |
| **Fion** | [yanenli](https://github.com/yanenli) | Accounts, the rules of the week, the Robarts race | 1, 8, 12 |

---

## Project Description

### Domain

**A single-player survival game with mini-games, built in Java Swing.**

You are a first-year student at the University of Toronto with one job: get through the week. You have **Energy**, **Sanity**, **Academic Survival** and **Money**. Every day you decide where to walk, who to talk to and which challenge to take on, and every one of those choices moves your stats up or down.

Two things make it UofTears and not a generic stat game:

- **The weather is real.** Each game starts by fetching the actual 7-day Toronto forecast. Rain and snow make every walk cost more and every challenge harder, and on the worst days the Food Trucks do not open at all.
- **The characters talk back.** The Shawarma Lady and the Stressed TA answer in their own voice, written on the spot by an LLM that knows the weather and how you are doing. What your choice *does* is always decided by the game, never by the LLM.

Your game is saved in a local database, so you can stop and pick it up later, and every finished week is kept with a day-by-day transcript and a letter grade.

#### How a week works

```mermaid
flowchart LR
    A["Morning<br/>Today's real weather<br/>sets the rules"] --> B["Walk to a building<br/>costs Energy"]
    B --> C["Do something there<br/>talk, race, sit the midterm<br/>uses 1 of 3 time blocks"]
    C --> D{"Time blocks<br/>left?"}
    D -- yes --> B
    D -- no --> E["Sleep at Residence<br/>Energy +20"]
    E --> F{"Was that<br/>Day 7?"}
    F -- no --> A
    F -- yes --> G{"Academic Survival<br/>60 or more?"}
    G -- yes --> W["You survived<br/>the semester"]
    G -- no --> L["Game over"]
```

If Energy, Sanity or Academic Survival ever reaches **0**, the week ends on the spot.

#### A look at the game

| | |
|:---:|:---:|
| <img src="docs/images/intro.png" alt="The intro" width="420"><br>**Before Day 1**, Sam, your residence don, explains the week | <img src="docs/images/dialogue-llm.png" alt="A conversation" width="420"><br>**Talk to people.** This reply was written by the LLM |
| <img src="docs/images/race.png" alt="The Robarts race" width="420"><br>**Race for a seat at Robarts.** Click the moment it turns green | <img src="docs/images/midterm.png" alt="The midterm" width="420"><br>**The Midterm from Hell.** Memorise eight words before they vanish |
| <img src="docs/images/location.png" alt="A building" width="420"><br>**Every building** has its own things to do and to pick up | <img src="docs/images/result.png" alt="The win screen" width="420"><br>**Make it to the end** and your don has the last word |

#### The rules at a glance

| | Starts at | You lose if it hits | What it is for |
|---|---|---|---|
| **Energy** | 100 | 0 | Walking costs it. Sleep, coffee and food bring it back. |
| **Sanity** | 100 | 0 | Bad conversations and bad races cost it. |
| **Academic Survival** | 50 | 0 | The one that wins the week: **60 or more after Day 7**. |
| **Money** | $50 | (cannot go below 0) | Buys shawarma. |

<table>
<tr><td valign="top">

**The weather**

| Today is | Challenges are | A walk costs |
|---|---|---|
| Clear | a little easier | 5 Energy |
| Cloudy | normal | 5 Energy |
| Rain | harder | 6 Energy |
| Snow | much harder | 8 Energy |
| Below −15 °C or above 30 °C | much harder | 8 Energy |

Snow and extreme temperatures also **close the Food Trucks**.

</td><td valign="top">

**The campus**

| Building | What is there | Open |
|---|---|---|
| Residence | Coffee to pick up; where you sleep | Always |
| Robarts Library | The race for a seat; Earplugs | Always |
| Bahen Centre | The Stressed TA; a Cheat Sheet | Days 1 to 6 |
| Food Trucks | The Shawarma Lady | Not in snow or extreme temperatures |
| Exam Centre | The Midterm from Hell | Days 3 and 6 only |

</td></tr>
</table>

| Item | Where you get it | What it does |
|---|---|---|
| Coffee | Residence | Energy +20, Sanity −5 |
| Protein Bar | A gift from the Stressed TA, if you ask how they are | Energy +10 |
| Earplugs | Robarts Library | Your next race for a seat is easier |
| Cheat Sheet | Bahen Centre | Two of the midterm's words stay on screen. It is confiscated afterwards. |

You can carry five items, and each one can be picked up once a day.

#### Everyone has a face

Nobody in the game is a picture file: every face is drawn by the program. Yours changes with how the week is going, so you can tell at a glance when something is running low.

<p align="center">
  <img src="docs/images/faces.png" alt="The player in five moods, and the three characters" width="700">
</p>

---

## User Stories

Sixteen stories in four phases. In the first three phases each of us owned one story per phase, so all four of us were always building in parallel. The **MVP is the end of Phase 3** (Stories 1 to 12).

| Phase | What the player can do at the end of it | Stories |
|---|---|---|
| **1. A game exists** | Sign up, log in, start a game, see their stats, have one conversation, save and load | 1 to 4 |
| **2. A world with rules** | Walk around campus, pick up and use items, talk to whoever is there, and win or lose a week | 5 to 8 |
| **3. What makes it UofTears** | Play in real weather, hear characters in their own voice, race for a seat, read a transcript | 9 to 12 |
| **4. Extras** | Sit the midterm, see faces, get an intro and a daily note from their don | 13 to 16 |

### Phase 1: A game exists

#### User Story 1: Sign up, log in and log out (Fion)
**As a player, I want to sign up, log in and log out, so that the game knows who I am.**

*Done when:* a new username and password makes an account; a username that is taken or a wrong password is refused with a message; logging out goes back to the login screen; accounts are still there after the game is closed and opened again.

#### User Story 2: Start a new game and see my stats (Zixi)
**As a player, I want to start a new game and see my four stats and the day, so that I know where I stand at the start of the week.**

*Done when:* New Game opens the game on Day 1 of 7 with Energy 100, Sanity 100, Academic Survival 50 and $50; the stats never go below 0 or above 100.

#### User Story 3: Save and load my game (Lihi)
**As a player, I want to save my game and load it again later, so that I do not lose my progress when I close the game.**

*Done when:* Save stores my game under my account, with a name if I give it one; Load shows my saved games and brings back the one I pick exactly as it was; saving the same game again updates it and does not make a copy; I can delete a save; with nothing saved I am told so.

#### User Story 4: Have my first conversation (Abdul)
**As a player, I want to talk to a character and choose how to respond, so that my choices change my stats.**

*Done when:* I can start a conversation, read what the character says and pick a response; my stats change because of what I picked, and I can see that they did.

### Phase 2: A world with rules

#### User Story 5: Move around campus (Zixi)
**As a player, I want to choose which building to walk to, so that I can decide where to spend my day.**

*Done when:* a map shows the five buildings and where I am; walking to one moves me there and costs Energy; I cannot walk without enough Energy; a building that is closed today is greyed out, tells me why when I click it, and costs nothing.

#### User Story 6: Pick up and use an item (Lihi)
**As a player, I want to pick up an item where I am standing and use it later, so that I can recover when I need to.**

*Done when:* a building's item can be picked up once a day and goes into my inventory of up to five; using it applies its effect and it is gone; a full inventory is refused with a message; my inventory is saved with my game.

#### User Story 7: Talk to whoever is here (Abdul)
**As a player, I want to talk to the character at the building I am in, so that exploring the map leads to different conversations.**

*Done when:* the Shawarma Lady is at the Food Trucks and the Stressed TA is at Bahen, each with a conversation that branches; I can only talk where somebody is; a conversation uses one time block; at least one response gives me an item.

#### User Story 8: Survive a week (Fion)
**As a player, I want to end my day and start the next, and to win or lose at the end of the week, so that the game has stakes and a finish line.**

*Done when:* each day has three time blocks; when they run out, or when I choose to end the day, I sleep, get Energy back and wake up at Residence on the next day; after Day 7 I win with Academic Survival of 60 or more and lose otherwise; a stat at 0 loses at once; the game saves itself at the end of every day.

### Phase 3: What makes it UofTears

#### User Story 9: See the real weather (Zixi)
**As a player, I want each day to have the real Toronto weather, so that rain and snow make my week harder.**

*Done when:* a new game gets the real 7-day forecast; each day shows its weather and temperature; walking costs more in bad weather and the Food Trucks close in the worst of it; with no internet the game makes weather up and says that it did; a loaded game has the same forecast it was saved with.

#### User Story 10: Review a transcript and past runs (Lihi)
**As a player, I want a day-by-day transcript and a letter grade when my week ends, and a list of my past weeks, so that I can see how I did.**

*Done when:* everything that happens is recorded; the end of a game opens a table of each day's weather, stats and events with a letter grade; finished weeks are kept; the main menu lists my past runs and opens the transcript of any of them.

#### User Story 11: Hear characters in their own voice (Abdul)
**As a player, I want characters to reply in their own voice and react to the weather and to how I am doing, so that conversations feel alive.**

*Done when:* a character's reply is written for that moment, in character, and can mention the weather and my state; what my response does to my stats is the same whoever wrote the words; if the reply is not ready in about four seconds, or cannot be written at all, I get the scripted line and the game never freezes.

#### User Story 12: Race for a Robarts seat (Fion)
**As a player, I want to play a quick reaction game at Robarts, so that my skill decides whether my Academic Survival improves.**

*Done when:* Robarts has a race; after a random wait of one to four seconds a button turns green and my click is timed; a fast click is Great (Academic +10, Sanity +5), a slower one is OK (Academic +5), and a slow or early one is a Miss (Sanity −10, Energy −10); bad weather makes the limits tighter; Earplugs make one race easier; a race uses one time block.

### Phase 4: Extras

#### User Story 13: Sit the Midterm from Hell (Abdul)
**As a player, I want to sit a memory midterm at the Exam Centre, so that how well I remember decides whether my Academic Survival goes up or down.**

*Done when:* on Days 3 and 6 the Exam Centre has a midterm; eight words show for about fifteen seconds (less in bad weather) and then disappear; I type back as many as I can in any order; seven or eight right is Academic +15 and Sanity +5, four to six is Academic +5, fewer is Academic −10 and Sanity −10; a Cheat Sheet keeps two words on screen and is taken away afterwards; there is one midterm per exam day.

#### User Story 14: See who I am and who I am talking to (Abdul)
**As a player, I want to see my own character and the people I talk to, so that the game feels like it is about people and not about four numbers.**

*Done when:* my face is next to my stats on every screen and its expression follows how I am doing, with one short thought in my own voice; the character I am talking to has a face and what they say is in a speech bubble; a character added later still gets a face.

#### User Story 15: Hear what the week is about before it starts (Abdul)
**As a new player, I want someone to tell me what the game is about before Day 1, so that I know what my stats mean and what I am trying to do.**

*Done when:* New Game opens an intro in which Sam, my residence don, explains the week in a few short pages and calls me by my name; I can go forward and back, or skip it; the last page starts the game; the main menu has How to play, which shows the same pages.

#### User Story 16: Get a note from my don every morning (Abdul)
**As a player, I want a short note from my don on the game screen, so that what to do next comes from a person and not from a rule book.**

*Done when:* the game screen shows one or two sentences from Sam about what matters most right now: a greeting, what is open or closed today and why, what the weather does to a walk, or a warning when a stat is nearly gone or the week is ending with my grades too low; the main menu greets me by name; the win and lose screens end with a word from Sam.

---

## Use Cases

Thirteen use cases, in the order a player meets them. The **actor is always the Player**.

| # | Use case | Owner | From story |
|---|---|---|---|
| 1 | [Sign up, log in and log out](#use-case-1-sign-up-log-in-and-log-out) | Fion | 1 |
| 2 | [Start a new game](#use-case-2-start-a-new-game) | Zixi | 2, 9 |
| 3 | [Read the intro](#use-case-3-read-the-intro) | Abdul | 15 |
| 4 | [Walk to a building](#use-case-4-walk-to-a-building) | Zixi | 5, 9 |
| 5 | [Pick up an item](#use-case-5-pick-up-an-item) | Lihi | 6 |
| 6 | [Use an item](#use-case-6-use-an-item) | Lihi | 6, 12 |
| 7 | [Talk to a character](#use-case-7-talk-to-a-character) | Abdul | 4, 7, 11 |
| 8 | [Race for a Robarts seat](#use-case-8-race-for-a-robarts-seat) | Fion | 12 |
| 9 | [Sit the Midterm from Hell](#use-case-9-sit-the-midterm-from-hell) | Abdul | 13 |
| 10 | [End the day, and win or lose the week](#use-case-10-end-the-day-and-win-or-lose-the-week) | Fion | 8 |
| 11 | [Save and load a game](#use-case-11-save-and-load-a-game) | Lihi | 3 |
| 12 | [Read a transcript and past runs](#use-case-12-read-a-transcript-and-past-runs) | Lihi | 10 |
| 13 | [Get a note from the don](#use-case-13-get-a-note-from-the-don) | Abdul | 16 |

### Use Case 1: Sign up, log in and log out

- **Main flow**
  1. The player chooses Sign Up and enters a username and a password twice.
  2. The system creates the account and returns to the login screen.
  3. The player enters the username and password and chooses Login.
  4. The system opens the main menu and greets the player by name.
  5. The player chooses Log out, and the system returns to the login screen.
- **Alternative flows**
  - The username is taken, a box is empty, or the two passwords differ: the system says so and no account is made.
  - The username or password is wrong: the system says so and stays on the login screen.

### Use Case 2: Start a new game

- **Precondition:** the player is logged in.
- **Main flow**
  1. The player chooses New Game (and reads or skips the intro, Use Case 3).
  2. The system fetches the 7-day Toronto forecast.
  3. The system creates a game on Day 1 with the starting stats, an empty inventory and the player at Residence.
  4. The system shows the game screen with today's weather.
- **Alternative flows**
  - The forecast cannot be fetched within a few seconds: the system makes up a week of weather, marks it "(made up)" and starts the game anyway.

### Use Case 3: Read the intro

- **Main flow**
  1. The player chooses New Game.
  2. The system shows the first page of the intro, in which the don greets the player by name.
  3. The player goes forward and back through the pages.
  4. On the last page the player chooses Start my week, and the system starts the game (Use Case 2).
- **Alternative flows**
  - The player chooses Skip intro on any page: the system starts the game at once.
  - The player opens the intro from How to play on the main menu: the last page returns to the menu and nothing is started.

### Use Case 4: Walk to a building

- **Precondition:** a game is in progress.
- **Main flow**
  1. The player chooses a building on the map.
  2. The system checks that the building is open today and that the player has enough Energy.
  3. The system takes the cost of the walk from the player's Energy and moves them.
  4. The system shows the building: its description and what can be done there.
- **Alternative flows**
  - The building is closed (not open today, or shut by the weather): the system says why and nothing is charged.
  - The player does not have enough Energy: the system says so and suggests ending the day.
  - The walk takes the player's Energy to 0: the game is over.
  - The player chooses the building they are already in: the system shows it again at no cost.

### Use Case 5: Pick up an item

- **Precondition:** the player is at a building that has something to pick up.
- **Main flow**
  1. The player chooses Pick up for an item.
  2. The system checks that it has not been taken today and that there is room for it.
  3. The system adds it to the inventory and says so. The item cannot be picked up again until tomorrow.
- **Alternative flows**
  - The inventory already holds five items: the system says so and nothing changes.

### Use Case 6: Use an item

- **Main flow**
  1. The player chooses Use on an item in their inventory.
  2. The system applies the item's effect (for example Coffee: Energy +20, Sanity −5) and removes it.
  3. The stats and the inventory on screen change.
- **Alternative flows**
  - The item prepares the player for a challenge (Earplugs): nothing changes yet, and the next race is easier.
  - The player already has one of those ready: the second is kept for later.
  - The item works by itself (the Cheat Sheet): it has no Use button.
  - Using the item takes a stat to 0: the game is over.

### Use Case 7: Talk to a character

- **Precondition:** the player is at the character's building.
- **Main flow**
  1. The player chooses to talk to the character.
  2. The system shows the character and what they say, with the responses the player can give.
  3. The player picks a response.
  4. The system works out what that response does. The character's reply is written for this moment, in their own voice.
  5. If the conversation goes on, the system shows the reply and the next responses, and the flow returns to step 3.
  6. Otherwise the system applies the result (stat changes, perhaps an item), uses one time block, and shows what happened.
- **Alternative flows**
  - The reply cannot be written in time, or at all: the scripted line is shown. The result of the response is the same either way.
  - The response costs money the player does not have: the system says so and the player can pick again.
  - The result takes a stat to 0: the game is over.
  - That was the day's last time block: the next day begins.

### Use Case 8: Race for a Robarts seat

- **Precondition:** the player is at Robarts Library.
- **Main flow**
  1. The player chooses Race for a seat, then Start.
  2. The system waits a random one to four seconds, then turns the button green.
  3. The player clicks, and the system measures how long that took.
  4. The system judges the click as Great, OK or a Miss. Bad weather makes the limits tighter and Earplugs loosen them.
  5. The system applies the result, uses one time block and shows how it went.
- **Alternative flows**
  - The player clicks before the button turns green: a Miss.
  - The player does not click within two seconds: a Miss.

### Use Case 9: Sit the Midterm from Hell

- **Precondition:** it is Day 3 or Day 6 and the player is at the Exam Centre.
- **Main flow**
  1. The player chooses Sit the midterm.
  2. The system shows eight words and a countdown. Bad weather makes the countdown shorter.
  3. When the time is up the words disappear and the player types the ones they remember.
  4. The player hands the paper in.
  5. The system counts the words the player got (order and capitals do not matter), applies the result and uses one time block.
  6. The system shows the score and the words that were missed.
- **Alternative flows**
  - The player is carrying a Cheat Sheet: two of the words stay on screen, and the Cheat Sheet is taken away afterwards.
  - The player has already sat today's midterm: there is no second paper.

### Use Case 10: End the day, and win or lose the week

- **Main flow**
  1. The player uses their last time block, or chooses End Day.
  2. The system puts the player to sleep (Energy +20), moves them to Residence, starts the next day and saves the game.
  3. The system shows the new day and its weather.
- **Alternative flows**
  - That was Day 7 and Academic Survival is 60 or more: the system shows the win screen.
  - That was Day 7 and Academic Survival is under 60: the system shows the lose screen.
  - At any time, Energy, Sanity or Academic Survival reaches 0: the system shows the lose screen at once.

### Use Case 11: Save and load a game

- **Main flow (save)**
  1. The player chooses Save Game and may give the save a name.
  2. The system stores the whole game under the player's account and confirms it.
- **Main flow (load)**
  1. The player chooses Load Game.
  2. The system lists the player's saved games, newest first, with the day and stats of the one selected.
  3. The player picks one and chooses Load.
  4. The system brings the game back exactly as it was saved: day, stats, location, inventory, weather and time left.
- **Alternative flows**
  - There are no saved games: the system says so.
  - The player chooses Delete: after a confirmation the save is removed.
  - Something goes wrong while saving or loading: the game on screen is unchanged and a message is shown.
  - The player chooses Quit Game: after a confirmation the system returns to the main menu, and progress since the last save is lost.

### Use Case 12: Read a transcript and past runs

- **Main flow**
  1. A game ends and the player chooses View Transcript.
  2. The system shows a table with one row per day (weather, stats, what happened) and a letter grade from A to F based on Academic Survival.
  3. The player opens a day to read everything that happened on it.
- **Alternative flows**
  - From the main menu the player chooses Past Runs: the system lists their finished weeks, and opens the transcript of the one they pick.

### Use Case 13: Get a note from the don

- **Main flow**
  1. A day begins, or something changes during it.
  2. The system works out what matters most right now and shows it as a short note from the don, above the map.
- **What the note says, in order of importance**
  - A stat is nearly gone: which one, why it matters and what to do.
  - It is Day 6 or 7 and Academic Survival is under 60: how many days are left and what is needed.
  - Otherwise: a greeting, what is open or closed today, and what the weather does to a walk.

---

## Minimal Viable Product (MVP)

The MVP is the game at the end of Phase 3: a week that can be played from sign-up to transcript, in real weather, with characters who answer in their own voice.

| Team Member | MVP Use Case | Also built for the MVP |
|-------------|--------------|------------------------|
| **Zixi** | **Use Case 4: Walk to a building**, with the real weather deciding the cost and what is closed | Use Case 2: Start a new game |
| **Lihi** | **Use Case 11: Save and load a game** | Use Cases 5 and 6: Pick up and use an item; Use Case 12: Read a transcript and past runs |
| **Abdul** | **Use Case 7: Talk to a character**, with replies written by the LLM | |
| **Fion** | **Use Case 10: End the day, and win or lose the week** | Use Case 1: Sign up, log in and log out; Use Case 8: Race for a Robarts seat |

Built after the MVP: Use Case 9 (the midterm), Use Case 3 (the intro) and Use Case 13 (the don's note).

---

## Entities

The entities are plain Java. None of them knows about screens, files, the database or the internet.

```mermaid
classDiagram
    direction LR
    class GameState {
        day
        remainingTimeBlocks
        currentLocationId
        status
        apply(Outcome) GameStatus
        startNextDay() GameStatus
        travelEnergyCost() int
        effectiveDifficulty(kind) double
        closedReason(Location) String
    }
    class Player {
        energy
        sanity
        academicSurvival
        money
        applyEffects(StatEffects)
        isOutOfStat() boolean
    }
    class Outcome {
        effects
        itemsGained
        itemsLost
        timeBlocksUsed
        newLocationId
        message
    }
    class StatEffects {
        energyDelta
        sanityDelta
        academicDelta
        moneyDelta
    }
    class Weather {
        condition
        lowC
        highC
        getDifficulty() double
        closes(Location) boolean
    }
    class Location {
        name
        openDays
        closedInBadWeather
        npcIds
        pickupItemIds
    }
    class Inventory {
        itemIds
        isFull() boolean
    }
    class Item {
        name
        effects
        buff
    }
    class Buff {
        kind
        difficultyModifier
    }
    class NPC {
        name
        persona
        nodes
    }
    class DialogueNode {
        text
        options
    }
    class DialogueOption {
        text
        outcome
        nextNodeId
    }

    GameState "1" *-- "1" Player
    GameState "1" *-- "1" Inventory
    GameState "1" o-- "7" Weather : forecast
    GameState "1" o-- "0..*" Buff : ready to use
    GameState ..> Outcome : applies
    GameState ..> Location : asks if open
    Outcome "1" *-- "1" StatEffects
    Player ..> StatEffects : changed by
    Item "1" *-- "1" StatEffects
    Item "1" o-- "0..1" Buff
    NPC "1" *-- "1..*" DialogueNode
    DialogueNode "1" *-- "1..*" DialogueOption
    DialogueOption "1" o-- "0..1" Outcome
```

| Entity | What it is | What it holds |
|---|---|---|
| **GameState** | One game in progress. `apply(Outcome)` is the single place where an action changes the game, so every rule is written once. | The day, the time blocks left, where the player is, whether the game is in progress, won or lost; the player, their inventory, the week's forecast, buffs that are ready, and the record of what has happened |
| **Player** | The student's four stats. The only class that changes them, and it keeps them in range. | Energy, Sanity, Academic Survival (0 to 100), Money (0 or more) |
| **Outcome** | The result of any action: what changes in the game. | Stat changes, items gained and lost, time blocks used, a new location, a message |
| **StatEffects** | A set of changes to the four stats. | Four numbers, positive or negative |
| **Weather**, **WeatherCondition** | One day's weather and what it does to the day. | Clear, cloudy, rain, snow or extreme temperature; the low and high; how much harder challenges are and how much more a walk costs |
| **Location** | A campus building. | Name, description, the days it is open, whether bad weather closes it, who is there and what can be picked up |
| **Item**, **Buff**, **Inventory** | Something the player can carry; the help it gives in a challenge; the five-item bag. | An item's stat changes and its buff; a buff's kind of challenge and how much easier it makes it |
| **NPC**, **DialogueNode**, **DialogueOption** | A character and their branching conversation. | A name and a persona; what they say at each point; each response with either its result or the point it leads to |
| **Midterm** | One sitting of the Midterm from Hell and the rules for marking it. | The eight words on the paper; the scores that count as great and as a pass |
| **IntroPage** | One page of the intro. | A title and what the don says |
| **User**, **UserSession** | An account, and who is logged in right now. | Username and password hash |
| **EventRecord**, **DaySummary**, **RunSummary** | The transcript: one thing that happened, how a day ended, and a finished week. | The day, a message and stat changes; a day's weather and stats; the result, final stats and letter grade |

---

## API Usage

The game uses two APIs. Both are called with Java's built-in HTTP client, both are behind an interface, and **the game is fully playable without either**.

### 1. Open-Meteo

**API Name:** Open-Meteo Forecast API (free, no key needed)

**Documentation:** [open-meteo.com/en/docs](https://open-meteo.com/en/docs)

**How it is used in the program:**

- **When:** once, when a new game starts. The week's forecast is then saved with the game, so a loaded game keeps the weather it started with.
- **What is asked for:** the next seven days for the St. George campus (latitude 43.6629, longitude −79.3957): each day's weather code and its low and high temperature.

  ```
  GET https://api.open-meteo.com/v1/forecast?latitude=43.6629&longitude=-79.3957
      &daily=weather_code,temperature_2m_max,temperature_2m_min
      &timezone=America/Toronto&forecast_days=7
  ```

- **What the game does with it:** game day *N* uses forecast day *N*. The weather code becomes one of the game's five kinds of weather, which decides how hard the day's challenges are, what a walk costs and whether the Food Trucks open.

  | Open-Meteo weather code | In the game |
  |---|---|
  | 0, 1 | Clear |
  | 2, 3, 45, 48 | Cloudy |
  | 51 to 67, 80 to 82, 95 to 99 | Rain |
  | 71 to 77, 85, 86 | Snow |
  | any, with a low under −15 °C or a high over 30 °C | Extreme temperature |

- **If it fails:** the request has a four-second limit and runs in the background. With no internet, a slow answer or an answer that cannot be read, the game makes up a week of weather and marks it "(made up)" on screen, with the reason as a tooltip.

### 2. OpenAI

**API Name:** OpenAI API, Chat Completions (needs a key; each of us uses our own)

**Documentation:** [platform.openai.com/docs/api-reference/chat](https://platform.openai.com/docs/api-reference/chat)

**How it is used in the program:**

- **When:** every time the player picks a response in a conversation.
- **What is sent:** the character's name and persona, today's weather, a one-line summary of how the player is doing, the response the player picked, and the scripted line for this moment. The model (`gpt-6-luna`, a small, fast one) is asked to rewrite the scripted line the way this character would really say it, in at most 40 words.
- **What comes back:** one line, as JSON of a fixed shape (`{"reply": "..."}`), which the game checks before using.

  | | The same moment, twice |
  |---|---|
  | **Scripted line** | "Fine. Which question?" The TA rubs their eyes and pulls your assignment closer. |
  | **Written by the LLM** | Fine. Which part? And please don't say "all of it." I'd like to help before my coffee and I both give up. |

<p align="center">
  <img src="docs/images/dialogue-llm.png" alt="The Stressed TA's LLM-written reply in a speech bubble" width="640">
</p>

- **The LLM only writes words. It never decides what happens.** Stat changes, items and where a conversation goes next all come from the conversation the team wrote. A strange reply can never change the game.
- **If it fails:** with no key, no internet, an answer that takes more than four seconds, a refusal, or an answer that is empty or too long, the player gets the scripted line. The call runs in the background, so the window never freezes while the player waits.
- **The key** is read from an `LLM_API_KEY` environment variable or from a `.env` file that git ignores. It is never committed.

---

## Design Diagrams

GitHub draws the diagrams below from text in this file, so they can be updated in the same pull request as the code.

### Clean Architecture

The code is in five packages, one per layer, plus `app`, which puts them together. **Every dependency points inward**: the entities know nothing, the use cases know only the entities, and everything that touches a screen, a file, the database or the internet is on the outside, behind an interface that the use cases own.

```mermaid
flowchart LR
    V["view<br/>Swing screens"] --> IA["interface_adapter<br/>controllers, presenters,<br/>view models"]
    IA --> UC["use_case<br/>interactors, boundaries,<br/>data access interfaces"]
    DA["data_access<br/>SQLite, JSON files,<br/>Open-Meteo, OpenAI"] --> UC
    UC --> E["entity<br/>GameState, Player,<br/>Outcome, Weather, ..."]
    APP["app<br/>Main, AppBuilder"] -. builds and connects .-> V
    APP -. builds and connects .-> DA
```

A solid arrow means "depends on". Nothing points back out: the use cases reach the database, the files and the two APIs only through interfaces they define themselves, which `data_access` implements.

We checked this by scanning every `import` in the 250 source files:

| Package | Imports from our other packages | Frameworks it touches |
|---|---|---|
| `entity` | nothing | none |
| `use_case` | `entity` | none |
| `interface_adapter` | `use_case`, `entity` | Swing's threading helpers only (see below) |
| `data_access` | `use_case`, `entity` | SQLite, JSON, HTTP |
| `view` | `interface_adapter` (and, in one dialog, `use_case` and `entity`; see below) | Swing |
| `app` | everything (it wires the game together) | Swing |

**Where we bend the rule, and why**

- **Five interface adapter classes use Swing's threading helpers.** Fetching the weather, asking the LLM and reading the database are slow, so they run in the background, and only Swing's own thread may change the screen. `SwingThreadNewGamePresenter` and `SwingThreadTalkToNpcPresenter` wrap the real presenters and hand each call over to that thread, so the real presenters stay plain and are tested without Swing.
- **One dialog reads a use case's data directly.** The Saved Games dialog shows the list of saves as the use case returns it, and reads the length of the week from an entity. Every other screen is given plain display rows by a presenter.
- **Some presenters read whether the game is won or lost** from an entity enum carried in the output data.

### UML Class Diagram

Every use case has the same shape. This is **Walk to a building** (Use Case 4); the entities have their own diagram [above](#entities).

```mermaid
classDiagram
    direction LR
    class MapView
    class NavigateController
    class NavigateInputBoundary {
        <<interface>>
        execute(NavigateInputData)
        showMap()
    }
    class NavigateInteractor
    class NavigateOutputBoundary {
        <<interface>>
        prepareSuccessView(NavigateOutputData)
        prepareMapView(MapOutputData)
        prepareFailView(String)
    }
    class NavigatePresenter
    class MapViewModel
    class LocationViewModel
    class HudViewModel
    class GameStateDataAccessInterface {
        <<interface>>
        getGameState() GameState
        saveGameState(GameState)
    }
    class LocationDataAccessInterface {
        <<interface>>
        getLocation(String) Location
        getAllLocations() List
    }
    class InMemoryGameStateDataAccessObject
    class JsonLocationDataAccessObject
    class GameState
    class Location

    MapView --> NavigateController : calls
    MapView ..> MapViewModel : listens to
    NavigateController --> NavigateInputBoundary
    NavigateInteractor ..|> NavigateInputBoundary
    NavigateInteractor --> NavigateOutputBoundary
    NavigatePresenter ..|> NavigateOutputBoundary
    NavigatePresenter --> MapViewModel
    NavigatePresenter --> LocationViewModel
    NavigatePresenter --> HudViewModel
    NavigateInteractor --> GameStateDataAccessInterface
    NavigateInteractor --> LocationDataAccessInterface
    InMemoryGameStateDataAccessObject ..|> GameStateDataAccessInterface
    JsonLocationDataAccessObject ..|> LocationDataAccessInterface
    NavigateInteractor --> GameState : applies an Outcome
    NavigateInteractor --> Location : asks if open
```

### Sequence Diagrams

**Use Case 4: Walk to a building**

```mermaid
sequenceDiagram
    actor Player
    participant View as MapView
    participant Ctrl as NavigateController
    participant Int as NavigateInteractor
    participant Game as GameState
    participant Pres as NavigatePresenter

    Player->>View: clicks Bahen Centre
    View->>Ctrl: execute(locationId)
    Ctrl->>Int: execute(inputData)
    Int->>Game: closedReason(location)
    Int->>Game: travelEnergyCost()
    alt closed today, or not enough Energy
        Int->>Pres: prepareFailView(message)
        Pres-->>View: the map shows why
    else open
        Int->>Game: apply(Outcome with the Energy cost and the new location)
        Game-->>Int: IN_PROGRESS or LOST
        Int->>Pres: prepareSuccessView(outputData)
        Pres-->>View: the stats change and the building's screen opens
    end
```

**Use Case 7: Talk to a character, with the LLM and its fallback**

```mermaid
sequenceDiagram
    actor Player
    participant View as DialogueView
    participant Ctrl as TalkToNpcController
    participant Int as TalkToNpcInteractor
    participant Fall as FallbackNpcDialogueGenerator
    participant LLM as LlmNpcDialogueGenerator
    participant Game as GameState
    participant Pres as TalkToNpcPresenter

    Player->>View: picks a response
    Note over View,Ctrl: runs in the background, so the window never freezes
    View->>Ctrl: choose(npcId, nodeId, optionId)
    Ctrl->>Int: choose(inputData)
    Int->>Fall: generate(persona, weather, stats, choice, scripted line)
    Fall->>LLM: generate(request)
    Note right of LLM: calls the OpenAI API
    alt the LLM answers within 4 seconds
        LLM-->>Fall: the line in the character's own voice
        Fall-->>Int: that line
    else too slow, an error, a refusal or a bad answer
        Fall-->>Int: the scripted line
    end
    opt the response ends the conversation
        Int->>Game: apply(Outcome)
        Game-->>Int: IN_PROGRESS, WON or LOST
    end
    Int->>Pres: prepareResultView(outputData), or prepareDialogueView if the conversation goes on
    Pres-->>View: the view models change and the screen redraws
```

**Use Case 11: Save and load a game**

```mermaid
sequenceDiagram
    actor Player
    participant View as GameView
    participant Ctrl as PersistenceController
    participant Save as SaveGameInteractor
    participant Load as LoadGameInteractor
    participant DAO as SqliteGameDataAccessObject
    participant DB as SQLite file
    participant Pres as PersistencePresenter

    Player->>View: clicks Save Game
    View->>Ctrl: save(name)
    Ctrl->>Save: execute(username, name)
    Save->>DAO: save(username, game)
    DAO->>DB: writes the run, snapshot, inventory, events and day summaries in one transaction
    Save->>Pres: prepareSaveSuccessView()
    Pres-->>View: Game saved.

    Player->>View: clicks Load Game and picks a save
    View->>Ctrl: load(runId)
    Ctrl->>Load: execute(username, runId)
    Load->>DAO: load(username, runId)
    DAO->>DB: reads the snapshot and everything that belongs to it
    DAO-->>Load: the game, exactly as it was saved
    Load->>Pres: prepareLoadSuccessView(outputData)
    Pres-->>View: the stats, the weather and the map are back
```

### Database

One local SQLite file, `data/uofteart.db`, created the first time the game runs.

```mermaid
erDiagram
    USERS ||--o{ RUNS : plays
    RUNS ||--o| GAME_SAVES : "has one saved snapshot"
    RUNS ||--o{ INVENTORY_ITEMS : carries
    RUNS ||--o{ PICKED_UP_TODAY : "has taken today"
    RUNS ||--o{ EVENT_LOG : records
    RUNS ||--o{ DAY_SUMMARIES : "ends each day with"

    USERS {
        text username PK
        text password_hash
        text salt
    }
    RUNS {
        text run_id PK
        text username FK
        text status
        integer days_survived
        text grade_letter
        integer finished_at
    }
    GAME_SAVES {
        text run_id PK
        text save_name
        integer day
        integer energy
        integer sanity
        integer academic_survival
        integer money
        text current_location_id
        integer remaining_time_blocks
        text forecast_json
        text buffs_json
        integer midterm_sat_on_day
        integer saved_at
    }
    INVENTORY_ITEMS {
        text run_id FK
        integer slot
        text item_id
    }
    PICKED_UP_TODAY {
        text run_id FK
        text item_id
    }
    EVENT_LOG {
        integer id PK
        text run_id FK
        integer day
        text source
        text message
        integer energy_delta
        integer sanity_delta
        integer academic_delta
        integer money_delta
    }
    DAY_SUMMARIES {
        text run_id FK
        integer day
        text weather
        integer energy
        integer sanity
        integer academic_survival
        integer money
    }
```

---

## How to Run

**You need:** JDK 17 or newer, and either IntelliJ IDEA or Maven. An internet connection and an OpenAI key are both optional.

1. **Get the code**

   ```bash
   git clone https://github.com/LihiGal/team-project.git
   cd team-project
   ```

2. **Start the game**, one of two ways:

   - **IntelliJ:** open the folder, let it load the Maven project, open `src/main/java/app/Main.java` and press the green arrow next to `main`.
   - **Terminal:**

     ```bash
     mvn compile exec:java -Dexec.mainClass=app.Main
     ```

3. **(Optional) Turn on the LLM voices.** Copy `.env.example` to `.env` and paste your OpenAI key after `LLM_API_KEY=`. Without a key the characters say their scripted lines, and everything else works the same. To check that a key works, run `manual.TryTheLlm` from the test folder.

4. **Run the tests**

   ```bash
   mvn test
   ```

   They need no internet and no key.

**A five-minute tour**

| Step | What to do | What you will see |
|---|---|---|
| 1 | Sign up, then log in | The main menu greets you by name |
| 2 | New Game, and read the intro | Sam explains the week; Day 1 starts with today's real weather |
| 3 | Pick up the Coffee, walk to Bahen Centre | Energy drops by the cost of the walk; the map shows where you are |
| 4 | Talk to the Stressed TA | An LLM-written reply in a speech bubble (or the scripted one, with no key) |
| 5 | Walk to Robarts, pick up and use the Earplugs, race for a seat | The button turns green; your click is timed |
| 6 | Save Game, then Quit, then Load Game | Your game comes back exactly as you left it |
| 7 | End Day until Day 3, walk to the Exam Centre, sit the midterm | Eight words, a countdown, and a score |
| 8 | Keep ending days until the week is over | The win or lose screen, then the transcript with your letter grade |

---

## Notes

### Data persistence

Everything is stored in one local SQLite database (see the [diagram](#database) above).

- **What is saved:** the whole game: the day, the four stats, where you are, your inventory, what you have picked up today, the week's forecast, the time blocks left, buffs that are ready and whether today's midterm has been sat. A game is written in a single transaction, so a save is never half-finished.
- **When:** whenever you choose Save Game, and automatically at the end of every day and when a game ends. A lost game cannot be loaded back to life.
- **Loading:** Load Game lists your saves with a preview; picking one brings back exactly that game.
- **Accounts** are stored too. Passwords are never stored as they are typed: only a salted PBKDF2 hash is kept.
- **Finished weeks** are kept with their transcript and letter grade, and can be reopened from Past Runs.

<p align="center">
  <img src="docs/images/saves.png" alt="The Saved Games dialog with one named save" width="420">
  &nbsp;&nbsp;
  <img src="docs/images/transcript.png" alt="The transcript of a finished week" width="420">
</p>

### Design: SOLID

| Principle | Where to see it in the code |
|---|---|
| **Single responsibility** | Each use case has one interactor that does one thing. `GameState.apply(Outcome)` is the only place an action changes the game. A view only draws and a presenter only prepares what to draw. |
| **Open/closed** | The game's content is data. A new building, item, character, conversation or intro page is a few lines in a JSON file, with no code changed. A character added that way even gets a face automatically. |
| **Liskov substitution** | Whoever writes a character's reply is an `NpcDialogueGeneratorInterface`. The scripted writer, the LLM writer, the writer that falls back, and the fakes in the tests are all used the same way, and the game works with any of them. |
| **Interface segregation** | Interfaces are small and named after what a use case needs. One database class implements two of them, `SaveGameDataAccessInterface` and `TranscriptDataAccessInterface`, so the transcript use case cannot see the save methods and the other way round. |
| **Dependency inversion** | Use cases own the interfaces for everything on the outside (the database, the JSON files, the weather, the LLM), and `data_access` implements them. That is why all the use case tests run with no database, no files and no internet. |

### Design: patterns

| Pattern | Where | What it gives us |
|---|---|---|
| **Strategy** | `NpcDialogueGeneratorInterface` (scripted or LLM); `WeatherDataAccessInterface` (Open-Meteo or made up) | Who writes a reply, and where the weather comes from, can be swapped without the use case knowing. Moving from one LLM provider to another changed one class. |
| **Decorator** | `FallbackNpcDialogueGenerator` wraps any reply writer and adds a time limit and a fallback. `SwingThreadTalkToNpcPresenter` and `SwingThreadNewGamePresenter` wrap a presenter and move its calls onto the screen's thread. | Extra behaviour around a class without changing it, so the wrapped class stays simple to test. |
| **Builder** | `Outcome.Builder` | An action's result has many optional parts; a use case sets only the ones it needs. |
| **Static factory methods** | `Weather.of(...)`, `GameState.startNew()`, `ResultState.forFinishedGame(...)` | One named place for a rule about how something is made, such as "below −15 °C always counts as extreme". |
| **Data access object** | Every `...DataAccessObject` in `data_access` | Use cases ask for a game, a building or an item and never see SQL or JSON. |
| **Observer** and **dependency injection** | View models and their listeners; `AppBuilder` | As in the course's login example: screens redraw when their view model changes, and one class decides which real implementation goes behind each interface. |

### How we keep the code good

- **One story, one branch, one pull request.** Nobody merges their own work: a teammate looks at every pull request and is the one who merges it, in a fixed review rotation.
- **A representative review:** [pull request #11](https://github.com/LihiGal/team-project/pull/11) (the transcript). The reviewer checked out the branch, ran the tests and played two full weeks, asked for three fixes before merging, and approved after looking again at the new commit.
- **Tests come with the story.** There are more than 450 automated tests in 59 test classes. Every interactor is tested with fakes; the database classes are tested against real temporary SQLite files; the weather and LLM classes are tested against a small pretend server, so the tests never need the internet or a key.
- **Changes to the design update this file** and the [developer guide](docs/DEVELOPER_GUIDE.md) in the same pull request.

### Good to know

- **Play without internet:** the weather is made up (and says so) and the characters use their scripted lines. Nothing else changes.
- **The LLM is never in charge.** It rewrites one line at a time and cannot change what a choice does.
- **Not production security.** Password hashing is fine for a course project. API keys stay on your machine.
- **Ideas we did not get to:** buying from the Food Trucks, a three-round argument with the Shawarma Lady, choosing your own face, and sound.

### More documentation

| File | What is in it |
|---|---|
| [docs/DEVELOPER_GUIDE.md](docs/DEVELOPER_GUIDE.md) | How the code is put together, story by story: class names, method contracts, JSON file shapes, and how we work |
| [docs/PROJECT_SUMMARY.md](docs/PROJECT_SUMMARY.md) | The original plan: reasoning, risks and the presentation split |
| [docs/TeamContract.md](docs/TeamContract.md) | Our team contract |
| [docs/readme-versions/](docs/readme-versions/) | Earlier versions of this README |
