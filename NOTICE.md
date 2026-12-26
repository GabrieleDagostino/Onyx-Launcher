# Onyx Launcher — Attribuzioni & Licenze

## UI & Design
Implementazione nativa Android basata su `Minimal-TV-Launcher-Prototype`.

## Motore Fire OS Home Redirect (MIT License)
La logica di redirezione del tasto Home, auto-ripristino Accessibility Service, fallback `READ_LOGS`,
bridge ADB loopback locale e helper nativo `homekeyd` è adattata da:

- **Home Redirect** (`https://github.com/Home-Redirect/firetv-home-redirect`) — MIT License (`LICENSE-home-redirect.txt`).
- **Stickman** (`https://github.com/MohamedNofal/stickman`) di Mohamed Nofal — MIT License (`native/LICENSE-stickman.txt`, `src/it/minimal/tvlauncher/redirect/adb/LICENSE-stickman.txt`), inclusa la logica di `BridgeService`/`MiniTcp` per la connessione ADB locale su Fire OS e `remapd`/`remote_pick.h`.

Modifiche apportate per evitare conflitti con un'eventuale installazione parallela di Home Redirect:
- Package: `it.minimal.tvlauncher`
- Directory helper: `/data/local/tmp/minimaltvlauncher/`
- Porta locale helper: `47821`
- Virtual phys: `minimaltv/virtual` (ignora anche `remapd/virtual` e `homeredirect/virtual`)
- Log tag: `MinimalTVLauncher`
