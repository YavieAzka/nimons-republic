# Studio Monochrome Clay — 3D Asset & AI-to-Blender Pipeline

`ProceduralClayMeshes` di Godot (`scenes/game/procedural_clay_meshes.gd`) sudah menyediakan **slot *drop-in replace* otomatis** untuk file `.glb` di folder `godot/assets/models/`. Selama nama filenya cocok, Godot otomatis mengganti mesh placeholder prosedural dan memakaikan shader **`studio_clay_material.tres`** (putih porselen matte + selective highlight & Ownership Color Lens).

---

## 1. Daftar Nama File Drop-In (`godot/assets/models/`)

| Nama File `.glb` | Skala & Origin Wajib | Keterangan |
| :--- | :--- | :--- |
| `hex_forest.glb` | Radius luar `0.985 m`, permukaan atas `Y = 0`, dasar `-0.28 m` | Pointy-top hex (sudut di `-30° + 60°*i`); tengah ±`0.22 m` kosong untuk token angka. |
| `hex_hill.glb` | Sama seperti di atas | Bukit berundak + bata clay. |
| `hex_field.glb` | Sama seperti di atas | Ladang berbaris + jerami/kincir angin. |
| `hex_mountain.glb` | Sama seperti di atas, tinggi maks `≤ 0.65 m` | Puncak batu terpahat. |
| `hex_bananagarden.glb` | Sama seperti di atas | Pohon pisang bertandan. |
| `hex_desert.glb` | Sama seperti di atas | Gumuk pasir halus. |
| `watchtower.glb` | Diameter footprint `~0.32 m`, tinggi `~0.45 m`, origin di bawah-tengah `(0,0,0)` | Bangunan 1 VP. |
| `laboratory.glb` | Diameter footprint `~0.38 m`, tinggi `~0.52 m`, origin di bawah-tengah `(0,0,0)` | Upgrade 2 VP (harus terlihat lebih tinggi & megah daripada Watchtower meski putih). |
| `transport_pipe.glb` | Panjang `0.68 m` sepanjang sumbu **+Z Godot** (**+Y Blender**), diameter `~0.10 m`, origin di dasar tengah | Pipa transportasi penghubung antar vertex. |
| `harbor_ship.glb` | Panjang `~0.34 m`, origin di permukaan air `(0,0,0)` | Perahu layar miniatur pelabuhan. |
| `purple_nimon.glb` | Diameter dasar `~0.34 m`, tinggi `~0.48 m`, menghadap **+Z Godot** (**-Y Blender**), origin di bawah-tengah | Figur Robber (otomatis memancarkan pigmen ungu saat dipindah atau *Ownership Lens*). |

---

## 2. Opsi A — Generate Cepat via Skrip Blender (`generate_clay_kit.py`)

Jika Blender 3.6 / 4.x terpasang:
```powershell
blender --background --python "D:\Project\nimonsrep-3d\nimons-republic\godot\blender_tools\generate_clay_kit.py"
```
Skrip ini langsung mengekspor 10 file `.glb` ber-bevel halus ke `godot/assets/models/` dengan skala 100% pas ke grid Godot. Setelah itu cukup buka ulang Godot Editor agar `.glb` terimpor otomatis.

---

## 3. Opsi B — Workflow AI Image-to-3D → Blender Cleanup (Untuk Hero Assets Ultra-Detail)

Gaya **Studio Monochrome Clay** sangat ideal untuk AI 3D karena **tidak membutuhkan tekstur UV berwarna**:

1. **Buat Gambar Konsep Tunggal**:
   - Prompt contoh: *"Single miniature architectural plaster clay watchtower with tiled roof eaves and stone steps, pure matte white clay render, isolated on pure white background, isometric 3/4 view, studio ambient occlusion, ultra clean silhouette, no text."*
2. **Konversi ke 3D `.glb`**:
   - Upload ke **Tripo3D**, **Meshy.ai**, **Rodin (Hyper3D)**, atau jalankan lokal **Hunyuan3D 2.0 / TRELLIS**.
3. **Cleanup 5 Menit di Blender**:
   - `File → Import → glTF 2.0 (.glb)`.
   - Hapus material bawaan (biarkan polos agar memakai shader `studio_clay_material.tres` di Godot).
   - Atur skala sesuai tabel di Bagian 1 lalu `Ctrl+A → Apply All Transforms`.
   - Pindahkan titik bawah-tengah objek tepat ke `(0, 0, 0)` dan set `Origin to 3D Cursor`.
   - Opsional: tambahkan modifier `Decimate` (target 2.000–8.000 tris per prop, 8.000–20.000 tris per hex) + `Shade Smooth` (atau `Weighted Normal`) agar bayangan SSAO halus dan FPS tetap 60+.
   - `File → Export → glTF 2.0 (.glb)` ke `godot/assets/models/<nama_file>.glb` dengan **Format: glTF Binary (.glb)**, **Materials: No export**, **+Y Up: Checked**.
