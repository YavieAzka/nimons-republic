# Implementation Plan — Remake Banana Republic di Godot 4 (GDScript) dengan Gaya *Studio Monochrome Clay*

## Goal Description

Membangun ulang game strategi papan *turn-based* **Banana Republic** (adaptasi Catan bertema Nimons untuk 3–4 pemain) dari versi JavaFX ke **Godot Engine 4.3/4.4+ (`Forward+`, Desktop)** menggunakan **GDScript** di dalam subfolder [godot/](file:///D:/Project/nimonsrep-3d/nimons-republic/godot).

Remake ini mengusung dua transformasi besar dibanding versi Java:
1. **Rombakan Visual 3D & UI (*Studio Monochrome Clay*)**:
   - Seluruh papan diorama 3D dan bidak saat diam tampil **100% putih gading/porselen matte** (*architectural plaster miniature*), bergantung pada siluet geometri padat, *Ambient Occlusion* lembut (`SSAO` + `SSIL` + `SDFGI`), pencahayaan studio difus tanpa bayangan tajam, tonemapping `AgX`, dan kamera *telephoto tilt-shift* (`DOF Blur`) seperti gambar referensi berikut.
   - **Warna hanya muncul secara selektif** saat interaksi (hover/memilih jalan, intersection bangunan, upgrade lab, tile target Purple Nimon, tile berproduksi) serta saat mengaktifkan **Ownership Color Lens** (`Tab` / tombol mata di HUD / hover kartu pemain).
   - UI dirombak menjadi **Minimalist Floating Clay UI** agar papan diorama 3D mendominasi layar secara penuh (*edge-to-edge*), menggantikan layout panel gelap samping dari JavaFX.
2. **Arsitektur Bersih & Perbaikan Seluruh Bug Versi Java**:
   - Memisahkan **100% Pure GDScript Core Rules** (`RefCounted`) dari lapisan 3D (`Node3D`) dan UI (`Control`), terhubung melalui **Signals** (`EventBus`).
   - Memperbaiki semua bug kritis dari versi Java (lihat [docs/03-known-bugs-and-port-checklist.md](file:///D:/Project/nimonsrep-3d/nimons-republic/docs/03-known-bugs-and-port-checklist.md)): *Secret VP* tidak terhitung, *state* game ke-2 tidak reset, timer habis melewati `onTurnEnd()`, upgrade Lab belum cek kemenangan, deskripsi *Longest Road* tertukar, Save/Load belum menyimpan holder/custom map/setup state, audio bocor di Ending, dan tidak adanya tombol kembali ke Main Menu.

![Target Visual Reference — Studio Monochrome Clay Miniature](C:/Users/Asus/.gemini/antigravity-cli/brain/d30e0d0e-26d4-4bea-bee6-2c58a36b412a/.user_uploaded/uploaded_media_1795873633004.jpg)

---

## User Review Required

> [!IMPORTANT]
> **Keputusan Arsitektur & Visual Utama yang Perlu Konfirmasi Anda:**
> 1. **Readability saat Mode 100% Monokrom Putih**: Karena bidak bangunan & jalan juga berwarna putih clay saat diam, kami merancang **3 lapis keterbacaan** agar game tetap nyaman dimainkan tanpa merusak estetika monokrom:
>    - **Ownership Color Lens**: Tahan/toggle tombol `Tab` (atau klik ikon Mata di HUD) untuk mengalirkan warna pigmen pemain (Merah/Biru/Hijau/Kuning + Ungu untuk Purple Nimon) secara halus via shader ke seluruh bangunan/pipa di papan.
>    - **Hover-to-Illuminate**: Mengarahkan kursor ke kartu salah satu pemain di HUD (atau hover sebuah bangunan di papan) langsung menyalakan warna kepemilikan pemain tersebut di 3D.
>    - **Siluet & Crest Pemilik**: Setiap pemain dapat memiliki bentuk lambang/bendera miniatur halus yang berbeda di puncak Watchtower/Lab, plus *tooltip* ringan saat hover.
> 2. **Pengganti Sistem Plugin `.jar`**: GDScript tidak mengeksekusi `.jar` Java. Sebagai gantinya, sistem plugin/mod Godot akan memuat file **`.gd`** (skrip eksternal) atau **`.pck`** (`ProjectSettings.load_resource_pack`) untuk Custom Map (`MapGeneratorPlugin`), Bot Strategy (`BotStrategyPlugin`), dan Custom Experiment Card (`ExperimentCardPlugin`).
> 3. **Alur Produksi Aset 3D (Greybox-First → Swap Blender `.glb`)**: Pada fase awal, seluruh 19 hex, bangunan, pipa, pelabuhan, dadu, dan Purple Nimon dibangun dengan **mesh 3D prosedural *sculpted* sementara** langsung di Godot yang sudah memakai shader & pencahayaan *Studio Monochrome Clay* penuh. Setiap model Blender `.glb` yang selesai belakangan (dibantu skrip Python Blender di `godot/blender_tools/` atau AI Image-to-3D) tinggal *drop-in replace* tanpa mengubah kode gameplay.

---

## Open Questions

> [!WARNING]
> Karena pertanyaan ke-4 sebelumnya (cakupan fitur opsional) belum terisi, mohon konfirmasi 2 poin singkat berikut sebelum eksekusi dimulai:
> 1. **Cakupan Milestone**: Rencana di bawah mencakup **6 Fase lengkap**: (1) Setup Proyek + Look-Dev 3D Monochrome Clay, (2) Pure GDScript Core Engine + Automated Tests, (3) 3D Board Interaktif + Animasi + Dadu, (4) Rombakan UI Minimalist Clay + Seluruh Dialog + Main Menu/Lobby/Ending, (5) Bot AI + Save/Load JSON + Mod Loader `.gd`/`.pck`, dan (6) Skrip Python Blender (`bpy`) untuk generate base 19 hex, klaster pohon/kerikil, pipa, dan token angka timbul. Apakah seluruh 6 fase ini sudah sesuai, atau ada yang ingin diprioritaskan/ditunda (mis. Mod Loader atau skrip Blender)?
> 2. **Path Executable Godot & Blender (Opsional)**: `godot` dan `blender` saat ini tidak terdeteksi di Windows `PATH`. Jika Anda sudah memiliki file `.exe` Godot 4.3/4.4+ di komputer (mis. `D:\Tools\Godot_v4.4-stable_win64.exe`), Anda bisa menyebutkan path-nya agar saya dapat menjalankan *automated headless unit tests* GDScript secara otomatis saat eksekusi nanti!

---

## Arsitektur Sistem

```mermaid
flowchart TB
    subgraph Autoloads["Autoload Singletons (godot/autoload/)"]
        EB["EventBus (Typed Signals)"]
        GM["GameManager (Session Lifecycle)"]
        SF["SceneFlow (Screen Transitions)"]
        AM["AudioManager (BGM & Clay SFX)"]
    end

    subgraph Core["Pure GDScript Core (godot/core/ — Zero Node3D/Control)"]
        BM["BoardModel & HexMath"]
        PL["PlayerData & DeckData"]
        TM["TurnManager (Setup / Roll / Trade / End)"]
        PR["ProductionManager"]
        BD["BuildManager & BuildValidator"]
        SC["ScoreManager & LongestRoadCalculator"]
        RB["RobberManager"]
        TR["TradeManager"]
        CD["CardManager"]
        AI["BotManager & BotStrategy"]
        SL["SaveLoadService (JSON) & ModLoader"]
    end

    subgraph World3D["3D Studio Clay World (godot/scenes/game/)"]
        ENV["StudioClayEnvironment (Forward+, AgX, SSAO/SSIL/SDFGI)"]
        CAM["TiltShiftCameraRig (Orbit, Zoom, DOF)"]
        B3D["Board3D (19 Hexes, Paths, Intersections, Harbors, Robber)"]
        SH["clay_surface.gdshader (White Clay + Pigment Highlight)"]
        DICE["DiceRoller3D"]
    end

    subgraph UI["Minimalist Floating Clay UI (godot/scenes/ui/)"]
        HUD["FloatingHUD (Turn Pill, Roster, Resource Dock, Action Bar)"]
        MOD["ModalManager (Trade, Cards, Discard, Steal, Handover, Settings, Victory)"]
        SCR["MainMenu / Lobby / EndingScreen"]
    end

    Core --> EB
    GM --> Core
    EB --> World3D
    EB --> UI
    World3D --> GM
    UI --> GM
    SF --> SCR
```

### State Machine Giliran & Interaksi 3D

```mermaid
stateDiagram-v2
    [*] --> SetupDetermineOrder
    SetupDetermineOrder --> SetupRound1Settlement: Unique highest roll
    SetupDetermineOrder --> SetupDetermineOrder: Tie reroll
    SetupRound1Settlement --> SetupRound1Road
    SetupRound1Road --> SetupRound1Settlement: Next player
    SetupRound1Road --> SetupRound2Settlement: All N done (Snake Reverse)
    SetupRound2Settlement --> SetupRound2Road
    SetupRound2Road --> SetupRound2Settlement: Prev player + Initial Resources
    SetupRound2Road --> NormalRoll: First player done

    NormalRoll --> RobberDiscard: Roll == 7 and hand > 7
    NormalRoll --> RobberMove: Roll == 7 and no discard
    NormalRoll --> TradeBuild: Roll != 7 (Produce Resources)
    RobberDiscard --> RobberMove: All discards done
    RobberMove --> RobberSteal: Adjacent opponent has cards
    RobberMove --> TradeBuild: No steal targets
    RobberSteal --> TradeBuild: 1 random card stolen

    TradeBuild --> NormalEnd: End Turn / Timer Expired
    TradeBuild --> Victory: Any VP >= 10
    NormalEnd --> Victory: Any VP >= 10
    NormalEnd --> NormalRoll: Next player + Reset turn flags
    Victory --> [*]
```

---

## Standar Skala Grid 3D & Resep Visual *Studio Monochrome Clay*

Mengunci ukuran standar sejak Hari ke-1 memastikan seluruh aset prosedural maupun model Blender `.glb` pas 100% tanpa celah:

| Parameter Grid | Nilai Standar (Meter Godot) | Catatan |
| :--- | :---: | :--- |
| `HEX_RADIUS` ($R$, pusat ke sudut) | `1.00 m` | Pointy-top hex (sudut di $30^\circ + 60^\circ i$). |
| Jarak antar pusat hex | $\sqrt{3} \cdot R \approx 1.732\text{ m}$ | `x = sqrt(3) * (q + r/2.0)`, `z = 1.5 * r` (sumbu Y ke atas). |
| Celah mikro antar hex (*bevel seam*) | `0.02 m` | Hex mesh radius aktual `0.99 m` agar garis sambungan menangkap SSAO lembut. |
| Tinggi dasar slab hex | `0.28 m` | Bagian atas permukaan tanah di `Y = 0.0`, bawah slab di `Y = -0.28`. |
| Tinggi maks fitur terrain | `0.55 m` (Gunung ≤ `0.70 m`) | Menjaga token angka & pipa di belakang tidak tertutup kamera 50°. |
| Footprint `Watchtower` / `Laboratory` | Diameter `0.30 m` / `0.38 m` | Origin tepat di `(0, 0, 0)` bagian bawah tengah. |
| Dimensi `Road` (Pipa Transportasi) | Panjang `0.76 m`, diameter `0.10 m` | Disisakan ruang di ujung agar tidak bertabrakan dengan Watchtower. |
| Diameter Token Angka 3D | `0.34 m`, tebal `0.06 m` | Medallion timbul di pusat tiap tile non-desert (`Y` mengikuti tinggi lokal tile). |

### Resep `clay_surface.gdshader` (Monochrome White → Selective Pigment Bloom)
Satu shader universal dipakai bersama oleh seluruh tile, bangunan, pipa, dan token. Saat `pigment_mix == 0.0`, seluruh objek menjadi **100% putih porselen matte**; saat disorot (hover/select/valid placement) atau saat **Ownership Lens (`Tab`)** aktif, `pigment_mix` di-tween halus (`0.0 → 0.85`):

```glsl
shader_type spatial;
render_mode blend_mix, depth_draw_opaque, cull_back, diffuse_burley, specular_schlick_ggx;

uniform vec3 base_clay_color : source_color = vec3(0.949, 0.937, 0.918); // #F2EFEA ivory plaster
uniform float roughness_base : hint_range(0.0, 1.0) = 0.86;
uniform float specular_amount : hint_range(0.0, 1.0) = 0.22;
uniform float sss_strength : hint_range(0.0, 1.0) = 0.14;

// Selective Color Highlight & Ownership Lens (di-animate via per-instance parameter!)
instance uniform vec3 accent_color : source_color = vec3(0.949, 0.937, 0.918);
instance uniform float accent_mix : hint_range(0.0, 1.0) = 0.0;
instance uniform float pulse_emission : hint_range(0.0, 1.0) = 0.0;

void fragment() {
    // Micro variation super halus agar tidak tampak plastik polos
    vec3 final_albedo = mix(base_clay_color, accent_color, accent_mix);
    ALBEDO = final_albedo;
    METALLIC = 0.0;
    ROUGHNESS = mix(roughness_base, 0.58, accent_mix * 0.6);
    SPECULAR = specular_amount;
    SSS_STRENGTH = sss_strength;
    EMISSION = accent_color * pulse_emission * 0.28;
}
```
> [!TIP]
> Penggunaan `instance uniform` di Godot 4 (`set_instance_shader_parameter()`) memungkinkan **ratusan mesh berbagi 1 `ShaderMaterial` yang sama** tanpa duplikasi material, namun setiap jalan/bangunan/tile tetap dapat di-highlight dengan warna berbeda secara individual dan super ringan!

---

## Proposed Changes

Seluruh proyek Godot akan ditempatkan di `D:\Project\nimonsrep-3d\nimons-republic\godot\`, sehingga kode Java di `src/` tidak terganggu sama sekali.

---

### Fase 1 — Inisialisasi Proyek Godot 4 & Look-Dev *Studio Monochrome Clay*

Membangun fondasi proyek, konfigurasi `Forward+`, shader clay universal, pencahayaan studio difus, dan kamera *tilt-shift* agar tampilan persis referensi langsung tervalidasi sejak awal.

#### [MODIFY] [.gitignore](file:///D:/Project/nimonsrep-3d/nimons-republic/.gitignore)
- Menambahkan rule ignore untuk cache editor Godot: `godot/.godot/`, `godot/.import/`, `godot/builds/`.

#### [NEW] `godot/project.godot`
- Konfigurasi Godot 4.3/4.4+ Desktop `Forward+`:
  - `renderer/rendering_method="forward_plus"`
  - `anti_aliasing/quality/msaa_3d=2` (4x MSAA) + `screen_space_aa=1` (FXAA)
  - `lights_and_shadows/directional_shadow/soft_shadow_filter_quality=4` (Soft High)
  - `window/size/viewport_width=1600`, `viewport_height=900`, `stretch/mode="canvas_items"`, `stretch/aspect="expand"`
  - Input Map: `inspect_ownership` (`Tab`), `camera_orbit` (Right Mouse / Middle Mouse), `camera_pan` (`WASD` / Arrow Keys), `camera_zoom_in`/`out` (Mouse Wheel), `cancel_action` (`Escape`).
  - Autoload registration: `EventBus`, `AudioManager`, `GameManager`, `SceneFlow`.

#### [NEW] `godot/assets/shaders/clay_surface.gdshader`
- Shader *Studio Monochrome Clay* dengan `instance uniform accent_color`, `accent_mix`, `pulse_emission`, *Burley diffuse* matte, dan *Subsurface Scattering* ringan.

#### [NEW] `godot/assets/materials/studio_clay_material.tres` & `godot/assets/materials/clay_ocean_material.tres`
- Material utama putih gading matte dan material permukaan laut/alas meja monokrom putih dengan riak air timbul halus.

#### [NEW] `godot/scenes/game/studio_environment.tres` & `godot/scenes/game/camera_rig.gd`
- `WorldEnvironment` (`Forward+`):
  - `tonemap_mode = TONEMAP_AGX`, `tonemap_exposure = 1.05`
  - `ssao_enabled = true` (`radius = 0.65`, `intensity = 2.2`, `detail = 0.8`) — menciptakan gradasi bayangan kontak gelap-lembut di setiap celah daun/kerikil/bangunan.
  - `ssil_enabled = true` (`radius = 2.5`, `intensity = 0.7`) — pantulan cahaya putih halus antar permukaan.
  - `sdfgi_enabled = true` (`bounce_feedback = 0.65`) — *global illumination* real-time ala studio foto.
  - `CameraAttributesPractical`: `dof_blur_far_enabled = true`, `dof_blur_near_enabled = true`, `dof_blur_amount = 0.08` untuk efek *tilt-shift miniature* yang fokus otomatis mengikuti jarak zoom kamera!
- `camera_rig.gd`: Kamera orbital halus dengan batas pitch ($32^\circ$–$68^\circ$), FOV $30^\circ$, pan dibatasi di sekitar pulau, zoom smooth, dan fokus otomatis ke tile saat Robber/event penting terjadi.

---

### Fase 2 — Pure GDScript Core Engine (100% Parity + All Java Bug Fixes)

Memporting seluruh aturan dari [docs/01-game-rules-and-mechanics.md](file:///D:/Project/nimonsrep-3d/nimons-republic/docs/01-game-rules-and-mechanics.md) ke kelas `RefCounted` murni (terpisah dari `Node3D`/`Control`) sekaligus memperbaiki seluruh bug dari versi Java.

#### [NEW] `godot/autoload/event_bus.gd`
- Menggantikan `GameEventBus.java` dengan typed Godot Signals:
  - Giliran & Timer: `turn_started`, `turn_ended`, `phase_changed`, `timer_tick`, `timer_expired`
  - Dadu & Produksi: `dice_rolled`, `dice_seven_rolled`, `production_resolved`, `bank_shortage`
  - Bangunan & Papan: `road_built`, `watchtower_built`, `laboratory_built`, `robber_moved`, `resource_stolen`, `resources_discarded`
  - Kartu & Achievement: `dev_card_bought`, `dev_card_played`, `longest_road_changed`, `largest_army_changed`
  - Trade & Sistem: `trade_completed`, `victory_declared`, `activity_logged`, `game_saved`, `game_loaded`, `mod_loaded`

#### [NEW] `godot/core/model/` (Data Models & Board Graph)
- `enums.gd`: `ResourceType` (`WOOD, BRICK, WHEAT, ORE, BANANA`), `TerrainType` (`FOREST, HILL, FIELD, MOUNTAIN, BANANAGARDEN, DESERT`), `PlayerColor` (`RED, BLUE, GREEN, YELLOW`), `BuildingType` (`WATCHTOWER, LABORATORY`), `CardType` (`KNIGHT, ROAD_BUILDING, MONOPOLY, VICTORY_POINT`), `TurnPhase`, `SetupStep`.
- `hex_math.gd`: Konversi *cube coordinates* `(q, r, s)` ↔ world `Vector3`, derivasi vertex geometri skala `3x`, urutan 6 vertex per hex.
- `board_model.gd`, `hex_tile_data.gd`, `intersection_data.gd`, `path_data.gd`, `harbor_data.gd`: Graf topologi papan lengkap (termasuk **single source of truth** `robber_tile_id` — memperbaiki bug desync `BoardContext = -1` di Java).
- `standard_map_generator.gd`: Generator 19 tile, 54 intersection, 72 path, 9 harbor persis sesuai tabel eksak di [docs/01-game-rules-and-mechanics.md](file:///D:/Project/nimonsrep-3d/nimons-republic/docs/01-game-rules-and-mechanics.md).
- `player_data.gd`: State pemain (identitas, warna, `is_bot`, `bot_strategy_id`, resource, bangunan, kartu di tangan, `bought_this_turn`, `knights_played`, `longest_road_length`, `has_longest_road`, `has_largest_army`, dan metode `get_secret_vp()` yang **dihitung langsung dari kartu `VICTORY_POINT` di tangan** — memperbaiki bug kritis *Secret VP* Java secara permanen!).
- `deck_data.gd` & `economy_data.gd`: Deck 25 kartu (14 Knight, 3 Road Building, 3 Monopoly, 5 Secret VP) + dukungan kartu mod, serta Bank dengan stok awal 19 per resource.

#### [NEW] `godot/core/rules/` & `godot/core/managers/` (Domain Logic)
- `build_validator.gd`: Validasi murni (tanpa *side effect*) untuk *Distance Rule*, konektivitas pipa yang terputus oleh bangunan lawan, dan validasi upgrade Lab.
- `longest_road_calculator.gd`: Algoritma DFS rekursif menghitung jalan berurutan terpanjang per pemain (berhenti di intersection bangunan lawan).
- `build_manager.gd`: Biaya & batas bangunan (15 Road, 5 Watchtower, 4 Lab), eksekusi atomik, debug free build, dan **selalu memanggil `score_manager.check_victory()` termasuk saat `upgrade_to_lab()`** (memperbaiki bug Java).
- `production_manager.gd`: Distribusi produksi dadu ≠ 7, aturan *finite bank shortage*, dan *initial setup resources* Ronde 2.
- `card_manager.gd`: Draw kartu, aturan maks 1 non-VP/giliran, larangan main kartu baru dibeli, eksekusi efek Knight/Monopoly/Road Building, serta **langsung memicu `check_victory()` saat menggambar `VICTORY_POINT`**!
- `robber_manager.gd`: Aturan buang setengah kartu (>7), pindah Purple Nimon ke tile berbeda, kandidat curi, dan curi 1 kartu acak proporsional.
- `trade_manager.gd`: Validasi anti-hibah & anti-tukar sejenis, Domestic Trade, rasio Harbor terbaik (`2:1`/`3:1`/`4:1`), dan Maritime Trade.
- `score_manager.gd`: Kalkulasi VP total & publik, aturan transfer/return-to-bank Longest Road (≥5) dan Largest Army (≥3), serta deklarasi kemenangan ≥10 VP.
- `turn_manager.gd` & `dice_service.gd`: State machine utuh untuk `SetupPhase` (*Determine Order* + tie reroll + *Snake Draft* Ronde 1 & 2) dan Normal Play (`Roll` → `Robber/Production` → `Trade/Build` → `End`), dengan **satu pintu tunggal `end_turn()`** agar habisnya timer 90 detik selalu menjalankan `card_manager.on_turn_end()` & `turn_ended`.

#### [NEW] `godot/autoload/game_manager.gd`
- Menggantikan `GameFacade.java`. Mengelola objek `GameSession` yang **selalu dibuat baru secara bersih** saat `start_new_game()` atau `load_game()`, memperbaiki bug game ke-2 di versi Java.

---

### Fase 3 — Papan 3D Interaktif, Prosedural Sculpted Clay, & Animasi

Menghidupkan papan 19 hex dalam 3D yang bisa langsung dimainkan dengan kamera *tilt-shift* dan sistem warna highlight selektif.

#### [NEW] `godot/scenes/game/procedural_clay_meshes.gd`
- Generator mesh 3D placeholder *sculpted* bergaya miniatur (agar tampak cantik bahkan sebelum aset Blender final masuk!):
  - Base hex ber-bevel halus + fitur siluet berbeda untuk 6 terrain (`Forest` = klaster icosphere daun bertumpuk ala referensi, `Hill` = terasering bundar, `Field` = barisan petak ladang, `Mountain` = 3 puncak prisma batu, `BananaGarden` = batang palem melengkung + mahkota daun, `Desert` = gumuk halus).
  - Siluet *chunky* Watchtower, Laboratory (berkubah/antena), Pipa Transportasi, Dermaga + Kapal Harbor, Token Angka 3D timbul (`Label3D` embossed + disc clay), dan siluet Purple Nimon.
  - Didesain agar setiap node memiliki slot `PackedScene` override untuk langsung diganti `.glb` dari Blender!

#### [NEW] `godot/scenes/game/board_3d.gd` & `godot/scenes/game/game_world.tscn`
- Merender 19 `HexTile3D`, 54 `IntersectionSlot3D` (`Area3D`), 72 `PathSlot3D` (`Area3D`), 9 `Harbor3D`, dan `PurpleNimon3D` di koordinat dunia dari `HexMath`.
- **Sistem Highlight & Ownership Lens**:
  - Mode interaksi (`NONE`, `PLACE_SETTLEMENT`, `PLACE_ROAD`, `UPGRADE_LAB`, `MOVE_ROBBER`): hanya slot valid yang memunculkan indikator clay menyala dengan warna pemain aktif (atau warna ungu untuk `MOVE_ROBBER`), disertai hover *scale-bounce* & warna highlight tegas.
  - **Ownership Lens (`Tab` / HUD Toggle / Hover Kartu Pemain)**: Men-tween `accent_mix` seluruh bangunan & pipa milik pemain target (atau semua pemain) ke warna pigmen studio (*Terracotta Red* `#D9534F`, *Cobalt Clay Blue* `#3D7CC9`, *Sage Moss Green* `#4E9A51`, *Ochre Gold* `#E0A82E`, *Plum Robber* `#8B4FA8`), lalu memudar kembali ke putih porselen saat dilepas!
  - **Produksi Pulse**: Saat dadu dilempar, tile dengan angka yang cocok memancarkan *warm gold clay pulse* sesaat dan memunculkan angka `+1`/`+2` melayang.
- **Animasi Tactile**:
  - Penempatan bangunan/pipa: animasi *drop + elastic squash & stretch* via `Tween`.
  - Purple Nimon: lompatan parabolik (*arc jump*) ke tile tujuan.

#### [NEW] `godot/scenes/game/dice_roller_3d.gd`
- Animasi 2 dadu clay 3D yang menggelinding/berputar di sudut/nampan papan (mendukung RNG maupun `SET MANUAL` agar angka sisi atas dadu selalu cocok 100% dengan hasil backend!).

---

### Fase 4 — Rombakan Total UI (*Minimalist Floating Clay UI*) & Seluruh Layar

Menggantikan UI padat bergaya kotak lama dengan antarmuka **porcelain-clay minimalis yang mengapung** di atas layar 3D *full-bleed*.

#### [NEW] `godot/assets/theme/clay_ui_theme.tres` & `godot/scenes/ui/clay_theme_builder.gd`
- Palet UI konsisten dengan dunia 3D:
  - Permukaan kartu/panel: Putih porselen `#FAF8F4` dengan border halus `#E2DCD2`, *corner radius* besar (`16–24 px`), *soft diffuse shadow* (`rgba(40,32,24,0.14)`).
  - Teks: Charcoal hangat `#2E2925` & abu-abu batu `#787068` (kontras tinggi, mudah dibaca).
  - Aksen warna: Hanya dipakai pada tombol CTA aktif, lencana pemain aktif, indikator timer < 15s, dan ikon resource.
- Micro-interaksi: Semua tombol memiliki animasi *press-squish* halus (`scale 0.96` → `1.0`).

#### [NEW] Layar-Layar Utama (`godot/scenes/`)
- `main_menu/main_menu.tscn` & `.gd`: Latar belakang **diorama pulau clay 3D berputar pelan (*turntable*)** real-time dengan efek *tilt-shift*, ditemani judul tipografi bersih dan 3 tombol mengapung (`NEW GAME`, `LOAD GAME`, `EXIT`).
- `lobby/lobby.tscn` & `.gd`: Setup 3–4 pemain, input nama unik, pilih warna pigmen, toggle `HUMAN`/`BOT` + pilihan strategi bot bawaan (`Builder`, `Greedy`, `Passive`) atau mod `.gd`/`.pck`, serta pilihan peta standar / custom map mod.
- `ui/game_hud.tscn` & `.gd`:
  - **Top-Left**: Turn & Phase Pill + Timer 90s (node `Timer` Godot, otomatis *pause* saat modal handover/settings terbuka bila diinginkan) + tombol `Eye` (**Ownership Color Lens**) + tombol `Settings`.
  - **Top-Right**: Kartu ringkas 3–4 pemain (Public VP, jumlah kartu, knight, longest road; **hover untuk menyalakan warna bangunan pemain di 3D**), ditambah tombol *drawer* collapsible untuk **Activity Log** & **Bank Stock**.
  - **Bottom-Center**: **Resource Hand Dock** (5 jenis resource milik pemain aktif) + **Contextual Action Bar** (`Roll` / `Manual Dice`, `Build Road`, `Watchtower`, `Lab`, `Trade`, `Cards`, `End Turn`), di-lock halus dengan overlay saat giliran Bot.
- `ending/ending_screen.tscn` & `.gd`: Podium 3D *white clay* dengan pemenang, kembang api 3D partikel (`GPUParticles3D`), audio terkontrol lewat `AudioManager` tunggal (memperbaiki bug audio ganda/bocor di Java), dan tabel rekap VP (*Watchtower, Lab, Special Cards, Secret VP, Total*) + tombol `MAIN MENU` & `PLAY AGAIN`.

#### [NEW] Seluruh Dialog Modal (`godot/scenes/ui/dialogs/`)
- `modal_manager.gd`: Mengelola tumpukan overlay agar tidak pernah ada 2 modal bertabrakan (dengan backdrop blur/veil hangat).
- `turn_handover_dialog.tscn`: Layar privasi *hot-seat* oper perangkat antar pemain manusia.
- `manual_dice_dialog.tscn`: Input D1 & D2 (1–6) yang sadar `SetupPhase` vs `RollPhase`.
- `discard_dialog.tscn`: Antrean buang `floor(total/2)` kartu saat dadu 7 (non-dismissible).
- `steal_dialog.tscn`: Pilihan target curi (wajib pilih bila ada kandidat, tidak bisa *cancel skip*).
- `card_dialog.tscn` + `card_toast.tscn`: Tangan kartu temuan, beli kartu, mainkan Knight/Road Building/Monopoly (dengan resource picker terintegrasi), dan tampilan kartu spesial (dengan **deskripsi Longest Road yang benar**!).
- `trade_dialog.tscn` + `trade_flow.gd`: Tab Domestic Trade (dengan validasi anti-hibah/anti-sejenis, *hot-seat handover*, *Accept/Reject/Counter-Offer* berulang, & integrasi negosiasi `BotPlayer`) + Tab Maritime Trade (`4:1` / `3:1` / `2:1`).
- `settings_dialog.tscn`: Save JSON, Load Card Mod (`.gd`/`.pck`), toggle Audio/DOF/Ownership Lens, **Return to Main Menu**, dan **Quit to Desktop** (memperbaiki bug tidak bisa keluar dari game!).
- `victory_dialog.tscn`: Reveal Secret VP Card sebelum transisi ke podium 3D Ending Screen.

---

### Fase 5 — Bot AI, Save/Load JSON Bersih, & Godot Mod Loader

#### [NEW] `godot/core/ai/`
- `bot_strategy.gd` (base class): `take_turn(session, player)` & `decide_trade(player, offer_map, request_map)` (memporting formula utilitas kelangkaan & *counter-offer* dari `BotPlayer.java`).
- `passive_bot_strategy.gd`, `builder_bot_strategy.gd`, `greedy_bot_strategy.gd`: 3 strategi bawaan siap pakai di Lobby tanpa harus load file eksternal terlebih dahulu.
- `bot_controller.gd`: Orkestrator giliran bot berbasis `await get_tree().create_timer(...)` untuk Setup, Roll, Discard, Robber Move/Steal, Play Card (`Knight > Monopoly > Road Building`), Strategy execution, dan End Turn.

#### [NEW] `godot/core/persistence/`
- `save_load_service.gd`: Serialisasi JSON bersih (`to_dict()` / `from_dict()`) **tanpa reflection**, menyimpan 100% state termasuk:
  - Geometri & data tile/harbor peta (mendukung Custom Map!).
  - Progress internal `SetupPhase` (bisa save & load bahkan saat Setup!).
  - Bangunan, jalan, posisi `robber_tile_id`, seluruh pemain, resource, kartu tangan + `bought_this_turn`, `Deck` draw/discard, stok Bank, timer tersisa, serta `longest_road_holder` & `largest_army_holder` dari *single source of truth*.
- `mod_loader.gd`: Pengganti `PluginLoader.java` yang memuat skrip `.gd` atau paket `.pck` untuk Custom Map, Bot Strategy, dan Custom Experiment Card, lalu mem-publish `EventBus.mod_loaded`.

---

### Fase 6 — Skrip Python Blender (`bpy`) & Panduan Pipeline Aset `.glb`

Membantu produksi aset 3D berkualitas setara referensi gambar Anda secara cepat dan 100% presisi mengikuti grid Godot.

#### [NEW] `godot/blender_tools/generate_clay_kit.py`
- Skrip Python Blender siap dijalankan (`blender --background --python generate_clay_kit.py`) yang secara otomatis membangkitkan & mengekspor `.glb` bersih ke `godot/assets/models/`:
  - 6 variasi *sculpted* **HexTile** (`hex_forest.glb` dengan klaster daun bulat padat + kerikil ala referensi, `hex_hill.glb`, `hex_field.glb`, `hex_mountain.glb`, `hex_banana_garden.glb`, `hex_desert.glb`) dengan radius eksak `0.99 m` dan bevel seragam.
  - `watchtower.glb`, `laboratory.glb`, `transport_pipe.glb`, `harbor_dock.glb`, `number_token_disc.glb`, dan `clay_die.glb`.
  - Origin sudah otomatis diletakkan di titik bawah-tengah `(0, 0, 0)` tanpa material UV berantakan, siap pakai langsung dengan `clay_surface.gdshader` di Godot.

#### [NEW] `godot/blender_tools/ASSET_PIPELINE.md`
- Panduan singkat workflow **AI Image-to-3D (Tripo3D / Meshy / Hunyuan3D 2.0) → Blender Cleanup → Drop-in Godot `.glb`** untuk *hero props* organik (Karakter Nimon, Purple Nimon, Kapal Harbor, detail bangunan kustom).

---

## Verification Plan

### Automated Tests (Pure GDScript Headless Test Suite)
Kita akan membangun test runner mandiri (`godot/tests/run_tests.gd`) yang tidak memerlukan plugin eksternal, mencakup **seluruh aturan core** (termasuk regresi untuk semua bug yang ditemukan di versi Java):
- `test_board_and_map.gd`: Validasi 19 tile, 54 intersection, 72 path, 9 harbor, simetri adjacency, dan koordinat cube.
- `test_production.gd`: Watchtower (+1), Lab (+2), blokir Purple Nimon, aturan *finite bank* (1 pemain vs >1 pemain), dan resource awal Ronde 2 Setup.
- `test_build_and_longest_road.gd`: Biaya & batas maks bangunan, *Distance Rule*, konektivitas pipa terputus oleh bangunan lawan, DFS Longest Road bercabang/siklus, serta transfer/return-to-bank.
- `test_cards_and_victory.gd`: 25 kartu deck, aturan 1 non-VP/giliran, larangan main kartu baru dibeli, **verifikasi `VictoryPointCard` langsung menambah Secret VP & memicu kemenangan ≥10 VP**, serta upgrade Lab memicu cek kemenangan.
- `test_robber_and_trade.gd`: Discard `floor(total/2)` (>7 kartu), larangan pindah ke tile sama, curi acak, Domestic Trade anti-hibah/anti-sejenis, Maritime Trade rasio 2:1/3:1/4:1, dan `BotStrategy.decide_trade()` (Accept/Reject/Counter).
- `test_turn_and_saveload.gd`: Setup *Determine Order* (termasuk tie reroll) + *Snake Draft*, reset flag saat timer habis (`end_turn()`), reset bersih game ke-2, serta round-trip Save/Load JSON (termasuk custom map, setup state, robber ID, dan Longest Road/Largest Army holder).

Perintah eksekusi (via Godot CLI jika path executable tersedia):
```powershell
& "<PATH_TO_GODOT_EXE>" --headless --path "D:\Project\nimonsrep-3d\nimons-republic\godot" --script res://tests/run_tests.gd
```

### Manual Verification (Di Godot Editor 4.3/4.4+)
1. **Verifikasi Visual *Studio Monochrome Clay***:
   - Buka `godot/project.godot` di Godot Editor, jalankan scene utama (`F5`).
   - Pastikan papan 19 hex, laut, bangunan, dan pipa tampil **100% putih porselen matte** dengan bayangan kontak SSAO lembut dan efek *tilt-shift* DOF di tepi layar.
   - Uji **Ownership Color Lens** (tekan `Tab` / klik ikon Mata / hover kartu pemain) → warna pigmen pemain mengalir mulus ke bangunan & pipa lalu kembali ke putih saat dilepas.
   - Uji mode penempatan jalan/Watchtower/Lab/Robber → hanya slot valid yang ter-highlight berwarna kontras.
2. **Verifikasi Gameplay End-to-End**:
   - Mainkan 1 sesi penuh 3–4 pemain (campuran Human & Bot): Setup (*order roll* + *snake draft*), Roll & Manual Dice, Produksi, Dadu 7 (Discard + Move Robber + Steal), Trade (Human handover + Bot counter-offer + Maritime Port), beli/mainkan Kartu Temuan, Save → Load JSON dari Main Menu, capai 10 VP → Ending Screen 3D Podium + Fireworks → kembali ke Main Menu → mulai game ke-2 (pastikan state 100% baru & tidak ada audio bocor).
