# 02 — Peta Arsitektur Codebase Java

Dokumen ini memetakan seluruh struktur direktori, kelas, event, skema save/load, plugin, layar GUI, dialog, CLI, aset, dan unit test dari proyek Java **Banana Republic**.

---

## 1. Struktur Package (`src/main/java/bananarep/`)

Total ~130 file `.java` (~17.500+ baris kode):

| Package | Jumlah File | Kelas Utama | Tanggung Jawab |
| :--- | :---: | :--- | :--- |
| `bananarep` | 3 | `BananaRepublicApp`, `Main`, `GuiTestLauncher` | Entry point aplikasi JavaFX (`StageStyle.UNDECORATED`, maximized). |
| `bananarep.interfaces` | 9 | `Bank`, `ExperimentCard`, `GameCommand`, `GameObserver`, `GameState`, `MapGeneratorPlugin`, `Player`, `PlayerStrategy`, `TurnPhase` | Kontrak antar modul & plugin. |
| `bananarep.context` | 5 | `TurnContext`, `BoardContext`, `PlayerContext`, `EconomyContext`, `CardContext` | State container terpisah dari manager. |
| `bananarep.exception` | 1 | `BuildException` | RuntimeException dengan 12 `Reason` enum untuk error aturan game. |
| `bananarep.model.board` | 10 | `Board`, `HexTile`, `Intersection`, `Path`, `Harbor`, `Bank`, `StandardMapGenerator`, `PurpleNimon`, `ResourceType`, `TerrainType` | Model graf papan & generator peta standar. |
| `bananarep.model.build` | 3 | `BuildValidator`, `LongestRoadCalculator`, `BuildResult` | Validasi aturan pembangunan & DFS Longest Road. |
| `bananarep.model.card` | 7 | `Deck`, `KnightCard`, `MonopolyCard`, `RoadBuildingCard`, `VictoryPointCard`, `LongestRoadCard`, `LargestArmyCard` | Implementasi kartu temuan & kartu spesial. |
| `bananarep.model.player` | 9 | `HumanPlayer`, `BotPlayer`, `DefaultBotStrategy`, `Building`, `Road`, `Watchtower`, `Laboratory`, `PlayerColor`, `TradeDecisionResponse` | Model pemain, strategi default, bangunan, dan respon trade. |
| `bananarep.manager` | 7 | `TurnManager`, `ProductionManager`, `BuildManager`, `CardManager`, `RobberManager`, `TradeManager`, `ScoreManager` | Eksekutor logika bisnis tiap domain. |
| `bananarep.phase` | 4 | `SetupPhase`, `RollPhase`, `TradePhase`, `EndPhase` | State machine alur giliran. |
| `bananarep.command` | 7 | `BuildRoadCommand`, `BuildWatchtowerCommand`, `UpgradeToLabCommand`, `BuyCardCommand`, `MoveRobberCommand`, `PlayCardCommand`, `TradeCommand` | Command Pattern (4 build/buy dipakai di `GameFacade`, 3 sisanya belum dipakai). |
| `bananarep.plugin` | 8 | `PluginLoader`, `BotPluginLoader`, `MapPluginLoader`, `CardPluginLoader`, `PluginLoadException`, `BuilderBotStrategy`, `TestBotStrategy`, `FullTestBotStrategy` | Dynamic `.jar` loading via `URLClassLoader` + Reflection. |
| `bananarep.infra` | 7 | `GameFacade`, `GameEventBus`, `GameEvent`, `DiceService`, `TimerService`, `BotManager`, `SaveLoadService` | Orkestrasi facade, pub-sub event bus, dadu, timer background, otomatisasi bot, dan JSON persistence. |
| `bananarep.gui` | 43 | `SceneManager`, `base/*`, `theme/*`, `assets/*`, `components/*`, `utils/*`, `animation/*`, `mainmenu/*`, `lobby/*`, `game/*`, `dialog/*` (15), `ending/*` | Seluruh UI JavaFX aktif. |
| `bananarep.ui` | 1 | `GameBoardController` | **Legacy / Dead code** (prototipe FXML lama). |
| `bananarep.cli` | 3 | `CliGame`, `CliGameState`, `CliRenderer` | Simulasi terminal standalone (bypass `GameFacade`). |

---

## 2. Alur Data: `GameFacade` & `GameEventBus`

- **`GameFacade`** (`Singleton`, `implements GameState`):
  - Menyimpan referensi ke seluruh 7 manager, 5 context, `Board`, `Deck`, `DiceService`, `TimerService`, `SaveLoadService`, `CardPluginLoader`, `longestRoadHolder`, `largestArmyHolder`.
  - `wireCallbacks()` menyambungkan `TurnManager` ke `ProductionManager`, `RobberManager`, dan `ScoreManager` via `Runnable`, serta mensubscribe `RESOURCE_PRODUCED` dengan payload `"initial:<intersectionId>"` untuk memicu `giveInitialResources()`.
  - `logAction(String)` mem-publish `EventType.TURN_STARTED` dengan source `"SYSTEM"`.
