# 01 — Spesifikasi & Aturan Permainan Banana Republic

Dokumen ini merangkum seluruh aturan *gameplay*, angka konstan, dan data peta aktual dari kode sumber Java agar perilaku game dapat direplikasi (dan disempurnakan) secara akurat di Godot.

---

## 1. Pemain & Setup Sesi
- **Jumlah Pemain**: 3 atau 4 pemain (`LobbyController`).
- **Tipe Pemain**: `HumanPlayer` (*hot-seat* lokal dengan layar *handover*) dan `BotPlayer` (dikendalikan oleh `PlayerStrategy` + `BotManager`).
- **Warna**:
  - Enum `PlayerColor`: `RED`, `BLUE`, `GREEN`, `YELLOW`, `PURPLE`, `ORANGE`.
  - Di GUI & aset saat ini hanya dipakai 4 warna: `RED`, `BLUE`, `GREEN`, `YELLOW` (masing-masing unik per pemain, nama unik dan tidak boleh kosong).

---

## 2. Papan Standar (`StandardMapGenerator`)
Papan standar menggunakan sistem **Cube Coordinates** `(q, r, s)` dengan invariant `q + r + s = 0` dan 6 arah tetangga:
`{+1,-1,0}, {+1,0,-1}, {0,+1,-1}, {-1,+1,0}, {-1,0,+1}, {0,-1,+1}`.

- **Total Elemen Standar**: **19 `HexTile`**, **54 `Intersection`** (vertex), **72 `Path`** (edge), **9 `Harbor`**.
- **Identifikasi Vertex Unik**: Memakai koordinat geometri skala 3x: `(q*3 + d1.q + d2.q, r*3 + d1.r + d2.r, s*3 + d1.s + d2.s)`.
- **Semua relasi graf disimpan terpusat di `Board`**: `tileCoordinates`, `tileToIntersections`, `intersectionToTiles`, `intersectionToPaths`, `pathToIntersections`, `intersectionNeighbors`.

### Mapping Terrain → Resource
| Terrain (`TerrainType`) | Jumlah Tile | Resource (`ResourceType`) | Catatan |
| :--- | :---: | :--- | :--- |
| `FOREST` | 4 | `WOOD` | |
| `HILL` | 3 | `BRICK` | |
| `FIELD` | 4 | `WHEAT` | |
| `MOUNTAIN` | 3 | `ORE` | |
| `BANANAGARDEN` | 4 | `BANANA` | Pengganti Sheep/Wool di Catan |
| `DESERT` | 1 | `null` | Token = `0`, posisi awal **Purple Nimon** (Robber) |

### Layout Eksak 19 Tile Standar
| ID | Ring | Cube `(q, r, s)` | Terrain | Token |
| :---: | :---: | :---: | :--- | :---: |
| 0 | 0 | `(0, 0, 0)` | `DESERT` | `0` (Robber awal) |
| 1 | 1 | `(1, -1, 0)` | `FIELD` | `9` |
| 2 | 1 | `(1, 0, -1)` | `HILL` | `10` |
| 3 | 1 | `(0, 1, -1)` | `FOREST` | `6` |
| 4 | 1 | `(-1, 1, 0)` | `BANANAGARDEN` | `3` |
| 5 | 1 | `(-1, 0, 1)` | `MOUNTAIN` | `8` |
| 6 | 1 | `(0, -1, 1)` | `FIELD` | `4` |
| 7 | 2 | `(2, -2, 0)` | `FOREST` | `5` |
| 8 | 2 | `(2, -1, -1)` | `BANANAGARDEN` | `2` |
| 9 | 2 | `(2, 0, -2)` | `HILL` | `6` |
| 10 | 2 | `(1, 1, -2)` | `MOUNTAIN` | `11` |
| 11 | 2 | `(0, 2, -2)` | `FOREST` | `3` |
| 12 | 2 | `(-1, 2, -1)` | `FIELD` | `4` |
| 13 | 2 | `(-2, 2, 0)` | `BANANAGARDEN` | `5` |
| 14 | 2 | `(-2, 1, 1)` | `HILL` | `9` |
| 15 | 2 | `(-2, 0, 2)` | `FOREST` | `10` |
| 16 | 2 | `(-1, -1, 2)` | `MOUNTAIN` | `8` |
| 17 | 2 | `(0, -2, 2)` | `FIELD` | `11` |
| 18 | 2 | `(1, -2, 1)` | `BANANAGARDEN` | `12` |

