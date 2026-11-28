# 04 — Blueprint Remake: Godot 4 (GDScript) + Clay Render Style

Dokumen ini menjadi panduan awal untuk membangun ulang **Banana Republic** di **Godot Engine 4** menggunakan **GDScript**, dengan arsitektur yang bersih dan rombakan total visual bergaya **Clay Render** + UI **Claymorphism**.

---

## 1. Translasi Arsitektur: Java OOP → Godot 4 (GDScript)

Prinsip utama: **pisahkan 100% *pure game rules* (tanpa dependensi `Node3D`/`Control`) dari lapisan Presentasi 3D & UI**, lalu hubungkan lewat **Godot Signals**. Ini membuat logika game sangat mudah diuji (mis. dengan GUT / GdUnit4) dan tidak pernah mengalami bug lifecycle seperti `BaseScreen` JavaFX.

| Konsep di Versi Java | Padanan Idiomatis di Godot 4 (GDScript) |
| :--- | :--- |
| `GameEventBus` (Singleton + `Consumer`) | **Autoload `EventBus`** berisi `signal` terketik (`signal dice_rolled(player_id, d1, d2)`, `signal building_placed(...)`, dst.) |
| `GameFacade` (Singleton) | **Autoload `GameManager`** atau objek `GameSession` (`RefCounted`) yang dibuat baru setiap New Game / Load Game |
| `SceneManager` | **Autoload `SceneFlow`** (transisi layar + fade/clay curtain + kontrol `AudioManager`) |
| `context/*` & `model/*` | Kelas **`RefCounted`** atau **`Resource`** (`.gd` murni): `BoardModel`, `HexTileData`, `IntersectionData`, `PathData`, `HarborData`, `PlayerData`, `DeckData` |
| `manager/*` | Service / Controller kelas murni (`RefCounted`): `TurnController`, `ProductionService`, `BuildService`, `BuildValidator`, `LongestRoadCalculator`, `CardService`, `RobberService`, `TradeService`, `ScoreService` |
| `phase/*` (State Pattern) | Enum `TurnPhase` + State objects (`SetupState`, `RollState`, `TradeState`, `EndState`) atau finite state machine eksplisit di `TurnController` |
| `TimerService` (Java thread + `Platform.runLater`) | Node **`Timer`** bawaan Godot (aman di main thread, tidak perlu sinkronisasi manual, mudah di-pause saat dialog/handover terbuka!) |
| `BotManager` (`PauseTransition`) | `BotController` (`Node`) memakai `await get_tree().create_timer(1.0).timeout` untuk jeda animasi bot |
| `SaveLoadService` (Gson + Reflection) | Method eksplisit `to_dict() -> Dictionary` & `static func from_dict(d: Dictionary)` → `JSON.stringify()` / `FileAccess` (tanpa reflection!) |
| `PluginLoader` (`.jar` + `URLClassLoader`) | **Godot Mod/Plugin System**: muat file `.pck` (`ProjectSettings.load_resource_pack()`) atau skrip `.gd` eksternal via `ResourceLoader.load()` yang mewarisi base class `MapGeneratorPlugin`, `BotStrategyPlugin`, `ExperimentCardPlugin` |
| `GameBoardRenderer` (2D Canvas) | **`Board3D` (`Node3D`)** dengan `MeshInstance3D` / scene `.tscn` untuk tiap HexTile, Intersection, Path, Harbor, Building, dan Purple Nimon |
| `GameInputHandler` (manual pixel hit-test) | **`Area3D` + `CollisionShape3D`** + `Camera3D` raycast (`PhysicsRayQueryParameters3D` / sinyal `input_event` & `mouse_entered`) |
| `gui/dialog/*` (15 modal JavaFX) | Scene `.tscn` modular (`Control`) di dalam `CanvasLayer` UI terpusat (`ModalManager`) |

---

## 2. Desain Visual Terpilih: *Studio Monochrome Clay* (Desktop `Forward+`)