- **`GameEventBus`** (`Singleton`):
  - Thread-safe memakai `ConcurrentHashMap<EventType, CopyOnWriteArrayList<Consumer<GameEvent>>>`.
  - Mengembalikan `SubscriptionToken` agar controller bisa `unsubscribeAll(tokens)` saat ditutup.
  - **32 `GameEvent.EventType`**:
    - *Giliran*: `TURN_STARTED`, `TURN_ENDED`, `TIMER_TICK`, `TIMER_EXPIRED`
    - *Dadu*: `DICE_ROLLED`, `DICE_SEVEN_ROLLED`
    - *Resource*: `RESOURCE_PRODUCED`, `PRODUCTION_SUMMARY`, `RESOURCE_STOLEN`, `RESOURCE_DISCARDED`, `BANK_SHORTAGE`
    - *Build*: `ROAD_BUILT`, `SETTLEMENT_BUILT`, `CITY_BUILT`
    - *Kartu*: `DEV_CARD_BOUGHT`, `DEV_CARD_PLAYED`, `KNIGHT_ACTIVATED`, `KNIGHT_PLAYED`, `MONOPOLY_PLAYED`, `ROAD_BUILDING_PLAYED`
    - *Robber*: `ROBBER_MOVED`
    - *Trade*: `TRADE_PROPOSED`, `TRADE_ACCEPTED`, `TRADE_REJECTED`, `TRADE_COUNTER`, `MARITIME_TRADE_DONE`
    - *Spesial*: `LONGEST_ROAD_CLAIMED`, `LARGEST_ARMY_CLAIMED`
    - *Sistem*: `VICTORY_DECLARED`, `GAME_SAVED`, `GAME_LOADED`, `PLUGIN_LOADED`
  - Payload terstruktur di `GameEvent`: `ResourceProducedPayload`, `ProductionSummaryPayload`, `ResourceStolenPayload`, `ResourceDiscardedPayload`, `KnightPlayedPayload`.

---

## 3. Sistem Save / Load (`SaveLoadService`)
Menggunakan **Gson** dengan *Flat DTO* untuk mencegah referensi sirkular:
- **`SaveGameDto`**: `version`, `timestamp`, `currentPlayerIndex`, `isSetupPhase`, `currentPhaseName`, `freeRoadsRemaining`, `debugFreeBuild`, `turnOrderNames`, `robberHexId`, `tiles` (`TileDto[]`), `buildings` (`BuildingDto[]`), `roads` (`RoadDto[]`), `players` (`PlayerDto[]`), `bankResources`, `drawPile`, `discardPile`, `knightCardsPlayed`, `longestRoadOwner`, `largestArmyOwner`, `rollPhaseRolled`, `timerSecondsLeft`.
- **`PlayerDto`**: `name`, `color`, `roadCount`, `settlementCount`, `cityCount`, `longestRoadLength`, `knightCardsPlayed`, `hasLongestRoad`, `hasLargestArmy`, `secretVictoryPoints`, `isBot`, `botStrategyClassName`, `botStrategyJarPath`, `resources`, `experimentCardsInHand`, `boughtThisTurn`.
- Menggunakan Java Reflection untuk membaca/memulihkan field private (`Deck.drawPile`, `Player.*`, `HexTile.*`, `EconomyContext.bank`, `TurnManager.rollPhase/tradePhase/endPhase`).

---

## 4. Sistem Plugin Eksternal (`bananarep.plugin` + `src/Data/*.jar`)
- `PluginLoader` (abstract) menyediakan `loadClass(jarPath, className)` memakai `URLClassLoader` (try-with-resources) dan `clazz.getDeclaredConstructor().newInstance()`.
- 3 Subclass konkret:
  1. `MapPluginLoader` → memvalidasi `instanceof MapGeneratorPlugin` (dimuat di Lobby).
  2. `BotPluginLoader` → memvalidasi `instanceof PlayerStrategy` (dimuat di Lobby & `SaveLoadService`).
  3. `CardPluginLoader` → memvalidasi `instanceof ExperimentCard` lalu menyisipkan ke posisi acak `Deck` (dimuat di `PluginDialogController` saat game berjalan).
