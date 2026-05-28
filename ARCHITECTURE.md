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
    
    BuildManager o-- ScoreManager : uses
    BuildManager o-- GameState : uses
    ScoreManager o-- GameState : uses
    
    BaseScreen <|-- AnimatedScreen
    AnimatedScreen <|-- MainMenuScreen
    AnimatedScreen <|-- EndingScreen
    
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

    class EndingScreen {
        -players: List~Player~
        -oceanPlayer: MediaPlayer
        -fireworkClip: AudioClip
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

    MainMenuScreen o-- CloudParticle : contains
    MainMenuScreen o-- BananaButton : uses
    EndingScreen o-- FireworkCanvas : contains
    EndingScreen o-- BananaButton : uses

    MainMenuScreen ..> FontLoader : uses
    EndingScreen ..> SoundManager : uses
    EndingScreen ..> ImageUtils : uses
```

## Component Descriptions

### Modular Architecture (No God Class)
The system avoids the "God Class" anti-pattern by distributing responsibilities across specialized managers and context objects:

- **Logic Separation:** 
    - `BuildManager` handles construction rules and resource costs.
    - `ScoreManager` manages Victory Points and special card achievements (Longest Road, Largest Army).
    - `TurnManager` (not shown) controls game phases and player rotations.
- **Data Encapsulation:** `GameState` and `BoardContext` act as data containers with minimal logic, delegating actual operations to the managers to maintain high cohesion.
- **Player System:** The `Player` interface ensures that both `HumanPlayer` and `BotPlayer` are treated uniformly by the game engine. The **Strategy Pattern** isolates AI logic (`PlayerStrategy`) from the player state.
- **GUI Layer:** Screen logic is decoupled into specific classes (`MainMenuScreen`, `EndingScreen`) that inherit from `BaseScreen` or `AnimatedScreen`.

### Building Hierarchy
- **Watchtower:** The primary settlement building. It provides 1 Victory Point.
- **Laboratory:** An upgraded version of the Watchtower. It provides 2 Victory Points and increased resource production.
- **Road:** Connecting infrastructure. While it provides no direct Victory Points, it is essential for expanding and competing for the "Longest Road" achievement.

### GUI & Visual Effects
- **BananaButton:** A customized JavaFX `Button` that provides a consistent "Banana Theme" look and feel across the application.
- **Particle Systems:** `CloudParticle` and `FireworkCanvas` provide dynamic visual interest to the Main Menu and Ending screens respectively, utilizing the JavaFX `Canvas` API for performance.
- **Utility Support:** `FontLoader`, `ImageUtils`, and `SoundManager` provide a centralized way to manage assets, ensuring they are loaded efficiently and available globally.
