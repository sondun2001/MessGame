# MessGame — Project Memory

> Living reference for both humans and AI agents working in `MessGame`.
> Last updated: 2026-12-30

## Overview
- **Engine / Stack**: libGDX (Java, Gradle 8.13), Box2D physics, `box2dlights` dynamic lighting, `gdx-ai` steering/FSM/behavior trees, `gdx-controllers`, Ashley (present as a dependency, not yet wired in).
- **Primary package**: `com.rebelo.messgame` (inside `core/src/main/java`).
- **Desktop launcher**: `lwjgl3` (`io.github.some_example_name.lwjgl3.Lwjgl3Launcher`).
- **Other Gradle modules**: `core`, `lwjgl3`, `android`, `html`, `ios`, `headless`.

## Goals
- **Visual Theme**: Futuristic dystopia blended with pockets of spiritual / Japanese-inspired natural elements (inspired by rainy neon alley pixel art).
- **Agents**: Plan to make agents 3D modeled and animated (using role-based 2D top-down tokens as placeholders for now).
- **Vehicles**: Plan to make vehicles 3D modeled and animated (using true-to-scale 2D top-down sprites as placeholders for now).

## Build & Run Commands (Windows PowerShell)
- **Compile desktop**: `.\gradlew.bat lwjgl3:compileJava`
- **Launch desktop**: `.\gradlew.bat lwjgl3:run`
- **Note**: Gradle caches live under `C:\Users\sondu\.gradle` (requires access outside restricted sandboxes).

## Coordinate Systems & Key Constants
Defined in `MessGame.java`:
- `PIXELS_PER_METER = 64.0f`
- `REF_WIDTH = 1024`, `REF_HEIGHT = 768`
- **Box2D world** (`world`, bodies, lights, projectiles, steering, raycasts): **meters**.
- **Rendering / TiledMap / `OrthographicCamera`**: **pixels** (`32×32` px tiles, `512×512` tile map = `16384×16384` px = `256×256` m).
- **Angles**: `Box2dSteeringUtils.vectorToAngle(v)` = `atan2(-v.x, v.y)`, paired with `angleToVector(out, angle)` = `(-sin(angle), cos(angle))`. Both `HumanAgent.useHand(...)` and controllers use this convention.
- **Gravity**: `(0, 0)` (top-down 2D).

## Render & Update Order
In `MessGame.render()` → `MessMap`:
1. `_camera.update()` (pixel space)
2. `_messMap.renderMap()`:
   - `_cameraController.update()` (follows target if set, clamps to map bounds, calls `camera.update()`)
   - Renders `TiledMap` layers (ground, buildings, objects)
3. `_lightMatrix.set(_camera.combined).scale(PIXELS_PER_METER, PIXELS_PER_METER, 1f)` (**do not** mutate `_camera.combined` directly)
4. `_messMap.updateAndRender(_camera, _lightMatrix)`:
   - Fixed-timestep physics loop (`PHYSICS_STEP = 1/60f`): updates `ProjectileFactory` and steps `world`
   - Frustum-culls `GameObject`s and toggles lights by ambient light threshold
   - `drawObjects()`:
     1. Projectiles / snowballs (`ProjectileFactory.getInstance().draw(...)`) — **below agents, above ground**
     2. Agents (`HumanAgent.draw(...)`, including crosshair `_targetSprite`)
   - Calls `agent.update(delta)` (runs active `IAgentController`, then `Box2dSteeringEntity.update`)
   - Updates day/night cycle (`processDayAndTime()`)
   - Updates & renders `rayHandler` using explicit **meter-space** viewport bounds:
     `rayHandler.setCombinedMatrix(cameraMatrix, camXMeters, camYMeters, camWidthMeters, camHeightMeters)`

On `MessGame.resize(width, height)`:
- Updates `WINDOW_WIDTH`, `WINDOW_HEIGHT`, `DENSITY`, `_camera.setToOrtho(...)`, `_batch` projection matrix.
- Calls `_messMap.resize(width, height)` which calls `rayHandler.useCustomViewport(0, 0, width, height)` (guarded against `width == 0 || height == 0`).

## Abstraction Layers

### 1. Agents & Steering
- `Box2dSteeringEntity` (`ai/steering/Box2dSteeringEntity.java`): Base `Steerable<Vector2>` wrapping a `Sprite`, Box2D `Body`, and `SteeringBehavior<Vector2>`. Edge wrapping (`wrapAround`) is **disabled** (not called in `update`).
- `HumanAgent` (`entities/HumanAgent.java`): Extends `Box2dSteeringEntity`, implements `IAgent`.
  - Has `Hand.LEFT` (default: `Flashlight` `ConeLight`) and `Hand.RIGHT` (default: `Snowballs`).
  - Delegates input/decision-making to an `IAgentController`.
  - Draws `_targetLocation` using `_targetSprite` (`crosshair` region from `MessAssets.pack`).
  - Exposes `getMap()` so controllers/AI can access `MessMap` and agents.
