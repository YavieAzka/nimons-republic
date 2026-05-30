# Banana Republic Architecture

This document describes the core class structure and relationships of the Banana Republic game.

## Class Diagram

```mermaid
classDiagram
    %% Core Relationships
    Player <|.. HumanPlayer
    Player <|.. BotPlayer
    PlayerStrategy <|.. DefaultBotStrategy
    BotPlayer o-- PlayerStrategy : uses
    
    BotManager o-- GameFacade : uses
    BotManager o-- GameEventBus : subscribes
    BotManager ..> BotPlayer : automates

    BuildManager o-- ScoreManager : uses
    BuildManager o-- GameState : uses
    ScoreManager o-- GameState : uses
    
    BaseScreen <|-- AnimatedScreen
    AnimatedScreen <|-- MainMenuScreen
    AnimatedScreen <|-- EndingScreen
    BaseScreen <|-- LobbyScreen
    
    LobbyScreen o-- LobbyController : uses
    EndingScreen o-- Player : displays
    MainMenuScreen o-- MainMenuController : uses

    %% Interface: Player
    class Player {
        <<interface>>
        +getName() String
        +getColor() PlayerColor
        +getRoadCount() int
        +getSettlementCount() int
        +getCityCount() int
        +incrementRoadCount() void
        +decrementRoadCount() void
        +incrementSettlementCount() void
        +incrementCityCount() void
        +getResourceCount(ResourceType type) int
        +addResource(ResourceType type, int amount) void
        +removeResource(ResourceType type, int amount) void
        +getTotalResourceCount() int
        +getLongestRoadLength() int
        +setLongestRoadLength(int length) void
        +hasLongestRoad() boolean
        +setHasLongestRoad(boolean has) void
        +getKnightCardsPlayed() int
        +playKnightCard() void
        +hasLargestArmy() boolean
        +setHasLargestArmy(boolean has) void
        +getBuildingVP() int
        +getSecretVictoryPoints() int
        +getExperimentCardsInHand() List~ExperimentCard~
        +addExperimentCardBoughtThisTurn(ExperimentCard card) void
        +removeExperimentCard(ExperimentCard card) boolean
        +isBoughtThisTurn(ExperimentCard card) boolean
    }

    %% Class: HumanPlayer
    class HumanPlayer {
        -name: String
        -color: PlayerColor
        -resources: Map~ResourceType, Integer~
        -experimentCardsInHand: List~ExperimentCard~
        -boughtThisTurn: Set~ExperimentCard~
        -knightCardsPlayed: int
        -hasLongestRoad: boolean
        -hasLargestArmy: boolean
        -secretVictoryPoints: int
        +addExperimentCard(ExperimentCard card) void
        +getExperimentCardCount() int
    }

    %% Class: BotPlayer
    class BotPlayer {
        -name: String
        -color: PlayerColor
        -strategy: PlayerStrategy
        -resources: Map~ResourceType, Integer~
        -experimentCardsInHand: List~ExperimentCard~
        -knightCardsPlayed: int
        +executeTurn(GameState state) void
        +getStrategyName() String
    }

    %% Interface: PlayerStrategy
    class PlayerStrategy {
        <<interface>>
        +takeTurn(GameState state, Player player) void
        +getStrategyName() String
    }

    %% Class: BotManager
    class BotManager {
        -facade: GameFacade
        -bus: GameEventBus
        +init(GameFacade facade) void
        -handleTurnStarted(GameEvent e) void
        -executeSetupTurn(BotPlayer bot, String instruction) void
        -executeNormalTurn(BotPlayer bot) void
        -executeBotDiscard(BotPlayer bot, int amount) void
        -executeBotMoveRobber(BotPlayer bot) void
    }

    %% Class: BuildManager
    class BuildManager {
        -gameState: GameState
        -board: Board
        -validator: BuildValidator
        -scoreManager: ScoreManager
        +buildRoad(Player p, Path path, boolean free) BuildResult
        +buildSettlement(Player p, Intersection inter, boolean setup) BuildResult
        +buildCity(Player p, Intersection inter) BuildResult
        +buyDevelopmentCard(Player p) BuildResult
        +canBuildRoad(Player p) boolean
        +canBuildSettlement(Player p) boolean
        +canBuildCity(Player p) boolean
        +canBuyDevelopmentCard(Player p) boolean
    }

    %% Class: ScoreManager
    class ScoreManager {
        -gameState: GameState
        -longestRoadCalc: LongestRoadCalculator
        +getTotalVP(Player player) int
        +hasWon(Player player) boolean
        +updatePlayerLongestRoad(Player player) void
        +recalculateLongestRoad() void
        +recalculateLargestArmy() void
    }

    %% Building Hierarchy
    class Building {
        <<abstract>>
        -owner: Player
        +getOwner() Player
        +getVictoryPoints()* int
        +getBuildingType()* String
    }

    class Road {
        -pathId: int
        +getPathId() int
    }

    class Watchtower {
        -intersectionId: int
        -upgraded: boolean
        +getIntersectionId() int
        +markUpgraded() void
        +isUpgraded() boolean
    }

    class Laboratory {
        -intersectionId: int
        -sourceWatchtower: Watchtower
        +getIntersectionId() int
        +getSourceWatchtower() Watchtower
    }

    Building <|-- Road
    Building <|-- Watchtower
    Building <|-- Laboratory
    Laboratory o-- Watchtower : upgrades from
    Player "1" --> "*" Building : owns

    %% GUI Hierarchy
    class BaseScreen {
        <<abstract>>
        #root: Parent
        #buildUI()* void
    }

    class AnimatedScreen {
        <<abstract>>
        -timer: AnimationTimer
        +start() void
        +stop() void
        #tick(long now)* void
    }

    class MainMenuScreen {
        -controller: MainMenuController
        -clouds: List~CloudParticle~
        #buildUI() void
        #tick(long now) void
    }

    class LobbyScreen {
        +LobbyScreen()
        #buildUI() void
    }

    class LobbyController {
        -playerCount: int
        -playerTypes: String[]
        -loadedMapPlugin: MapGeneratorPlugin
        -loadedBotPlugin: PlayerStrategy
        +handleStartGame() void
        +handleLoadMapPlugin() void
        +handleLoadBotPlugin() void
        +updateSummaryLabel() void
    }

    class EndingScreen {
        -players: List~Player~
        -oceanPlayer: MediaPlayer
        -fireworkClip: AudioClip
        -canvas: FireworkCanvas
        #buildUI() void
        #tick(long now) void
        -buildPodium(List ranked) HBox
        -buildScoreTable(List ranked) VBox
    }

    class BananaButton {
        -fontSize: int
        -borderRadius: int
        -borderColor: String
        +setFontSize(int size) void
        +setColors(String normal, String hover, String text) void
        +applyStyle(boolean hovered) void
    }

    class CloudParticle {
        -x: double
        -y: double
        -speed: double
        +update(int sceneW) void
        +draw(GraphicsContext gc) void
    }

    class FireworkCanvas {
        -bursts: List~FireworkBurst~
        +tick(long now) void
        +spawnBurst() void
    }

    %% GUI Utilities
    class FontLoader {
        <<singleton>>
        +init() void
        +pixelBold(double size) Font
        +inter(double size) Font
    }

    class ImageUtils {
        <<utility>>
        +loadIcon(Class caller, String path, double size) Node
        +applyGoldTint(ImageView iv) void
    }

    class SoundManager {
        <<singleton>>
        +playBgm(String path) void
        +playSfx(String path) void
    }

    BaseScreen <|-- AnimatedScreen
    AnimatedScreen <|-- MainMenuScreen
    AnimatedScreen <|-- EndingScreen
    BaseScreen <|-- LobbyScreen

    MainMenuScreen o-- CloudParticle : contains
    MainMenuScreen o-- BananaButton : uses
    EndingScreen o-- FireworkCanvas : contains
    EndingScreen o-- BananaButton : uses
    LobbyScreen o-- LobbyController : uses

    MainMenuScreen ..> FontLoader : uses
    EndingScreen ..> SoundManager : uses
    EndingScreen ..> ImageUtils : uses
```

