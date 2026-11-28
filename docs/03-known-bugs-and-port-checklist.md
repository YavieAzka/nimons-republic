# 03 — Daftar Bug, Technical Debt, & Checklist Perbaikan (Versi Java)

Catatan seluruh bug dan kelemahan yang ditemukan langsung di kode sumber Java agar **tidak ikut terulang** pada *remake* Godot + GDScript (atau bisa diperbaiki terlebih dahulu bila ingin merapikan versi Java).

---

## 1. Bug Kritis di Core Engine
- [ ] **`VictoryPointCard` tidak pernah memberi +1 Secret VP**: `ScoreManager.getTotalVP()` membaca `player.getSecretVictoryPoints()`, tetapi `player.addSecretVP(1)` tidak pernah dipanggil saat draw (`CardManager.drawCard`), beli (`BuildManager.buyDevelopmentCard`), ataupun play (`VictoryPointCard.applyEffect`).
  - *Perbaikan di Godot*: Hitung Secret VP langsung dari jumlah `VictoryPointCard` yang dimiliki pemain (atau panggil increment saat draw + langsung cek kemenangan jika giliran pemain tersebut).
- [ ] **Game ke-2 gagal dimulai (`GameFacade.reset()` tidak dipanggil)**: Navigasi kembali dari `EndingScreen` → `MainMenu` → `Lobby` → `GameScreen` membuat `facade.getTurnManager() != null`, sehingga `GameScreen` masuk cabang *loaded game* dan memuat state game lama.
  - *Perbaikan di Godot*: Pastikan state game selalu diinstansiasi bersih (`GameSession.new()`) setiap kali memulai New Game atau Load Game.
- [ ] **Timer habis melewati cleanup `GameFacade.endTurn()`**: `TradePhase` mengoper `turnManager::endTurn` ke `TimerService`, sehingga `cardManager.onTurnEnd()` (reset `cardPlayedThisTurn` & `boughtThisTurn`) serta event `TURN_ENDED` tidak dijalankan saat waktu habis.
  - *Perbaikan di Godot*: Satu pintu tunggal `GameController.end_turn()` untuk tombol End Turn, akhir giliran Bot, maupun sinyal `timeout` dari Timer.
- [ ] **`BuildManager.buildCity()` tidak memanggil `scoreManager.checkWin(player)`**: Berbeda dengan `buildSettlement()`, kemenangan akibat upgrade ke Laboratorium tertunda hingga End Turn.
  - *Perbaikan di Godot*: Cek kemenangan setiap kali ada perubahan VP (build watchtower, upgrade lab, draw VP card, klaim Longest Road, klaim Largest Army).
- [ ] **State Robber awal tidak konsisten**: `GameScreen` membuat `BoardContext` dengan `robberHexId = -1` (padahal tile Desert ID 0 memiliki `hasRobber = true`) dan men-hardcode `renderer.setRobberTileId(0)`. Saat load game, `renderer.setRobberTileId()` tidak dipanggil sehingga robber tak terlihat sampai dipindahkan.
  - *Perbaikan di Godot*: Single source of truth — posisi robber hanya disimpan di satu variabel `board.robber_tile_id` yang langsung dibaca renderer dan `ProductionManager`.
- [ ] **Save/Load tidak sinkron & parsial**:
  - `GameFacade.setLongestRoadHolder`/`setLargestArmyHolder` tidak memperbarui `CardContext`, padahal `SaveLoadService.save()` membaca dari `CardContext` (tersimpan `null`).
  - `SaveLoadService.load()` selalu membuat `StandardMapGenerator` jika board null (custom map plugin hilang), tidak menyimpan langkah internal `SetupPhase`, dan `GameScreen.buildUI()` memanggil `bus.clearAll()` setelah load sehingga menghapus listener internal.
  - *Perbaikan di Godot*: Serialisasi seluruh `Board` (termasuk koordinat tile & harbor) + state `SetupPhase` + achievement holders dari single source of truth.
- [ ] **`BotPlayer` tidak meng-override `equals`/`hashCode`** (berbeda dengan `HumanPlayer` yang membandingkan berdasarkan `name`).
- [ ] **`GameFacade.playKnightCard()` publish `KNIGHT_PLAYED` dua kali** (di `RobberManager.handleKnightCard()` dan di `GameFacade`).

---

