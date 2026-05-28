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

    %% Class: GUI Hierarchy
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
```

## Component Descriptions

### Modular Architecture (No God Class)
The system avoids the "God Class" anti-pattern by distributing responsibilities across specialized managers and context objects:

- **Logic Separation:** 
    - `BuildManager` handles construction rules and resource costs.
    - `ScoreManager` manages Victory Points and special card achievements.
    - `TurnManager` (not shown) controls game phases.
- **Data Encapsulation:** `GameState` and `BoardContext` act as data containers with minimal logic, delegating actual operations to the managers.
- **Player System:** The `Player` interface ensures that both `HumanPlayer` and `BotPlayer` are treated uniformly by the game engine, while the **Strategy Pattern** isolates AI logic from the player state.
- **GUI Layer:** Screen logic is decoupled into specific classes (`MainMenuScreen`, `EndingScreen`) and coordinated by a `SceneManager`.