## Component Descriptions

### Modular Architecture (No God Class)
The system avoids the "God Class" anti-pattern by distributing responsibilities across specialized managers and context objects:

- **Logic Separation:** 
    - `BuildManager` handles construction rules, resource costs, and building limits.
    - `ScoreManager` manages Victory Points (VP) and special achievements like "Longest Road" and "Largest Army".
    - `TurnManager` controls game phases and player rotations.
    - `BotManager` acts as an automated orchestrator for bot players, handling their turns and decisions without UI interaction.
- **Data Encapsulation:** `GameState` and `BoardContext` act as data containers with minimal logic, delegating actual operations to the managers.
- **Player System:** The `Player` interface ensures that both `HumanPlayer` and `BotPlayer` are treated uniformly. The **Strategy Pattern** isolates AI logic (`PlayerStrategy`) from the player state.
- **GUI Layer:** Screen logic is decoupled into specific classes (`MainMenuScreen`, `LobbyScreen`, `EndingScreen`) that inherit from `BaseScreen` or `AnimatedScreen`.

### Player & AI System
- **Player Interface:** Defines the contract for all player types, including resource management, building counts, and Victory Points.
- **HumanPlayer:** Standard implementation for interactive users.
- **BotPlayer:** Implements AI behavior by delegating decision-making to a `PlayerStrategy`.
- **BotManager:** Subscribes to game events (e.g., `TURN_STARTED`) and executes bot actions using `GameFacade`, providing a seamless automated experience.

### Building & Economy
Managed primarily by `BuildManager`, the game features several construction types with specific costs and limits:
- **Pipa Transportasi (Road):** 1 Wood + 1 Brick. Limit: 15 per player. Used for expansion and "Longest Road" (min 5).
- **Pos Pantau (Watchtower):** 1 Wood + 1 Brick + 1 Banana + 1 Wheat. Limit: 5 per player. Provides 1 VP.
- **Laboratorium (Laboratory):** 3 Ore + 2 Wheat. Limit: 4 per player. Upgraded from Watchtower. Provides 2 VP.
- **Kartu Temuan:** 1 Ore + 1 Banana + 1 Wheat. Randomly drawn from the deck.

### Score & Achievement System
`ScoreManager` calculates Victory Points from multiple sources:
- **Building VP:** Sum of Watchtower (1) and Laboratory (2) points.
- **Special Cards:** +2 VP for "Longest Road" and +2 VP for "Largest Army".
- **Secret VP:** Hidden points from specific Experiment Cards.
- **Winning Condition:** The first player to reach 10 VP is declared the winner.

### GUI & Visual Effects
- **BananaButton:** A customized JavaFX `Button` providing a consistent "Banana Republic" aesthetic with hover effects and specialized fonts.
- **Particle Systems:** 
    - `CloudParticle`: Simulates moving clouds on the `MainMenuScreen` for a dynamic atmospheric effect.
    - `FireworkCanvas`: Renders a high-performance particle-based firework display on the `EndingScreen` to celebrate the winner.
- **Lobby Screen:** Handles game setup, including player count, color selection, and dynamic loading of **Map** and **Bot** plugins via `.jar` files.
- **Utility Support:** `FontLoader`, `ImageUtils`, and `SoundManager` provide centralized asset management for fonts, images, and audio (BGM/SFX).