## 2. Bug di Lapisan GUI JavaFX
- [ ] **Tidak bisa keluar dari `GameScreen`**: Window bertipe `StageStyle.UNDECORATED`, sementara tombol `EXIT` di `PluginDialogController` hanya menutup overlay settings.
- [ ] **`EndingScreen` double-init & audio bocor**: `BaseScreen` memanggil `buildUI()` di `super()` sebelum `players` diisi, lalu `EndingScreen` memanggil `buildUI()` lagi → 2 `MediaPlayer` BGM berjalan bersamaan (1 bocor selamanya), plus SFX `Firework.wav` diputar ganda oleh `EndingScreen.tick()` dan `FireworkBurst.explode()`.
- [ ] **Copy-paste deskripsi *Longest Road***: Di `GameScreen.java:439` dan `CardDialogController.java:138`, deskripsi *Longest Road* berisi teks efek *Knight Card*.
- [ ] **`CardDialogController.selectCard()` gagal men-deselect kartu sebelumnya** karena `tile.getParent().getParent()` mengembalikan viewport `ScrollPaneSkin`, bukan `ScrollPane`.
- [ ] **`PluginDialogController` bypass `GameFacade.loadCardPlugin()`**, sehingga event `PLUGIN_LOADED` tidak ter-publish ke Activity Log.
- [ ] **`ManualDiceDialog`** mengaktifkan tombol Build/Trade meskipun masih di `SetupPhase`, dan **`GameScreen.onDiceRolled()`** mengaktifkan tombol bawah saat giliran `BotPlayer`.
- [ ] **`StealDialogController`** mengizinkan tombol `CANCEL` / klik backdrop untuk melewati pencurian meski kandidat tersedia (di aturan Catan standar, mencuri bersifat wajib jika ada target valid).
- [ ] **`GameBoardRenderer.renderHarbor()`** menggunakan `harbor.hashCode() % deckImages.size()` tanpa `Math.abs()`.
- [ ] **Minor lain**: `GameBottomBar.cardCountLabel` selalu `null`; `GameInputHandler` tidak mengganti cursor ke `HAND` saat hover tile `MOVE_ROBBER`; path fallback `"/assets/dialog/CardIcon.png"` tidak ada; campuran teks Inggris & Indonesia.

---

## 3. Unit Tests, CLI, & Dead Code
- **4 dari 6 Unit Test gagal kompilasi** karena *API drift*:
  - `ProductionManagerTest` & `SaveLoadServiceTest`: memanggil konstruktor 3-argumen `ProductionManager` (sekarang 4 argumen dengan `BoardContext`).
  - `BoardTest`: memanggil konstruktor tanpa argumen `new Building()` dan `new Road()`.
  - `ProductionManagerTest` & `TurnTest`: inner stub `SimplePlayer` / `StubPlayer` masih memakai `String getColor()` lama dan belum mengimplementasikan method baru interface `Player`.
- **Mode CLI (`bananarep.cli`)**:
  - `new TimerService()` memanggil `Platform.runLater()` tanpa JavaFX Toolkit (`IllegalStateException`).
  - `RoadBuildingCard` memicu NPE (`CliGameState.getTurnContext()` return `null`).
  - Prompt Monopoly meminta `SHEEP` alih-alih `BANANA`.
  - Largest Army tidak dihitung, Trade/Save/Load/Plugin belum tersedia, dan bot setup tidak mengecek *Distance Rule*.
- **Dead / Unused Files**:
  - `src/main/java/bananarep/ui/GameBoardController.java` + `src/main/resources/fxml/game.fxml`
  - `src/main/resources/css/lobby.css` + `src/main/java/bananarep/gui/mainmenu/MainMenu.css`
  - `src/main/java/bananarep/interfaces/GameObserver.java`
  - `src/main/java/bananarep/model/board/PurpleNimon.java`
  - `MoveRobberCommand`, `PlayCardCommand`, `TradeCommand` (tidak pernah diinstansiasi di runtime).
- **Dokumen tertinggal**: `ARCHITECTURE.md` & `Penjelasan_Arsitektur.txt` tidak sepenuhnya sinkron dengan kode final (mis. `SoundManager` pakai `AudioClip` bukan `MediaPlayer`, `FontLoader` static utility bukan Singleton, `GameInputHandler` sudah dipisah dari `GameScreen`).