- `HumanAgentFactory` (`services/HumanAgentFactory.java`): Singleton factory that builds circular dynamic Box2D bodies and constructs `HumanAgent`.

### 2. Controllers (`controllers/`)
`IAgentController`: `setOwner(Box2dSteeringEntity)`, `update(float delta)`, `destroy()`.
- `KeyboardAgentController`: MNK player controller.
  - **WASD** movement (normalized diagonals), **Shift** turbo.
  - **Mouse cursor** aims via `_camera.unproject(...)` converted to Box2D meters.
  - **Left click** activates `Hand.RIGHT` (`Snowballs`) while held and releases/throws on release.
  - Uses `GamePadSteering<Vector2>` for linear velocity steering.
- `GamepadAgentController`: Xbox 360 / One controller input (left stick move, right stick aim, L3 turbo, LT/RT hands). Uses `GamePadSteering<Vector2>`.
- `AIAgentController`: Real-time combat & evasion AI targeting the MNK player (`KeyboardAgentController`, fallback to any non-AI `HumanAgent`):
  - Chases/orbits within `2.8–5.5 m`, backs off if too close.
  - Leads target slightly, checks Box2D line-of-sight, charges snowballs (`0.35–0.90 s`) and throws with a cooldown (`0.65–1.25 s`).
  - Scans `ProjectileFactory.getInstance().getProjectiles()` to turbo-dodge incoming snowballs perpendicularly (flipping sides if blocked).
  - Anticipates when the player aims within a ~`21°` cone inside `10 m` and jukes defensively.
  - Uses 3 Box2D raycast feelers (center + ±`32°`) to steer around physical obstacles and soft map-boundary avoidance.
- `NetworkedAgentController`: Placeholder/stub for future networking.

### 3. Equippables & Projectiles (`objects/projectiles/`)
- `IEquippable`: `activate(xPos, yPos, direction, force, delta)` (called while held) and `deactivate()` (called on release).
- `Snowballs`: Accumulates `_firePercent += delta` while held; spawns a `SnowBall` via `ProjectileFactory` on `deactivate()`.
- `Flashlight`: `ConeLight` attached to the agent's Box2D body.
- `Projectile`: Dynamic bullet body with linear drag. Exposes `isAlive()`, `getPosition()`, `getLinearVelocity()`.
- `ProjectileFactory`: Singleton managing active `Projectile` list (`getProjectiles()`, `update(delta)`, `draw(batch)`).

### 4. Camera (`utils/OrthoCamController.java`)
- Supports following any `Box2dSteeringEntity` via `setTarget(...)`, `getTarget()`, `clearTarget()` (also exposed as `MessMap.setCameraTarget(...)` / `getCameraTarget()` for future spectating).
- Default target in `MessMap` is the MNK (`KeyboardAgentController`) agent.
- Clamps camera to map bounds when following or zooming. Free drag-panning is skipped while a target is assigned.

### 5. Map, World & Services (`map/`, `services/`)
- `TileType` (`map/TileType.java`): Enum for ground terrains (`STREET`, `DIRT`, `GRASS`, `WALKWAY`, `SIDEWALK` ordered by transition priority 0→4), interior property floors (`FLOOR_ZEN_SAND`, `FLOOR_KOI_WATER`, `FLOOR_POLICE`, `FLOOR_HOSPITAL`, `FLOOR_MONASTERY`, `FLOOR_PRISON`), edge-aligned perimeter walls (`WALL_WOOD`, `WALL_CONCRETE`, `WALL_PRISON`, `WALL_SHOJI`), and lights (`STREET_LIGHT`, `WALKWAY_LIGHT`).
- `TileAutotiler` (`map/TileAutotiler.java`): Minimal-tile 4-bit cardinal autotiling (`N=1, E=2, S=4, W=8`) using 5–6 rotatable base shapes per family via libGDX `Cell.setRotation(...)`.
  - **Road Scale**: `1` tile (`32px`) = motorcycle, `2` tiles (`64px`) = single car/truck lane, `4` tiles (`128px`) = 2-lane avenue with outer curb shoulders (`_roadEdgeLayer`), dashed amber center dividers, and intersection crosswalks (`_streetLaneLayer`).
  - **Edge-Aligned Walls**: Thin `6px` perimeter wall bands sit on the outer edges of tiles (`_wallMasks`) with matching thin static Box2D edge fixtures so room interiors stay spacious. Painting a floor tile automatically wraps its outer perimeter edges with walls.
  - Runs **only** on tile placement/removal, boot load, city generation, and manual validation (`V`).