### Keputusan Arah Visual & Target Platform (Dikonfirmasi User)
- **Target Platform**: **Desktop Only** → menggunakan renderer **Godot 4 `Forward+`** penuh (mendukung `SSAO`, `SSIL`, `SDFGI`, `Soft Shadows`, `AgX Tonemapping`, `DOF Blur`).
- **Gaya Visual**: **Studio Monochrome Clay / Architectural Plaster Miniature** (putih gading / krem porselen sangat bersih dan matte `#F2EFEA`–`#EAE6DF`, tanpa tekstur warna/cat pada lingkungan, siluet padat penuh micro-detail organik seperti klaster daun bulat, kerikil, atap berundak, riak air, dan lekukan tanah liat).
- **Aksen Warna Selektif & Highlight**:
  - Lingkungan papan (19 hex, laut, terrain, dermaga) tetap **monokrom putih clay** murni.
  - **Interactive Highlight** (memilih path/jalan, intersection bangunan, upgrade lab, atau tile target Purple Nimon) diberi **warna berbeda** (transisi tint/glow lembut via shader agar sangat kontras di atas papan putih).
  - **Kepemilikan Pemain & Readability**: Bangunan/pipa pemain dan token angka tetap konsisten dengan estetika clay, menggunakan aksen warna (Merah/Biru/Hijau/Kuning + Ungu untuk Purple Nimon) baik sebagai *pastel-glazed clay* maupun *white clay + colored ceramic accent/base ring* agar terbaca seketika saat bermain.

### Resep Teknis *Studio Monochrome Clay* di Godot 4 (`Forward+`)
1. **Geometri & Siluet (Kunci Utama saat Tanpa Warna!)**:
   - Karena papan monokrom putih, **setiap terrain wajib berbeda secara siluet 3D** agar langsung dikenali tanpa warna:
     - `FOREST`: klaster pohon/semak bulat padat (gaya *sculpted foliage* seperti referensi).
     - `HILL`: bukit tanah liat berundak + tungku/tumpukan bata mini.
     - `FIELD`: terasering ladang gandum + gulungan jerami / kincir angin mini.
     - `MOUNTAIN`: puncak batu tajam terpahat + mulut tambang / kristal bijih.
     - `BANANAGARDEN`: pohon pisang/palem khas dengan tandan pisang bergantung.
     - `DESERT`: gumuk pasir halus bergelombang + batu pantai.
2. **Material White Clay Universal (`StandardMaterial3D` / `ShaderMaterial`)**:
   - Albedo putih gading hangat (`#F2EFEA`), `metallic = 0.0`, `roughness = 0.80–0.90`, `specular = 0.20–0.30`.
   - Permukaan sangat halus (porselen/plaster matte — bukan sidik jari kasar); micro-grain sangat tipis bila diperlukan.
   - Sedikit `Subsurface Scattering` (`0.10–0.20`) agar tepian tipis (daun, atap, kelopak) tampak lembut terkena cahaya.
   - **Shader Highlight**: Parameter uniform `highlight_color` & `highlight_strength` (ditween halus saat hover/valid placement/active selection).
3. **Lighting & Kamera Diorama (`WorldEnvironment` + `Camera3D`)**:
   - **Soft Diffuse Studio Dome**: `DirectionalLight3D` lembut dengan `light_angular_distance` tinggi (bayangan tanpa garis tajam) + langit/ambient studio terang netral-hangat (`#FAF8F5`).
   - **SSAO + SSIL + SDFGI** (kunci 80% tampilan clay!): mempertegas setiap celah antar daun, kerikil, undakan tangga, dan kontak dasar bangunan terhadap tanah.
   - **AgX Tonemapper** (Godot 4.3+) agar warna putih tidak *blown-out* (detail highlight tetap terlihat).
   - **Kamera Telephoto + Tilt-Shift DOF**: FOV sempit (~28°–35°), sudut tinggi (~45°–55°), `CameraAttributesPractical` dengan `dof_blur_far` & `dof_blur_near` halus agar memberi efek miniatur persis referensi.