- File `.jar` tersedia di `src/Data/`:
  - `DonutIsland.jar` (`bananarep.DonutIslandGenerator`) — plugin peta.
  - `BuilderBot.jar` (`bananarep.plugin.BuilderBotStrategy`) — plugin bot.
  - `GreedyBot.jar` (`bananarep.GreedyBotStrategy`) — plugin bot.
  - `TestBotPlugin.jar` (`bananarep.plugin.TestBotStrategy`) — plugin bot uji.
  - `FullTestBotPlugin.jar` (`bananarep.plugin.FullTestBotStrategy`) — plugin bot uji fitur lengkap.

---

## 5. Lapisan GUI JavaFX (`bananarep.gui`)

### Routing & Lifecycle
- `SceneManager` mengelola cache 4 screen (`MAIN_MENU`, `LOBBY`, `GAME`, `ENDING`), menghentikan `AnimatedScreen` lama, mengatur BGM (`SoundManager`), mengganti `scene.setRoot(root)`, dan mem-bind ukuran `root` ke `scene`.
- **Hirarki**: `BaseScreen` (langsung memanggil `buildUI()` di constructor) → `AnimatedScreen` (`AnimationTimer` memanggil `tick(long now)`).

### 4 Layar Utama
1. **Main Menu (`gui/mainmenu/`)**: `MainMenuScreen`, `MainMenuController`, `IslandBackground`, `CloudParticle`.
2. **Lobby (`gui/lobby/` + `resources/fxml/lobby.fxml`)**: `LobbyScreen`, `LobbyController` (setup 3–4 pemain, warna, human/bot, load map/bot `.jar`).
3. **Game Screen (`gui/game/`)**:
   - `GameScreen`: Root `BorderPane` (center: board, right: sidebar, bottom: HUD), event bus wiring, dialog triggers.
   - `GameBoardRenderer`: `StackPane` (`Canvas` + `AnchorPane` overlay), proyeksi hex *pointy-top* & pemetaan pixel vertex secara *cascading*, render tile/path/harbor/building/robber.
   - `GameInputHandler`: State `ClickMode` (`NONE`, `PLACE_SETTLEMENT`, `PLACE_ROAD`, `MOVE_ROBBER`, `UPGRADE_LAB`), hit-testing klik & hover.
   - `GameBottomBar`: Resource HUD 5 item, active player + countdown timer + phase/status, 8 tombol aksi + tooltip biaya + `botOverlay`.
   - `GameRightPanel` + `GameStateCard`: Status & animasi dadu + `SET MANUAL`, Activity Log (max 50, teks & rich icon), Bank stock 3×2, Player cards.
4. **Ending Screen (`gui/ending/` + `gui/animation/`)**: `EndingScreen`, `FireworkCanvas`, `FireworkBurst`, `SpriteSheet`, `SpriteSheetCache`, `FakePlayerFactory`.

### 15 Kelas di `gui/dialog/`
- `DialogUtils`, `TurnTransitionController`, `ManualDiceDialog`, `DiscardDialogController`, `StealDialogController`, `CardDialogController`, `CardAcquiredNotification`, `TradeDialogController`, `TradeFlowCoordinator`, `TradeHandoverController`, `TradeOfferDialogController`, `TradeResultNotification`, `PluginDialogController`, `VictoryDialogController`, `DialogTestLauncher`.

### Inventaris Aset (`src/main/resources/assets/`)
- **Backgrounds**: `MainMenuScreen.png`, `LobbyScreen.png`, `EndScreen.png`.
- **Hexagons (6)**: `BananaGarden.png`, `Beach.png` (Desert), `Field.png`, `Forest.png`, `Hill.png`, `Mountain.png`.
- **Buildings**: `Bank.png`; Watchtower & Laboratory untuk 4 warna (`Red`, `Blue`, `Green`, `Yellow`); Harbor Ship (6: Generic + 5 resource) & Deck (3 variasi).
- **Minions (5)**: `RedMinion.png`, `BlueMinion.png`, `GreenMinion.png`, `YellowMinion.png`, `PurpleMinion.png` (Robber).
- **Cards (6)** & **Dialog Icons (8)** & **UI Icons (20)** & **Resource Icons (5)**.
- **Fireworks**: 12 spritesheet PNG (roket & ledakan).
- **Fonts**: `Pixelify Sans` & `Inter`.
- **Audio**: `Sand_Between_Toes.mp3` (BGM), `Firework.wav` (SFX).

---

## 6. Mode CLI & Unit Tests
- **CLI (`bananarep.cli`)**: `CliGame`, `CliGameState`, `CliRenderer` — game loop terminal independen tanpa `GameFacade`, mendukung setup, roll/manual roll, build road/watchtower/lab, buy/play card, robber, dan status papan/pemain.
- **Unit Tests (`src/test/java/bananarep/`, 6 file, 136 `@Test`)**: `AppTest` (1), `BoardTest` (64), `DiceServiceTest` (23), `ProductionManagerTest` (15), `SaveLoadServiceTest` (1), `TurnTest` (32).