- `CityGenerator` (`map/CityGenerator.java`): Procedurally generates a dystopian-Japanese city district on 4-tile-wide avenues with 5 properties: **Zen Garden** (NW), **Buddhist Monastery** (NE), **Police Station** (SW), **Hospital** (SE), and **Prison** (Far NE), populated with lights, parked vehicles, and role-based NPCs.
- `MapProp` (`entities/MapProp.java`): Lightweight renderer for parked placeholder vehicles and stationary role-based agent placeholders.
- `WorldSaveData` (`map/WorldSaveData.java`): JSON save container (`CURRENT_VERSION = 2`, default `version = 0` so legacy files missing a version field auto-upgrade, optional `mask` field for edge walls). Saved to `saves/world_map.json` on exit with `json.setUsePrototypes(false)` and loaded on boot.
- `MessMap`: Owns the `TiledMap`, `OrthoCamController`, `RayHandler`, `World` contact listener, layered `TiledMapTileLayer`s (ground base, wide road outer edges, street lanes/crosswalks, sparse priority-ordered transparent terrain edge overlays, edge-aligned building/light layer, tall object layer), `_props`, `TextureAtlas`, `_gameObjects`, and `_agents`.
  - Default spawned agents (`MAX_LOCAL_SLOTS = 3`) near the main avenue intersection (`30×32, 22×32`):
    1. `AIAgentController` (`agent_police`)
    2. `GamepadAgentController` (`agent_monk`)
    3. `KeyboardAgentController` (`agent_civilian`, default camera target)
  - Build mode keys: `1` Wood Edge Wall, `2` Concrete Edge Wall, `3` Prison Bar Wall, `4` Shoji Timber Wall, `5` Street Light (amber), `6` Walkway Light (cyan), `7` Walkway, `8` Sidewalk, `9` Street, `F` cycle interior floor tiles (auto-wraps outer edges with walls), `G` regenerate city, `V` validate autotiling, `0`/`Esc` Play mode.
  - Clicking an existing wall/light cell in a build mode removes it.
- `ControllerManager`: Listens for gamepad connections/disconnects and posts `ButtonDownEvent` (`JOIN`) to `EventBus`. `MessMap.buttonDown` assigns joining controllers to available `AIAgentController` slots.
- `BuildingFactory`: Creates physical tile building components with `TileType`-specific IDs and Box2D static bodies.
- `NetworkManager` / `GameManager`: Early stubs.

## Assets
- Texture atlas: `assets/data/MessAssets.pack` + `assets/data/MessAssets.png` (`544×376`, `RGBA8888`, `Nearest` filter; `32×32` px tiles with 1px extruded padding on a `34` px stride + variable-size vehicle band at bottom).
- Visual style: Rainy nighttime cyberpunk urban alley blended with serene Japanese/spiritual elements (dark indigo/slate shadows, wet mauve cobblestones, cyan/teal neon reflections, warm amber street glow, raked sand, koi water, tatami wood, glowing shoji screens).
- **77 tiles + 5 vehicles**: base ground & property floors, transparent rotatable edge overlays (`*_edge_*`), wide road overlays (`road_outer_edge`, `road_center_line`, `road_crosswalk`, `road_stop_bar`) + narrow `street_lane_*`, edge-aligned perimeter walls (`wall_wood_edge_*`, `wall_concrete_edge_*`, `wall_prison_edge_*`, `wall_shoji_edge_*`), lights (`street_light_on/off`, `walkway_light_on/off`), role-based agent placeholders (`agent_civilian`, `agent_police`, `agent_medic`, `agent_monk`, `agent_guard`, `agent_inmate`), and true-to-scale vehicle placeholders (`veh_motorcycle` `18×30`, `veh_sedan` `32×56`, `veh_police` `32×58`, `veh_ambulance` `38×68`, `veh_truck` `42×84`).

## Known Quirks / Notes
- Legacy `ai/*.tree` behavior-tree files and `ai/human/*` / `ai/dog/*` task classes still exist in the repo, though `AIAgentController` now drives the NPC directly with real-time steering/evasion.
- `Projectile.update` kills projectiles when `linVel.isZero(5f)`, so very short clicks on `Snowballs` produce small impulses that stop quickly; holding to charge produces longer throws.
- `MessMap` uses deprecated/unchecked APIs noted during compilation (harmless warnings).
- `Box2dSteeringEntity.wrapAround(...)` method still exists in the class body, just no longer called.
