# Banana Republic — Knowledge Base & Reference Notes

Folder ini menyimpan catatan pemahaman menyeluruh terhadap repository Java **Banana Republic** (*Nimons Republic*) sebagai referensi permanen untuk pemeliharaan maupun rencana *remake* ke **Godot Engine (GDScript)** dengan gaya visual **Clay Render**.

## Daftar Dokumen

1. **[01-game-rules-and-mechanics.md](./01-game-rules-and-mechanics.md)**  
   Spesifikasi eksak aturan permainan: papan 19 hex (*cube coordinates*, terrain, token angka), 9 pelabuhan, bank terbatas, biaya & batas bangunan, komposisi deck 25 kartu, kartu spesial, alur Setup (*snake draft*), Normal Turn, Robber (*Purple Nimon*), Domestic & Maritime Trade, heuristik Bot AI, dan kondisi kemenangan.
2. **[02-java-codebase-architecture.md](./02-java-codebase-architecture.md)**  
   Peta struktur kode Java secara mendetail: semua package, 9 kontrak interface, 5 context, 7 manager, 4 phase, 7 command, sistem plugin `.jar`, `GameFacade` & 32 `GameEvent`, skema JSON `SaveLoadService`, seluruh layar & 15 dialog JavaFX, mode CLI, status unit test, serta inventaris aset.
3. **[03-known-bugs-and-port-checklist.md](./03-known-bugs-and-port-checklist.md)**  
   Daftar bug kritis, bug GUI, unit test yang gagal kompilasi, masalah CLI, kode legacy/unused, dan inkonsistensi dokumentasi di versi Java—sebagai *checklist* agar tidak ikut terbawa saat *remake* di Godot.
4. **[04-godot-clay-remake-blueprint.md](./04-godot-clay-remake-blueprint.md)**  
   Rencana awal porting arsitektur Java OOP → Godot 4 + GDScript (Node/Scene tree, Autoload, Signals, Pure GDScript Logic, pengganti plugin `.jar`), serta panduan teknis mewujudkan tampilan **Clay Render** (3D miniature diorama + UI *Claymorphism*).

## Ringkasan Cepat Proyek Asal (Java)
- **Genre**: *Turn-based* board strategy game (adaptasi Catan bertema Nimons/Minions) untuk 3–4 pemain (Human *hot-seat* & Bot AI).
- **Stack Asal**: Java 17, JavaFX 21.0.2, Gson 2.10.1, JUnit 5 + TestFX + Monocle, Maven (`if2010-oop2526-tubes2`).
- **Entry Point JavaFX**: `src/main/java/bananarep/BananaRepublicApp.java` (dibungkus `Main.java` & `GuiTestLauncher.java`).
- **Entry Point CLI**: `src/main/java/bananarep/cli/CliGame.java`.