### Layout Eksak 9 Pelabuhan (`Harbor`)
Setiap harbor menempel pada 2 vertex `(vA, vB)` dari sebuah tile pesisir ring-2:
| Tile Acuan `(q, r, s)` | Vertex `(vA, vB)` | Resource | Rasio |
| :---: | :---: | :--- | :---: |
| `(2, -2, 0)` | `(0, 1)` | `null` (Umum) | `3:1` |
| `(2, 0, -2)` | `(1, 2)` | `BRICK` | `2:1` |
| `(1, 1, -2)` | `(1, 2)` | `WOOD` | `2:1` |
| `(0, 2, -2)` | `(2, 3)` | `null` (Umum) | `3:1` |
| `(-2, 2, 0)` | `(3, 4)` | `WHEAT` | `2:1` |
| `(-2, 0, 2)` | `(4, 5)` | `ORE` | `2:1` |
| `(-1, -1, 2)` | `(4, 5)` | `null` (Umum) | `3:1` |
| `(0, -2, 2)` | `(5, 0)` | `BANANA` | `2:1` |
| `(1, -2, 1)` | `(5, 0)` | `null` (Umum) | `3:1` |

---

## 3. Ekonomi, Bank, & Produksi (`EconomyContext`, `ProductionManager`)
- **Stok Awal Bank**: **19** kartu untuk masing-masing dari 5 `ResourceType`.
- **Produksi Saat Dadu ≠ 7**:
  - Cari semua tile dengan `numToken == diceTotal`, bukan `DESERT`, dan tidak ditempati **Purple Nimon** (`!hasRobber && tile.id != boardContext.robberHexId`).
  - Setiap `Watchtower` di vertex sekitar tile → permintaan **+1** resource; setiap `Laboratory` → permintaan **+2** resource.
  - **Aturan Bank Terbatas (Finite Bank)**:
    - Jika `bankAmount >= totalNeeded`: semua pemain mendapat jatah penuh.
    - Jika `bankAmount < totalNeeded` dan **>1 pemain** menuntut resource tersebut: **tidak ada pemain yang mendapat resource itu**, publish `BANK_SHORTAGE`.
    - Jika `bankAmount < totalNeeded` dan **tepat 1 pemain** menuntut: pemain itu mendapat seluruh sisa `bankAmount` (bila > 0).
- **Resource Awal Setup**: Saat menempatkan Watchtower ke-2 (Ronde 2 Setup), pemain langsung menerima 1 resource dari setiap tile non-desert di sekitar Watchtower tersebut (selama stok bank > 0).

---

## 4. Bangunan & Validasi (`BuildManager`, `BuildValidator`)
| Bangunan / Item | Biaya Resource | Batas Maks/Pemain | VP | Syarat Penempatan |
| :--- | :--- | :---: | :---: | :--- |
| **Pipa Transportasi (`Road`)** | 1 `WOOD`, 1 `BRICK` | 15 | 0 | Path kosong; terhubung ke bangunan sendiri atau ke path milik sendiri melalui intersection yang **tidak** ditempati bangunan lawan. (Saat Setup: wajib menempel pada Watchtower yang baru saja diletakkan). |
| **Pos Pantau (`Watchtower`)** | 1 `WOOD`, 1 `BRICK`, 1 `BANANA`, 1 `WHEAT` | 5 | 1 | Intersection kosong; **Distance Rule** (semua intersection tetangga langsung harus kosong); terhubung minimal 1 `Road` milik sendiri (syarat koneksi dilewati saat Setup). |
| **Laboratorium (`Laboratory`)** | 3 `ORE`, 2 `WHEAT` | 4 | 2 | Upgrade dari `Watchtower` milik sendiri di intersection tersebut. `settlementCount` berkurang 1 (Watchtower kembali ke stok), `cityCount` bertambah 1. |
| **Kartu Temuan (`ExperimentCard`)** | 1 `ORE`, 1 `BANANA`, 1 `WHEAT` | Sesuai deck | 0 atau 1 | Deck tidak kosong. Resource dikembalikan ke Bank. |

- **Debug Free Build**: `TurnContext.debugFreeBuild` membuat semua biaya pembangunan di-skip (fitur testing).

---