4. **Strategi Produksi Aset 3D (Greybox-First + Hybrid AI/Blender)**:
   - **Jangan buat semua model Blender dulu sebelum skala dikunci di Godot.**
   - Mulai dengan **Vertical Slice Greybox** di Godot (19 hex prosedural + lighting/SSAO/DOF + kunci grid unit, mis. hex radius `R = 1.0m`), baru produksi & *drop-in replace* `.glb` bertahap.
   - **Hybrid Pipeline**:
     - *Procedural / Blender Python (`bpy`) & Geometry Nodes*: Base hex beveled, klaster daun bulat, kerikil, riak air, pipa, dermaga, token angka timbul (presisi 100% pas ke grid).
     - *AI-Assisted (Image Concept → Image-to-3D seperti Meshy / Tripo3D / Rodin / Hunyuan3D 2.0 → cleanup Blender)*: Prop hero organik seperti Watchtower, Laboratory, kapal pelabuhan, pohon pisang, dan karakter Nimon/Purple Nimon. Karena memakai 1 material white clay universal di Godot, kelemahan UV/tekstur AI 3D tidak menjadi masalah.

### Rombakan UI: *Minimalist Monochrome Claymorphism* di Godot `Control`
- Panel UI membulat lembut dengan palet putih porselen/krem hangat + *soft shadow* + teks charcoal gelap yang tajam, sehingga menyatu dengan dunia 3D monokrom, sementara aksen warna hanya muncul pada indikator pemain aktif, tombol aksi utama, ikon resource, dan highlight interaksi.
- Pisahkan `CanvasLayer` untuk: (1) HUD minimalis agar papan 3D selalu dominan, (2) Overlay dialog (*Trade*, *Cards*, *Discard*, *Steal*, *Turn Handover*, *Settings/Save/Load*), (3) Toast notifikasi & Activity Log yang dapat di-collapse.

---

## 3. Rekomendasi Struktur Folder Proyek Godot
```text
banana-republic-godot/
├── project.godot
├── assets/
│   ├── models/          # .glb (tiles, watchtower, lab, pipe, harbor, nimons, dice)
│   ├── textures/        # clay_fingerprint_normal.png, clay_roughness.png, UI icons
│   ├── materials/       # Shared .tres clay materials & shaders
│   ├── fonts/           # Rounded / chunky display font + clean readable body font
│   └── audio/           # BGM, pop/squish clay SFX, dice clack, firework
├── core/                # Pure GDScript (0 ketergantungan Node3D/Control)
│   ├── model/           # board_model.gd, hex_tile.gd, player_data.gd, deck.gd, cards/
│   ├── rules/           # build_validator.gd, longest_road_calculator.gd, standard_map_generator.gd
│   ├── managers/        # turn_manager.gd, production_manager.gd, build_manager.gd, trade_manager.gd, robber_manager.gd, card_manager.gd, score_manager.gd
│   ├── ai/              # bot_strategy.gd, builder_bot.gd, greedy_bot.gd
│   └── persistence/     # save_load_service.gd, mod_loader.gd
├── autoload/            # event_bus.gd, game_manager.gd, scene_flow.gd, audio_manager.gd
├── scenes/
│   ├── main_menu/       # 3D clay island turntable + UI menu
│   ├── lobby/           # 3D preview nimon characters + session setup
│   ├── game/            # game_world.tscn, board_3d.gd, camera_rig.gd, hex_tile_3d.tscn, dice_roller_3d.tscn
│   ├── ui/              # hud.tscn, dialogs/ (trade, card, discard, steal, handover, settings, victory)
│   └── ending/          # 3D clay podium + fireworks + recap table
└── tests/               # GUT / GdUnit4 unit tests untuk seluruh core/
```
