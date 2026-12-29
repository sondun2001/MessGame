# MessGame — Project Memory

> Living reference for both humans and AI agents working in `MessGame`.
> Last updated: 2026-12-29

## Overview
- **Engine / Stack**: libGDX (Java, Gradle 8.13), Box2D physics, `box2dlights` dynamic lighting, `gdx-ai` steering/FSM/behavior trees, `gdx-controllers`, Ashley (present as a dependency, not yet wired in).
- **Primary package**: `com.rebelo.messgame` (inside `core/src/main/java`).
- **Desktop launcher**: `lwjgl3` (`io.github.some_example_name.lwjgl3.Lwjgl3Launcher`).
- **Other Gradle modules**: `core`, `lwjgl3`, `android`, `html`, `ios`, `headless`.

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
- `MessMap`: Owns the `TiledMap`, `OrthoCamController`, `RayHandler`, `World` contact listener, tile layers, `TextureAtlas`, `_gameObjects`, and `_agents`.
  - Default spawned agents (`MAX_LOCAL_SLOTS = 3`):
    1. `(30, 30)` px — `AIAgentController`
    2. `(60, 60)` px — `GamepadAgentController`
    3. `(90, 90)` px — `KeyboardAgentController` (default camera target)
  - Number keys switch `_mode`: `1` (`8`) place building, `2` (`9`) place light, `3` (`10`) pathfinding placeholder, other keys = `0`.
  - Clicking an existing building/light cell destroys it.
- `ControllerManager`: Listens for gamepad connections/disconnects and posts `ButtonDownEvent` (`JOIN`) to `EventBus`. `MessMap.buttonDown` assigns joining controllers to available `AIAgentController` slots.
- `BuildingFactory`: Creates physical tile building components.
- `NetworkManager` / `GameManager`: Early stubs.

## Assets
- Texture atlas: `assets/data/MessAssets.pack` + `assets/data/MessAssets.png` (`256×128`, `RGBA8888`, `Nearest` filter).
- Tiles are `32×32` px on a `34` px stride (`xy` offsets: `1, 35, 69, 103`).
- Current regions include: `concrete`, `crosshair` (at `103, 1` — white `+` with dark outline), `grass`, `grass_water_2`, `grass_water_3`, `light_off`, `light_on`, `support`, `wall`, `wall_1_corner`, `water`.

## Known Quirks / Notes
- Legacy `ai/*.tree` behavior-tree files and `ai/human/*` / `ai/dog/*` task classes still exist in the repo, though `AIAgentController` now drives the NPC directly with real-time steering/evasion.
- `Projectile.update` kills projectiles when `linVel.isZero(5f)`, so very short clicks on `Snowballs` produce small impulses that stop quickly; holding to charge produces longer throws.
- `MessMap` uses deprecated/unchecked APIs noted during compilation (harmless warnings).
- `Box2dSteeringEntity.wrapAround(...)` method still exists in the class body, just no longer called.