## 5. Kartu Temuan & Kartu Spesial (`Deck`, `CardManager`, `ScoreManager`)
### Komposisi Deck Standar (25 Kartu, diacak)
1. **`KnightCard` (14x)** — *"Knight"*: Memindahkan Purple Nimon ke tile lain dan mencuri 1 resource acak dari lawan bersebelahan. Menambah `knightCardsPlayed` (+1) dan memicu `recalculateLargestArmy()`.
2. **`RoadBuildingCard` (3x)** — *"Road Building"*: Mengatur `freeRoadsRemaining = 2` pada `TurnContext` untuk membangun 2 pipa gratis mengikuti aturan koneksi normal.
3. **`MonopolyCard` (3x)** — *"Nimon Monopoly"*: Memilih 1 `ResourceType`; mengambil seluruh kartu bertipe tersebut dari tangan semua pemain lain.
4. **`VictoryPointCard` (5x)** — *"Secret VP"*: Bernilai **+1 VP** tersembunyi (pasif hingga kemenangan diumumkan). *(Di versi Java ada bug: `addSecretVP(1)` belum dipanggil — wajib diperbaiki di remake Godot!)*

### Aturan Memainkan Kartu (`CardManager`)
- Hanya dapat dimainkan di **`TradePhase`** (setelah lempar dadu).
- Kartu yang **baru dibeli di giliran ini** (`isBoughtThisTurn`) tidak boleh langsung dimainkan (direset pada `onTurnEnd()`).
- Maksimal **1 kartu non-VP** per giliran (`cardPlayedThisTurn`).

### Kartu Spesial (+2 VP) & Kondisi Menang (`ScoreManager`)
- **Winning VP**: **`10 VP`**.
  - Total VP = `Watchtower (×1) + Laboratory (×2) + SecretVP + LongestRoad (2) + LargestArmy (2)`.
  - Public VP (tampil di sidebar) = Total VP − SecretVP.
- **Longest Road (`LONGEST_ROAD_MIN = 5`, `+2 VP`)**:
  - Dihitung dengan DFS rekursif di `LongestRoadCalculator` (per pemain ≤15 jalan; berhenti bila melewati intersection berisi bangunan lawan).
  - Belum ada pemegang → diberikan jika ada 1 pemain unik dengan panjang ≥5.
  - Sudah ada pemegang → lawan hanya dapat merebut jika **strictly longer** (`>`). Jika jalan pemegang lama terputus bangunan lawan dan menyisakan seri di atasnya (bukan pemegang lama) atau semua <5, kartu kembali ke bank (`null`).
- **Largest Army (`LARGEST_ARMY_MIN = 3`, `+2 VP`)**:
  - Pemain pertama dengan ≥3 Knight mendapat kartu; berpindah hanya jika pemain lain memiliki jumlah Knight **strictly greater** (`>`).

---

## 6. Alur Fase Giliran (`TurnManager` & `phase/*`)
1. **`SetupPhase`**:
   - `DETERMINE_ORDER` → tiap pemain lempar 2 dadu; jika nilai tertinggi seri, hanya pemain yang seri lempar ulang hingga ada 1 pemenang; urutan *clockwise* disusun mulai dari pemenang.
   - `ROUND1_PLACE_SETTLEMENT` → `ROUND1_PLACE_ROAD` (maju: indeks `0 .. N-1`).
   - `ROUND2_PLACE_SETTLEMENT` → `ROUND2_PLACE_ROAD` (mundur / *snake draft*: indeks `N-1 .. 0`, plus *initial resources*).
   - `DONE` → masuk ke Normal Play.
2. **`RollPhase`**:
   - Idempoten (1 kali lempar per giliran). Dadu 2×(1–6) via `DiceService` (mendukung `setManualRoll(d1, d2)` sekali pakai).
   - Jika total == 7 → aktifkan Robber; jika total ≠ 7 → jalankan `ProductionManager.produce(total)`.
   - Lanjut otomatis ke `TradePhase`.
3. **`TradePhase`**:
   - Memulai `TimerService` **90 detik** (UI merah jika < 15 detik). Saat habis otomatis memanggil end turn.
   - Pemain bebas melakukan Build, Trade, Buy/Play Card, Save/Load Plugin, atau End Turn.
4. **`EndPhase`**:
   - Cek kemenangan seluruh pemain (`scoreManager.hasWon`), reset *free roads* & status kartu giliran, maju ke pemain berikutnya `(idx + 1) % N`, masuk ke `RollPhase` baru.

