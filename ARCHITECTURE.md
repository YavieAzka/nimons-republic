# Banana Republic Architecture

This document describes the core class structure and relationships of the Banana Republic game.

## Class Diagram

```mermaid
classDiagram
    %% Core Interfaces
    class Player {
        <<interface>>
        +getName() String
        +getColor() PlayerColor
        +getScore() int
        +getBuildings() List~Building~
        +hasLongestRoad() boolean
        +getKnightCardsPlayed() int
    }

    class PlayerStrategy {
        <<interface>>
        +decideAction(GameState) Action
    }

    %% Player Implementation
    class HumanPlayer {
        -String name
        -PlayerColor color
        +HumanPlayer(name, color)
    }

    class BotPlayer {
        -PlayerStrategy strategy
        +BotPlayer(name, color, strategy)
    }

    Player <|.. HumanPlayer
    Player <|.. BotPlayer
    BotPlayer --> PlayerStrategy : uses

    class DefaultBotStrategy {
        +decideAction(GameState)
    }
    PlayerStrategy <|.. DefaultBotStrategy

    %% Buildings
    class Building {
        <<abstract>>
        -Player owner
        +getOwner() Player
        +getVictoryPoints()* int
        +getBuildingType()* String
    }

    class Road {
        -int pathId
        +getPathId() int
    }

    class Watchtower {
        -int intersectionId
    }

    class Laboratory {
        -int intersectionId
    }

    Building <|-- Road
    Building <|-- Watchtower
    Building <|-- Laboratory
    Player "1" --> "*" Building : owns

    %% Logic Managers
    class ScoreManager {
        -GameState gameState
        -LongestRoadCalculator longestRoadCalc
        +getTotalVP(Player) int
        +recalculateLongestRoad()
        +recalculateLargestArmy()
        +hasWon(Player) boolean
    }

    class BuildManager {
        -GameState gameState
        -Board board
        -ScoreManager scoreManager
        -BuildValidator validator
        +buildRoad(Player, Path, free) BuildResult
        +buildSettlement(Player, Intersection, setup) BuildResult
        +buildCity(Player, Intersection) BuildResult
        +canBuildRoad(Player) boolean
        -chargePlayer(Player, cost)
    }

    %% Logic Relationships
    BuildManager --> ScoreManager : notifies of VP changes
    BuildManager --> Player : deducts resources
    ScoreManager --> Player : updates VP/Special Cards

    %% GUI Screens
    class BaseScreen {
        <<abstract>>
        #buildUI()*
    }

    class AnimatedScreen {
        <<abstract>>
        +start()
        +stop()
    }

    BaseScreen <|-- AnimatedScreen

    class MainMenuScreen {
        -MainMenuController controller
        +MainMenuScreen()
    }

    class MainMenuController {
        +bindPlay(BananaButton)
        +bindExit(BananaButton)
    }

    class LobbyScreen {
        -LobbyController controller
        +LobbyScreen()
    }

    class LobbyController {
        -MapGeneratorPlugin loadedMapPlugin
        -PlayerStrategy loadedBotPlugin
        +handleStartGame()
        +handleBack()
        +handleLoadMapPlugin()
    }

    AnimatedScreen <|-- MainMenuScreen
    BaseScreen <|-- LobbyScreen
    
    MainMenuScreen --> MainMenuController : wires
    LobbyScreen --> LobbyController : wires
    
    %% Navigation & Creation
    class SceneManager {
        <<singleton>>
        +setScreen(Screen, Node)
        +navigate(Screen)
    }

    MainMenuController ..> SceneManager : navigates
    LobbyController ..> SceneManager : navigates
    LobbyController ..> Player : creates initial players
```

## Component Descriptions

### Core Model
- **Player Interface:** Defines the shared behavior for both Human and AI players.
- **Buildings:** A hierarchy representing objects placed on the board. `Roads` provide connectivity, while `Watchtowers` and `Laboratories` provide Victory Points (VP).
- **Strategy Pattern:** Used by `BotPlayer` to delegate decision-making logic, allowing for easy plugin-based AI extensions.

### Logic Managers
- **BuildManager:** Handles the complex rules of construction, resource costs, and building limits. It ensures all placements are valid according to game rules.
- **ScoreManager:** Tracks the state of the game in terms of progress. It manages the "Longest Road" and "Largest Army" special awards and checks for winning conditions.

### GUI Layer
- **SceneManager:** A central hub for managing screen transitions and maintaining the JavaFX Stage.
- **LobbyController:** The setup phase controller. It handles player naming, color selection, and dynamic loading of JAR plugins for custom maps or bot strategies.
