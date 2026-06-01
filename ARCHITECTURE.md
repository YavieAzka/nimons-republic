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

    GameFacade --|> GameState : implements
    GameFacade o-- TurnManager : uses
    GameFacade o-- BuildManager : uses
    GameFacade o-- ScoreManager : uses
    GameFacade o-- ProductionManager : uses
    GameFacade o-- CardManager : uses
    GameFacade o-- RobberManager : uses
    GameFacade o-- TradeManager : uses
    GameFacade o-- SaveLoadService : uses
    GameFacade o-- GameEventBus : uses

    BuildManager o-- ScoreManager : uses
    BuildManager o-- GameState : uses
    ScoreManager o-- GameState : uses
    
    BaseScreen <|-- AnimatedScreen
    AnimatedScreen <|-- MainMenuScreen
    AnimatedScreen <|-- EndingScreen
    BaseScreen <|-- LobbyScreen
    
    LobbyScreen o-- LobbyController : uses
    LobbyController ..> GameFacade : initializes
    EndingScreen o-- Player : displays
    MainMenuScreen o-- MainMenuController : uses
    
    SceneManager o-- BaseScreen : manages
    SceneManager ..> SoundManager : uses
    FireworkCanvas ..> SoundManager : uses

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

    %% Class: GameFacade
    class GameFacade {
        <<singleton>>
        -turnManager: TurnManager
        -productionManager: ProductionManager
        -buildManager: BuildManager
        -scoreManager: ScoreManager
        -cardManager: CardManager
        -robberManager: RobberManager
        -tradeManager: TradeManager
        -saveLoadService: SaveLoadService
        -bus: GameEventBus
        +init(...) void
        +startGame() void
        +endTurn(Player p) void
        +rollDice(Player p, int d1, int d2) void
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

    %% Class: TurnManager
    class TurnManager {
        -turnContext: TurnContext
        -currentPlayerIndex: int
        -currentPhase: TurnPhase
        +startGame() void
        +nextTurn() void
        +rollDice() void
    }

    %% Class: ProductionManager
    class ProductionManager {
        -board: Board
        -playerContext: PlayerContext
        -economyContext: EconomyContext
        +produce(int diceTotal) void
        +giveInitialResources(Player p, int interId) void
    }

    %% Class: TradeManager
    class TradeManager {
        -gameState: GameState
        -board: Board
        +getEligibleTradeTargets(Player, List, Map) List~Player~
        +canAcceptTrade(Player, Map) boolean
        +validateTradeOffer(Map, Map) void
        +acceptPlayerTrade(Player, Player, Map, Map) void
        +getBestPortRatio(Player, ResourceType) int
        +doMaritimeTrade(Player, ResourceType, int, ResourceType, int, int) void
        +canDoMaritimeTrade(Player, ResourceType, ResourceType) boolean
    }

    %% Class: SaveLoadService
    class SaveLoadService {
        +save(String, TurnContext, BoardContext, PlayerContext, EconomyContext, CardContext, Board, Deck) void
        +load(String) void
        -setPrivateField(Object, String, Object) void
        -getPrivateField(Object, String) Object
        -createCardByName(String) ExperimentCard
    }

    %% Class: GameEventBus
    class GameEventBus {
        <<singleton>>
        -subscribers: Map~EventType, List~
        +publish(GameEvent e) void
        +subscribe(EventType type, Consumer handler) void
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

    class MainMenuController {
        -screen: MainMenuScreen
        +bindNewGame(BananaButton) void
        +bindLoadGame(BananaButton) void
        +bindExit(BananaButton) void
    }

    class LobbyScreen {
        +LobbyScreen()
        #buildUI() void
    }

    class LobbyController {
        -playerCount: int
        -playerTypes: String[]
        -selectedColors: String[]
        -loadedMapPlugin: MapGeneratorPlugin
        -loadedBotPlugin: PlayerStrategy
        +initialize() void
        +handleStartGame() void
        +handleLoadMapPlugin() void
        +handleLoadBotPlugin() void
        +handleBack() void
        +updatePlayerRows() void
    }

    class GameScreen {
        -facade: GameFacade
        -renderer: GameBoardRenderer
        -bottomBar: GameBottomBar
        -rightPanel: GameRightPanel
        -clickMode: ClickMode
        #buildUI() void
        -subscribeToEvents() void
        -handleRollDice() void
        -onTurnStarted(GameEvent) void
        -handleIntersectionClick(double, double) void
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
    class SceneManager {
        <<singleton>>
        -screens: Map~Screen, BaseScreen~
        +navigate(Screen s) void
        +setScreen(Screen s, BaseScreen bs) void
    }

    class SoundManager {
        <<singleton>>
        +playBgm(String path) void
        +playSfx(String path) void
        +stopBgm() void
    }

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
    SceneManager ..> SoundManager : uses
    FireworkCanvas ..> SoundManager : uses
```

## Penjelasan Kelas (Class Details)

### Core Systems & Logic

#### GameFacade (Singleton)
GameFacade bertindak sebagai pusat saraf aplikasi yang menyatukan seluruh komponen logika bisnis ke dalam satu antarmuka yang kohesif. Dengan mengimplementasikan antarmuka `GameState`, ia menyediakan titik akses terpusat bagi lapisan GUI untuk berinteraksi dengan berbagai manajer khusus tanpa perlu mengetahui detail implementasi di baliknya.

Atribut dalam kelas ini sangat kaya, mencakup referensi ke seluruh manajer inti (`TurnManager`, `BuildManager`, `ProductionManager`, dsb.) serta berbagai objek konteks yang menyimpan status permainan. Ia menggunakan pola singleton untuk memastikan konsistensi data di seluruh aplikasi, bertindak sebagai pintu gerbang utama untuk eksekusi aksi pemain dan pengambilan status global.

Metode utamanya meliputi fungsi inisialisasi kompleks `init()` yang merakit seluruh manajer, serta metode operasional seperti `rollDice()`, `buildRoad()`, dan `endTurn()`. Facade ini juga bertanggung jawab untuk menjembatani komunikasi antar manajer melalui sistem callback dan manajemen event, memastikan bahwa perubahan di satu sistem (seperti pembangunan jalan) memicu pembaruan yang tepat di sistem lain (seperti perhitungan skor).

#### GameEventBus (Singleton)
GameEventBus adalah infrastruktur komunikasi asinkron yang menerapkan pola desain *Publish-Subscribe*. Komponen ini memungkinkan berbagai bagian aplikasi yang tidak saling berhubungan untuk berkomunikasi secara longgar (*loose coupling*), yang sangat penting untuk menjaga modularitas sistem saat menangani kejadian game yang kompleks.

Atribut internalnya terdiri dari pemetaan (`Map`) antara tipe kejadian (`EventType`) dengan daftar pelanggan (*subscribers*) yang tertarik pada kejadian tersebut. Setiap pelanggan mendaftarkan fungsi *callback* yang akan dieksekusi setiap kali kejadian yang relevan dipublikasikan ke bus, memungkinkan sistem GUI untuk bereaksi terhadap perubahan logika secara otomatis.

Metode `publish(GameEvent e)` digunakan untuk menyiarkan pesan ke seluruh sistem, sementara `subscribe()` digunakan oleh komponen (seperti `BotManager` atau perender GUI) untuk mendengarkan perubahan tertentu. Infrastruktur ini memastikan bahwa logika bisnis tidak perlu memiliki referensi langsung ke komponen UI, sehingga memudahkan pengujian dan pemeliharaan kode.

#### Player (Interface)
Player adalah antarmuka (contract) utama yang mendefinisikan seluruh perilaku dan identitas pemain dalam ekosistem Banana Republic. Antarmuka ini dirancang untuk memastikan bahwa sistem inti seperti perolehan sumber daya, pembangunan, dan perhitungan skor dapat berinteraksi dengan subjek pemain secara polimorfis, tanpa perlu membedakan apakah subjek tersebut dikendalikan oleh manusia secara interaktif atau oleh algoritma bot.

Atribut dalam antarmuka ini direpresentasikan melalui sekumpulan metode akses (getter) dan modifikasi (setter) untuk mengelola status internal pemain. Properti yang dilacak meliputi identitas dasar (nama dan warna), inventaris sumber daya (kayu, batu bata, gandum, pisang, bijih), jumlah bangunan yang telah didirikan (pipa, pos pantau, laboratorium), hingga pencapaian kompetitif seperti panjang jalan dan jumlah kartu penjaga yang telah dimainkan.

Metode yang paling krusial dalam antarmuka ini mencakup pengelolaan siklus hidup kartu temuan melalui `addExperimentCardBoughtThisTurn()`, `isBoughtThisTurn()`, dan `clearBoughtThisTurnFlags()`. Selain itu, terdapat fungsi untuk melacak status kemenangan melalui `getBuildingVP()`, `getSecretVictoryPoints()`, serta metode boolean untuk mengecek kepemilikan gelar "Jalan Terpanjang" atau "Pasukan Terbesar" yang menentukan total poin akhir.

#### HumanPlayer
HumanPlayer adalah implementasi konkret dari antarmuka Player yang merepresentasikan pemain manusia. Kelas ini berfungsi sebagai wadah penyimpanan status (state holder) yang pasif terhadap logika permainan namun aktif dalam merespons instruksi dari pengontrol antarmuka pengguna (GUI). Ia menyimpan seluruh riwayat aset dan pencapaian pemain secara mendetail untuk memastikan integritas data selama sesi permainan berlangsung.

Struktur atribut dalam kelas ini melibatkan penggunaan `Map<ResourceType, Integer>` untuk menyimpan jumlah sumber daya secara efisien dan `List<ExperimentCard>` untuk mengelola kartu di tangan. Terdapat juga set khusus `boughtThisTurn` yang bertugas melacak kartu mana saja yang baru diperoleh agar tidak bisa langsung dimainkan pada giliran yang sama, sesuai dengan regulasi permainan yang berlaku.

Metode dalam kelas ini secara langsung mengimplementasikan logika penambahan dan pengurangan aset. Misalnya, metode `addResource()` dan `removeResource()` memastikan saldo sumber daya tidak pernah negatif, sementara metode seperti `incrementSettlementCount()` dan `incrementCityCount()` digunakan oleh BuildManager untuk memperbarui limitasi fisik bangunan yang bisa didirikan oleh pemain tersebut di atas papan.

#### BotPlayer
BotPlayer adalah implementasi Player yang didesain untuk dikendalikan secara otomatis oleh kecerdasan buatan. Secara fungsional, BotPlayer memiliki kemampuan data yang identik dengan HumanPlayer, namun ia dilengkapi dengan komponen strategi yang memungkinkannya mengambil keputusan tanpa masukan dari manusia. Hal ini memungkinkan permainan tetap berjalan meskipun jumlah pemain manusia tidak mencukupi atau untuk menyediakan tantangan melawan komputer.

Atribut pembeda utama pada kelas ini adalah adanya referensi ke objek `PlayerStrategy`. Strategi ini bertindak sebagai "komponen otak" yang dapat diganti secara dinamis (pluggable), memungkinkan bot yang sama memiliki perilaku yang berbeda (misalnya agresif atau defensif) hanya dengan mengganti implementasi strateginya. Selain itu, ia tetap menyimpan data standar seperti nama, warna, dan inventaris sumber daya layaknya pemain normal.

Metode sentral dalam kelas ini adalah `executeTurn(GameState state)` yang bertugas memicu siklus pengambilan keputusan. Saat metode ini dipanggil, bot akan membaca kondisi permainan saat ini (papan, sumber daya lawan, dsb.) melalui objek `GameState` dan kemudian mengeksekusi serangkaian perintah melalui `GameFacade`. Ia juga memiliki metode `getStrategyName()` yang digunakan oleh UI untuk memberikan informasi kepada pemain mengenai jenis kecerdasan buatan yang sedang dihadapi.

#### PlayerStrategy (Interface)
PlayerStrategy adalah antarmuka yang mengabstraksi logika pengambilan keputusan AI dari struktur data pemain. Dengan memisahkan "apa itu pemain" (BotPlayer) dan "bagaimana pemain itu bertindak" (PlayerStrategy), arsitektur ini menerapkan Pola Desain Strategy yang memungkinkan pengembang untuk menambahkan jenis AI baru tanpa harus memodifikasi kelas pemain yang sudah ada atau logika inti permainan.

Antarmuka ini tidak memiliki atribut data internal, melainkan hanya mendefinisikan kontrak perilaku. Fokus utamanya adalah menerima input berupa status permainan yang komprehensif dan menghasilkan serangkaian aksi yang legal sesuai dengan aturan yang berlaku. Ini memastikan bahwa setiap bot, seberapa kompleks pun algoritmanya, akan selalu mengikuti protokol giliran yang konsisten.

Metode utama dalam antarmuka ini adalah `takeTurn(GameState state, Player player)`. Di dalam implementasi metode ini, bot akan mengevaluasi apakah ia harus melempar dadu, membangun jalan, meng-upgrade bangunan, atau melakukan perdagangan sumber daya. Selain itu, terdapat metode `getStrategyName()` yang mengembalikan identitas tekstual dari strategi tersebut, yang mempermudah identifikasi saat dimuat melalui sistem plugin eksternal.

#### BotManager
BotManager bertindak sebagai konduktor utama yang mengorkestrasi aktivitas seluruh bot di dalam permainan secara otomatis. Kelas ini dirancang sebagai jembatan antara mesin permainan (game engine) dan entitas BotPlayer, memastikan bahwa setiap kali giliran berpindah ke bot, instruksi yang tepat dikirimkan dan dieksekusi tanpa memerlukan interaksi manual dari pengguna di layar.

Atribut penting dalam kelas ini adalah referensi ke `GameFacade` untuk mengeksekusi perintah sistem dan `GameEventBus` untuk memantau kejadian di dalam game secara real-time. Ia juga menyimpan `lastProcessedKey` yang berfungsi sebagai mekanisme pengaman (throttle) untuk memastikan bahwa satu instruksi giliran tidak dieksekusi berulang kali oleh bot yang sama dalam satu fase yang singkat.

Metode utama `handleTurnStarted()` secara otomatis terpicu setiap kali ada event pergantian giliran. Jika pemain saat ini adalah bot, BotManager akan memberikan jeda singkat (menggunakan `PauseTransition`) untuk kenyamanan visual pemain manusia sebelum memanggil metode `executeNormalTurn()` atau `executeSetupTurn()`. Ia juga menangani kejadian khusus seperti pelemparan dadu angka 7 melalui `handleDiceSeven()`, di mana ia akan memerintahkan semua bot untuk membuang kartu jika melebihi batas hand limit.

#### BuildManager
BuildManager adalah manajer khusus yang memegang otoritas penuh atas seluruh regulasi ekonomi dan konstruksi di Banana Republic. Kelas ini menerapkan prinsip tanggung jawab tunggal (Single Responsibility) dengan memusatkan logika biaya, validasi lokasi, dan batasan jumlah bangunan di satu tempat, sehingga kelas `Player` atau `Board` tidak terbebani oleh logika transaksi yang kompleks.

Atribut internal kelas ini menyimpan referensi ke `GameState` untuk mengubah kondisi dunia, `Board` untuk memvalidasi koordinat peta, dan `ScoreManager` untuk memperbarui poin segera setelah pembangunan selesai. Ia juga mendefinisikan konstanta biaya sumber daya untuk setiap tipe bangunan (misal: jalan butuh 1 kayu dan 1 batu bata) serta batas maksimal bangunan yang diizinkan per pemain.

Metode aksi utamanya meliputi `buildRoad()`, `buildSettlement()`, dan `buildCity()`, yang masing-masing akan melakukan pengecekan saldo sumber daya sebelum memodifikasi data papan. Selain itu, terdapat metode prediktif seperti `canBuildRoad()` atau `canBuyDevelopmentCard()` yang sangat penting bagi antarmuka pengguna (UI) untuk menentukan apakah sebuah tombol aksi harus diaktifkan atau dinonaktifkan berdasarkan status pemain saat ini.

#### ScoreManager
ScoreManager adalah unit analisis yang bertanggung jawab untuk melacak, menghitung, dan memverifikasi poin kemenangan (Victory Points) dari seluruh pemain. Dalam arsitektur Banana Republic, skor bersifat dinamis dan tidak hanya berasal dari bangunan statis, melainkan juga dari pencapaian kompetitif yang bisa berpindah tangan, sehingga kelas ini harus selalu memantau setiap perubahan signifikan di papan permainan.

Atribut utamanya mencakup akses ke `GameState` dan penggunaan `LongestRoadCalculator` yang mengandung algoritma pencarian jalur (seperti DFS) untuk menentukan rute jalan tak terputus yang paling panjang. Ia juga menyimpan ambang batas kemenangan (Winning VP) dan nilai poin untuk kartu spesial seperti "Jalan Terpanjang" dan "Pasukan Terbesar".

Metode `getTotalVP()` digunakan untuk merekapitulasi seluruh poin dari bangunan (Pos Pantau/Laboratorium), kartu rahasia, dan kartu spesial. Metode kritis lainnya adalah `recalculateLongestRoad()` dan `recalculateLargestArmy()` yang secara otomatis akan memindahkan kepemilikan kartu prestasi jika ada pemain lain yang berhasil melampaui rekor pemegang kartu saat ini. Ia juga memicu event `VICTORY_DECLARED` melalui event bus jika ditemukan pemain yang mencapai skor 10.

#### TurnManager
TurnManager adalah pengelola aliran waktu dan urutan pemain dalam permainan. Ia memastikan bahwa aturan giliran dipatuhi, termasuk transisi antar fase permainan (seperti Fase Setup, Fase Roll, dan Fase Trade/Build) serta rotasi pemain searah jarum jam atau pola *snake* saat inisialisasi awal.

Atribut intinya mencakup `TurnContext` yang menyimpan status kronologis permainan dan daftar urutan pemain. Ia melacak siapa pemain aktif saat ini dan fase apa yang sedang berlangsung, memastikan bahwa aksi pemain (seperti membangun atau berdagang) hanya diizinkan pada waktu yang tepat sesuai dengan status fase tersebut.

Metode `startGame()` memulai siklus permainan, sementara `nextTurn()` menangani logika perpindahan giliran ke pemain berikutnya. Ia juga memiliki peran vital dalam menangani pelemparan dadu melalui metode `rollDice()`, yang kemudian akan memicu berbagai logika produksi sumber daya atau aktifasi perampok tergantung pada hasil angka yang muncul.

#### ProductionManager
ProductionManager bertanggung jawab atas seluruh mekanisme ekonomi yang berkaitan dengan perolehan sumber daya dari alam. Ia bertindak sebagai jembatan antara angka dadu yang muncul dengan distribusi komoditas kepada para pemain yang memiliki bangunan di sekitar lokasi ubin yang berproduksi.

Atribut utamanya meliputi akses ke objek `Board` untuk memetakan ubin ke persimpangan, serta berbagai konteks ekonomi untuk memperbarui saldo bank dan pemain. Ia menyimpan logika tentang bagaimana ubin "pisang", "kayu", atau "bijih" menghasilkan sumber daya bagi para pemilik Pos Pantau dan Laboratorium yang bersentuhan dengan ubin tersebut.

Metode sentralnya adalah `produce(int diceTotal)`, yang dipanggil setiap kali dadu dilempar. Metode ini akan mencari semua ubin dengan angka yang cocok, mengidentifikasi semua bangunan milik pemain di sekitarnya, dan memberikan jumlah sumber daya yang tepat (1 untuk Pos Pantau, 2 untuk Laboratorium). Ia juga memiliki metode `giveInitialResources()` untuk memberikan modal awal kepada pemain pada putaran kedua fase setup.

#### TradeManager
TradeManager bertanggung jawab atas seluruh sistem perdagangan dalam permainan Banana Republic, baik perdagangan antar-pemain (Domestic Trade) maupun perdagangan dengan bank (Maritime Trade). Manajer ini menerapkan validasi aturan bisnis yang ketat (seperti larangan pemberian kartu secara cuma-cuma atau penukaran sumber daya sejenis) serta menghitung rasio pelabuhan terbaik yang dimiliki oleh pemain (2:1, 3:1, atau 4:1) berdasarkan lokasi persimpangan yang dikuasai.

#### SaveLoadService
SaveLoadService adalah komponen infrastruktur yang bertanggung jawab untuk menyimpan (Save) dan memuat kembali (Load) status permainan lengkap ke/dari file eksternal dalam format JSON menggunakan pustaka Gson. Kelas ini menggunakan Data Transfer Objects (DTO) datar untuk menghindari referensi sirkular dan memanfaatkan mekanisme refleksi Java untuk memulihkan status terenkapsulasi secara aman dari berbagai konteks permainan (`TurnContext`, `BoardContext`, `PlayerContext`, `EconomyContext`, dan `CardContext`).

### Building Hierarchy

#### Building (Abstract)
Building merupakan kelas dasar abstrak yang mewakili semua entitas fisik milik pemain yang dapat ditempatkan di atas koordinat papan permainan. Sebagai kelas induk, ia menyediakan struktur data fundamental yang dibutuhkan oleh semua jenis bangunan, memastikan konsistensi dalam cara sistem melacak kepemilikan dan menghitung kontribusi bangunan terhadap skor total pemain.

Satu-satunya atribut utama yang dimiliki oleh kelas ini adalah referensi ke objek `Player` sebagai pemilik (`owner`). Atribut ini sangat vital karena digunakan oleh sistem produksi untuk menentukan siapa yang berhak menerima sumber daya saat dadu dilempar, serta oleh sistem rendering untuk menentukan warna apa yang harus ditampilkan pada komponen UI bangunan tersebut di peta.

Metode yang didefinisikan dalam kelas ini meliputi getter standar untuk pemilik, serta dua metode abstrak wajib: `getVictoryPoints()` dan `getBuildingType()`. Metode abstrak ini memaksa setiap kelas turunan (seperti Road atau Watchtower) untuk memberikan nilai poin dan identitas tipe bangunan masing-masing, memungkinkan sistem pemrosesan skor untuk menghitung poin secara polimorfis tanpa perlu mengetahui tipe spesifik bangunan tersebut.

#### Road
Road (Pipa Transportasi) adalah jenis bangunan infrastruktur yang berfungsi menghubungkan titik-titik persimpangan di atas papan. Meskipun secara mandiri jalan tidak memberikan poin kemenangan langsung kepada pemiliknya, ia merupakan prasyarat mutlak bagi ekspansi wilayah dan merupakan komponen utama dalam kompetisi untuk mendapatkan poin tambahan dari gelar "Jalan Terpanjang".

Atribut spesifik yang dimiliki oleh kelas ini adalah `pathId` yang merepresentasikan identitas unik dari sisi (edge) ubin heksagon tempat jalan tersebut berdiri. Identitas ini digunakan oleh mesin permainan untuk memetakan hubungan antar jalan dan mendeteksi apakah sebuah rute pembangunan valid atau terputus oleh bangunan lawan.

Implementasi metode `getVictoryPoints()` pada kelas ini selalu mengembalikan angka 0, menegaskan perannya sebagai alat bantu ekspansi daripada sumber poin langsung. Metode `getPathId()` dan `getOwner()` sering diakses oleh `LongestRoadCalculator` saat melakukan iterasi pencarian jalur untuk menghitung seberapa jauh jangkauan infrastruktur yang telah dibangun oleh seorang pemain.

#### Watchtower
Watchtower (Pos Pantau) adalah unit pemukiman dasar dan merupakan sumber utama pendapatan sumber daya bagi pemain. Setiap pos pantau yang didirikan di persimpangan ubin akan memberikan hasil produksi setiap kali angka dadu yang sesuai dengan ubin di sekitarnya muncul. Arsitekturnya dirancang agar pos ini dapat ditingkatkan menjadi laboratorium di masa mendatang.

Atribut utama kelas ini meliputi `intersectionId` yang menyimpan lokasi koordinat pada papan dan variabel boolean `upgraded` yang berfungsi sebagai penanda status. Penanda ini digunakan untuk memberi tahu sistem rendering bahwa pos pantau tersebut secara logis sudah tidak aktif lagi di lokasi tersebut karena telah digantikan oleh struktur yang lebih besar, meskipun datanya mungkin masih tersimpan dalam riwayat.

Metode `getVictoryPoints()` pada kelas ini memberikan kontribusi 1 poin terhadap total skor pemain. Selain itu, terdapat metode unik seperti `markUpgraded()` dan `isUpgraded()` yang memfasilitasi transisi status bangunan. Saat pos pantau dibangun, ia juga memicu pengecekan pada `ScoreManager` karena penempatannya dapat memutus rute jalan pemain lain, yang berpotensi mengubah peta persaingan poin prestasi.

#### Laboratory
Laboratory (Laboratorium) mewakili tingkat peradaban tertinggi dalam pembangunan pemukiman di Banana Republic. Sebagai peningkatan dari Pos Pantau, Laboratorium memberikan efisiensi dua kali lipat dalam hal produksi sumber daya dan poin kemenangan. Dalam struktur datanya, Laboratorium tidak berdiri sendiri melainkan seringkali membawa riwayat dari bangunan yang digantikannya.

Atribut penting dalam kelas ini adalah `intersectionId` sebagai penunjuk lokasi tetap dan referensi ke `sourceWatchtower` (pos pantau asal). Relasi ini memungkinkan sistem untuk mengembalikan status bangunan jika terjadi mekanisme tertentu atau sekadar untuk melacak riwayat pengembangan wilayah pemain di titik persimpangan tersebut.

Metode `getVictoryPoints()` pada Laboratorium mengembalikan nilai 2, yang merupakan nilai tertinggi untuk bangunan tunggal. Selain keunggulan skor, keberadaan laboratorium di papan permainan juga mempengaruhi logika `ProductionManager` (tidak dalam diagram ini), di mana setiap kali ubin di sekitarnya berproduksi, pemilik laboratorium akan menerima dua unit sumber daya, bukan satu.

### GUI & Visual Systems

#### BaseScreen (Abstract)
BaseScreen adalah fondasi bagi seluruh layar antarmuka dalam aplikasi Banana Republic yang berbasis JavaFX. Kelas abstrak ini menetapkan struktur standar untuk bagaimana sebuah layar harus dibangun, dimuat, dan diintegrasikan ke dalam sistem navigasi `SceneManager`, memastikan konsistensi perilaku di seluruh bagian aplikasi.

Atribut utama kelas ini adalah `#root` yang bertipe `Parent` (biasanya berupa `StackPane` atau `AnchorPane`). Atribut ini bertindak sebagai kontainer tingkat atas yang menampung seluruh elemen visual seperti tombol, teks, dan gambar. Dengan menyimpan referensi ini, sistem dapat dengan mudah menukar tampilan di jendela utama hanya dengan mengganti root node yang sedang aktif.

Metode abstrak `buildUI()` adalah metode siklus hidup paling penting yang harus diimplementasikan oleh setiap layar turunan. Di dalam metode ini, setiap layar bertanggung jawab untuk merakit komponen visualnya sendiri. Terdapat juga metode `getRoot()` yang bersifat final, digunakan oleh sistem navigasi untuk mengambil layout yang telah dirakit and menampilkannya kepada pengguna.

#### AnimatedScreen (Abstract)
AnimatedScreen adalah spesialisasi dari BaseScreen yang dirancang khusus untuk layar yang membutuhkan pembaruan visual secara kontinu dan dinamis. Arsitektur ini sangat penting untuk layar yang menampilkan elemen seperti partikel, cuaca, atau animasi latar belakang yang harus berjalan lancar tanpa mengganggu responsivitas antarmuka pengguna utama.

Atribut kunci pada kelas ini adalah objek `timer` bertipe `AnimationTimer`. Objek ini merupakan loop internal JavaFX yang berjalan secara sinkron dengan refresh rate monitor (biasanya 60 frame per detik). Timer ini memastikan bahwa setiap perubahan posisi atau warna elemen visual dilakukan pada waktu yang tepat untuk menciptakan ilusi gerakan yang mulus bagi pemain.

Metode `start()` dan `stop()` bertugas mengelola siklus hidup animasi, memastikan sumber daya CPU tidak terbuang sia-sia saat layar tidak terlihat. Yang paling krusial adalah metode abstrak `tick(long now)` yang dipanggil pada setiap frame. Di dalam implementasi `tick`, layar turunan akan menghitung logika fisika sederhana (seperti pergerakan partikel) dan menggambar ulang elemen tersebut ke layar.

#### MainMenuScreen
MainMenuScreen adalah gerbang utama permainan yang menyambut pemain dengan estetika tematik Banana Republic. Selain menyediakan navigasi ke fitur utama, layar ini juga mendemonstrasikan kemampuan visual sistem melalui latar belakang pulau yang dinamis dengan awan-awan yang bergerak secara terus-menerus di langit.

Atribut internal kelas ini mencakup referensi ke `MainMenuController` untuk menangani logika klik tombol dan daftar `clouds` yang berisi kumpulan objek `CloudParticle`. Ia juga menggunakan `Canvas` sebagai kanvas gambar khusus agar perenderan awan yang berjumlah banyak tidak membebani sistem layout JavaFX yang berbasis node-tree.

Metode `buildUI()` pada kelas ini merakit tumpukan layer visual, mulai dari gambar latar belakang pulau hingga overlay tombol "New Game" dan "Load Game". Sementara itu, metode `tick(long now)` secara konsisten membersihkan canvas dan menggambar ulang posisi setiap awan yang telah diperbarui koordinatnya, menciptakan suasana atmosferik yang hidup sebelum permainan dimulai.

#### MainMenuController
MainMenuController bertugas sebagai jembatan antara elemen visual di menu utama dengan logika aplikasi. Ia memastikan pemisahan tanggung jawab (SRP) dengan menangani aksi pengguna di luar kelas tampilan `MainMenuScreen`.

Atribut utamanya adalah referensi ke `screen` untuk koordinasi transisi atau pembaruan status visual jika diperlukan.

Metode intinya meliputi `bindNewGame()` untuk mengarahkan pemain ke lobi, `bindLoadGame()` yang mengintegrasikan `FileChooser` untuk memulihkan sesi permainan dari file JSON, serta `bindExit()` yang memastikan aplikasi ditutup secara bersih melalui `Platform.exit()`.

#### LobbyScreen
LobbyScreen berfungsi sebagai ruang persiapan di mana pemain dapat mengatur konfigurasi sesi permainan sebelum benar-benar mendarat di pulau. Layar ini didesain secara modular menggunakan FXML untuk memudahkan penyesuaian tata letak yang kompleks, seperti daftar pemain yang dinamis dan panel pengaturan plugin eksternal.

Atribut utama kelas ini adalah root layout yang dimuat via FXML, serta ketergantungan erat pada `LobbyController`.

Metode `buildUI()` pada layar ini memicu proses loading FXML dan menginisialisasi elemen-elemen dasar yang tidak bisa di-handle secara murni oleh deklarasi statis, seperti pengaturan font kustom pada label-label dinamis.

#### LobbyController
LobbyController adalah pusat kendali logika untuk tahap persiapan permainan. Ia bertanggung jawab memvalidasi bahwa setiap pemain memiliki nama yang unik, warna yang berbeda, dan memastikan bahwa plugin yang dipilih valid untuk digunakan.

Atribut yang dikelola meliputi `playerCountCombo` untuk memilih jumlah peserta, `playerNames` (TextField), array `playerTypes` (Human/Bot/Off), serta referensi ke plugin yang dimuat secara dinamis (`loadedMapPlugin` dan `loadedBotPlugin`).

Metode kuncinya adalah `handleLoadMapPlugin()` dan `handleLoadBotPlugin()` untuk eksekusi Reflection JAR, `updatePlayerRows()` untuk menyembunyikan/menampilkan slot pemain secara real-time, serta `handleStartGame()` yang bertugas merakit objek `Board` dan `Player` sebelum berpindah ke layar permainan.

#### GameScreen
GameScreen adalah "pusat komando" visual selama permainan berlangsung. Ia mengintegrasikan peta, panel status, dan bar aksi ke dalam satu tampilan terpadu yang responsif terhadap setiap perubahan state permainan.

Atribut utamanya meliputi `facade` (koordinator logika), `renderer` (`GameBoardRenderer`), serta komponen UI `bottomBar` dan `rightPanel`. Ia juga menyimpan state visual seperti `clickMode` untuk membedakan apakah klik pemain bertujuan untuk membangun atau menggerakkan perampok.

Metode vitalnya meliputi `subscribeToEvents()` yang menghubungkan UI ke `GameEventBus`, `handleRollDice()` yang memicu sekuens animasi dadu, serta `onTurnStarted()` yang secara dinamis mengatur overlay perlindungan bot dan memperbarui instruksi permainan bagi pemain.

#### EndingScreen
EndingScreen adalah layar rekapitulasi yang muncul sebagai penutup dari sebuah sesi permainan. Layar ini dirancang untuk memberikan apresiasi kepada pemenang melalui visualisasi podium dan tabel skor yang mendetail, sekaligus memberikan efek perayaan yang megah melalui sistem kembang api yang dinamis.

Atribut pada kelas ini meliputi daftar `players` yang telah diurutkan berdasarkan skor akhir mereka, objek `FireworkCanvas` untuk perenderan partikel, serta sumber daya audio seperti `oceanPlayer` dan `fireworkClip`.

Metode utama meliputi `buildPodium()` untuk visualisasi juara, `buildScoreTable()` untuk rincian statistik poin (bangunan, jalan, kartu), serta loop `tick(long now)` yang memastikan kembang api terus menyala di latar belakang hingga pemain kembali ke menu utama.

#### BananaButton
BananaButton adalah komponen UI kustom yang dirancang untuk memberikan identitas visual yang konsisten bagi seluruh tombol di dalam game. Dengan membungkus tombol standar JavaFX, kelas ini memungkinkan pengembang untuk dengan mudah menerapkan gaya visual "Banana Theme" tanpa harus menulis ulang kode CSS yang panjang di setiap bagian aplikasi.

Atribut internal kelas ini melacak berbagai properti visual seperti `fontSize`, `borderRadius`, `borderColor`, dan palet warna untuk berbagai status tombol. Ia menyimpan nilai warna untuk kondisi normal, saat kursor berada di atas tombol (hover), dan saat tombol ditekan, sehingga transisi visual dapat dilakukan secara instan melalui kode Java.

Metode utamanya adalah `applyStyle(boolean hovered)` yang secara dinamis memodifikasi string gaya CSS inline pada tombol tersebut. Selain itu, ia menyediakan berbagai metode setter seperti `setColors()` dan `setFontSize()` yang memungkinkan pengembang untuk menyesuaikan ukuran dan skema warna tombol secara spesifik sesuai dengan konteks layar di mana tombol tersebut diletakkan.

#### CloudParticle
CloudParticle adalah entitas data sederhana yang merepresentasikan satu objek awan dalam simulasi latar belakang di menu utama. Kelas ini dirancang sangat ringan (lightweight) agar sistem dapat mengelola dan merender puluhan awan sekaligus tanpa menurunkan performa aplikasi secara keseluruhan.

Atribut yang dimiliki hanyalah koordinat posisi `x` dan `y` pada layar, serta nilai `speed` yang menentukan kecepatan gerak horizontalnya. Setiap objek awan juga biasanya memiliki variasi ukuran atau opasitas yang dihasilkan secara acak saat inisialisasi untuk menciptakan kesan kedalaman dan variasi visual di langit menu utama.

Metode `update(int sceneW)` bertanggung jawab untuk menggeser posisi koordinat `x` berdasarkan nilai kecepatan pada setiap frame. Jika posisi awan telah melampaui lebar layar, metode ini akan mereset posisinya kembali ke sisi kiri layar. Sementara itu, metode `draw(GraphicsContext gc)` berisi instruksi grafis untuk menggambar bentuk awan (biasanya berupa kumpulan elips putih) langsung ke objek GraphicsContext dari Canvas.

#### FireworkCanvas
FireworkCanvas adalah komponen grafis khusus yang bertugas merender sistem partikel kembang api yang kompleks. Dibangun di atas kelas `Canvas`, komponen ini mampu menangani ratusan partikel kecil yang bergerak secara independen dengan performa yang jauh lebih baik daripada menggunakan node-node JavaFX individual untuk setiap partikel.

Atribut utamanya adalah daftar `bursts` yang melacak setiap kejadian ledakan kembang api yang sedang aktif. Setiap ledakan menyimpan data partikel, warna, dan sisa waktu hidupnya (lifetime). Ia juga memiliki referensi ke dimensi layar untuk memastikan ledakan terjadi di dalam batas pandang pengguna.

Metode `tick(long now)` melakukan dua tugas utama pada setiap frame: memudarkan sedikit demi sedikit isi kanvas sebelumnya untuk menciptakan efek "jejak cahaya" (motion blur) dan memperbarui posisi setiap partikel berdasarkan gravitasi buatan. Metode `spawnBurst()` dipanggil secara berkala untuk memicu ledakan baru di posisi acak, menciptakan pertunjukan cahaya yang terus-menerus dan bervariasi selama layar penutup aktif.

### GUI Utilities

#### SceneManager (Singleton)
SceneManager adalah pusat navigasi aplikasi yang bertanggung jawab mengelola perpindahan antar layar (*Screen*) di dalam Stage utama JavaFX. Ia memastikan bahwa transisi antar menu, lobby, dan permainan berjalan mulus dengan mengelola instansi layar dalam sebuah Map internal.

Atribut utamanya adalah `screens` yang memetakan enum `Screen` ke objek `BaseScreen` terkait, serta referensi ke `Stage` utama JavaFX. Sebagai singleton, ia menyediakan titik akses tunggal untuk seluruh komponen aplikasi yang ingin berpindah tampilan.

Metode terpenting adalah `navigate(Screen s)`, yang akan mengambil layar dari memori dan memasangnya ke `Scene`. Di dalam metode ini, SceneManager juga sering berinteraksi dengan `SoundManager` untuk menghentikan atau memulai musik latar yang sesuai dengan suasana layar tujuan.

#### SoundManager (Singleton)
SoundManager adalah pusat kendali audio yang bertanggung jawab atas seluruh keluaran suara di dalam permainan. Dalam game yang kompleks, manajemen audio yang buruk dapat menyebabkan suara yang pecah atau tumpang tindih; SoundManager mencegah hal ini dengan mengatur saluran audio secara eksklusif untuk musik latar dan efek suara.

Atribut internalnya menyembunyikan referensi ke tipe data `MediaPlayer` untuk musik panjang dan `AudioClip` untuk suara singkat yang membutuhkan latensi rendah. Ia juga menyimpan pengaturan volume global yang dapat disesuaikan untuk menjaga kenyamanan pendengaran pemain selama sesi permainan berlangsung.

Metode `playBgm(String path)` secara otomatis akan menghentikan musik latar yang sedang berjalan dan memulai musik baru dengan efek transisi yang halus jika diperlukan. Sementara itu, metode `playSfx(String path)` memungkinkan pemutaran suara pendek secara instan (misal: bunyi klik atau ledakan) tanpa mengganggu musik latar yang sedang diputar. Ini memberikan dimensi pendengaran yang kaya yang melengkapi pengalaman visual permainan.

#### FontLoader (Singleton)
FontLoader adalah penyedia layanan tipografi yang memastikan aplikasi Banana Republic selalu menggunakan font kustom yang konsisten di semua platform sistem operasi. Dengan memusatkan pengelolaan font di satu tempat, pengembang dapat menjamin bahwa teks akan selalu terlihat sama, baik dijalankan di Windows, Linux, maupun MacOS.

Atribut internal kelas ini menyimpan referensi ke objek `Font` dari JavaFX yang telah dimuat ke dalam memori. Ia menggunakan pola singleton untuk memastikan bahwa file font eksternal (seperti format .ttf) hanya dibaca dari disk satu kali saja saat aplikasi pertama kali dijalankan, yang sangat menghemat memori dan waktu pemuatan.

Metode `init()` adalah pintu masuk utama untuk mendaftarkan file font ke dalam sistem runtime JavaFX. Setelah diinisialisasi, pengembang dapat menggunakan metode utilitas seperti `pixelBold(double size)` untuk mendapatkan font bergaya retro atau `inter(double size)` untuk font yang lebih modern dan bersih, yang kemudian dapat langsung diterapkan ke label, tombol, atau elemen teks lainnya.

#### ImageUtils (Utility)
ImageUtils merupakan sekumpulan alat bantu statis yang dirancang untuk menyederhanakan proses pengelolaan dan manipulasi aset gambar di dalam aplikasi. Kelas ini membantu mengurangi kode berulang yang biasanya muncul saat harus memuat gambar dari folder resources atau saat ingin memberikan efek visual sederhana pada gambar secara dinamis.

Kelas ini tidak menyimpan status data (stateless) karena murni berisi metode utilitas. Fokus utamanya adalah memberikan abstraksi di atas API JavaFX yang terkadang verbose saat berurusan dengan path file atau filter warna. Hal ini membuat kode di tingkat Controller menjadi lebih bersih dan mudah dibaca.

Metode `loadIcon()` memungkinkan pemuatan gambar dengan penyesuaian ukuran instan, sangat berguna untuk ikon tombol atau dialog. Metode unik lainnya adalah fungsi manipulasi pigmen seperti `applyGoldTint()` atau `applyGreenTintSilhouette()`, yang menggunakan filter warna untuk mengubah warna aset gambar tunggal (misal: ikon abu-abu menjadi emas) tanpa harus menyediakan banyak file gambar berbeda untuk setiap variasi warna.