---

## 7. Mekanisme Robber (*Purple Nimon*, `RobberManager`)
Aktif saat dadu = **7** (atau memindah + mencuri saja saat `KnightCard`):
1. **Hand-Limit Discard (khusus dadu 7)**: Setiap pemain dengan `totalResources > 7` wajib membuang tepat `total / 2` (pembulatan ke bawah) ke Bank.
2. **Move Robber**: Pemain aktif wajib memindahkan Purple Nimon ke `HexTile` **selain** tile tempatnya berada sekarang. Tile yang ditempati Purple Nimon diblokir produksinya.
3. **Steal**: Pemain aktif memilih 1 lawan yang memiliki bangunan di sekitar tile baru Purple Nimon **dan** memiliki ≥1 resource, lalu mencuri 1 resource secara acak (distribusi proporsional terhadap jumlah kartu di tangan korban).

---

## 8. Sistem Perdagangan (`TradeManager` & `TradeFlowCoordinator`)
### Aturan Umum
- Hanya terjadi di `TradePhase` dan wajib melibatkan pemain aktif.
- **Anti-Hibah**: Sisi `offer` dan sisi `request` keduanya wajib > 0.
- **Anti-Tukar Sejenis**: Resource yang sama tidak boleh muncul di kedua sisi sekaligus.

### Domestic Trade (Player ↔ Player)
- Sistem menyaring target yang mampu memenuhi `requestMap` (`canAcceptTrade`).
- **Vs Human**: Alur *hot-seat* dengan `TradeHandoverController` (oper perangkat) → target memilih **Accept**, **Reject**, atau **Counter-Offer** (peran & map dibalik, dapat berulang hingga Accept/Reject).
- **Vs Bot (`BotPlayer.decideTrade`)**:
  - Jika resource bot tidak cukup → `REJECT`.
  - Hitung utilitas kelangkaan: untuk tiap resource `r`, bobot `val = max(1, 5 - botCount(r))`, `utilityGain = Σ(offered * val - requested * val)`.
  - `utilityGain >= 2` → `ACCEPT`.
  - `utilityGain < -1` → `REJECT`.
  - `-1 <= utilityGain <= 1` → `COUNTER`: tukar perspektif map, lalu minta +1 resource paling langka yang diminta bot (atau kurangi 1 resource paling umum yang ditawarkan bot jika jumlahnya >1).

### Maritime Trade (Player ↔ Bank)
- Rasio terbaik (`getBestPortRatio`):
  - **`2:1`** jika memiliki bangunan di intersection Harbor spesifik untuk `offerResource`.
  - **`3:1`** jika memiliki bangunan di intersection Harbor umum (`tradeRatio == 3`).
  - **`4:1`** default tanpa pelabuhan.
- Validasi: `offerResource != receiveResource`, `offerAmount == portRatio * receiveAmount`, pemain punya cukup `offerAmount`, dan Bank punya cukup `receiveAmount`.

---

## 9. Otomatisasi Bot (`BotManager` & `PlayerStrategy`)
- `BotManager` bereaksi terhadap `GameEventBus` dengan jeda visual (`PauseTransition` 1.0–1.5 detik):
  - **Setup**: Lempar dadu urutan; pilih intersection valid dengan skor probabilitas dadu tertinggi (`Σ (6 - |7 - token|)` untuk tile non-desert); pasang road acak yang menempel.
  - **Dadu 7**: Discard kartu secara acak sejumlah `total / 2`; pindahkan robber ke tile acak (bukan desert & bukan posisi sekarang) yang memiliki bangunan lawan; curi dari kandidat acak.
  - **Normal Turn**: Roll dadu → mainkan maks 1 kartu (prioritas: `Knight` > `Monopoly` jika lawan punya resource [pilih resource terbanyak di tangan lawan] > `Road Building` jika road < 15 & ada path valid) → panggil `strategy.takeTurn(facade, bot)` → end turn.
- **Strategi Bawaan / Sampel**:
  - `DefaultBotStrategy`: Pasif (tidak melakukan aksi di `takeTurn`).
  - `BuilderBotStrategy` (`BuilderBot.jar`): Prioritas upgrade Lab → bangun Watchtower (greedy berdasarkan dots probabilitas) → bangun Road acak.
  - `GreedyBotStrategy` (`GreedyBot.jar`), `TestBotStrategy`, `FullTestBotStrategy`.
