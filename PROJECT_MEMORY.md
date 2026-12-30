# MessGame — Project Memory

> Living reference for both humans and AI agents working in `MessGame`.
> Last updated: 2026-12-30

## Overview
- **Engine / Stack**: libGDX (Java, Gradle 8.13), Box2D physics, `box2dlights` dynamic lighting, `gdx-ai` steering/FSM/behavior trees, `gdx-controllers`, **Ashley ECS** (active simulation & client render architecture).
- **Primary package**: `com.rebelo.messgame` (inside `core/src/main/java`).
- **Desktop launcher**: `lwjgl3` (`io.github.some_example_name.lwjgl3.Lwjgl3Launcher`).
- **Other Gradle modules**: `core`, `lwjgl3`, `android`, `html`, `ios`, `headless`.

## Goals & Vision

### Theme & Presentation
- **Visual Theme**: Futuristic dystopia blended with pockets of spiritual / Japanese-inspired natural elements (rainy neon alleyways contrasted with serene Zen gardens, monasteries, and warm shoji interiors).
- **Agents**: Plan to make agents 3D modeled and animated (using role-based 2D top-down tokens as placeholders for now).
- **Vehicles**: Plan to make vehicles 3D modeled and animated (using true-to-scale 2D top-down sprites as placeholders for now).

### 1. Signature Mechanic — Action Ledger, Habits & Karma
- **Action Ledger**: Every meaningful action, decision, and interaction (theft, charity, violence, honest work, meditation, law-breaking) is logged with context (intent, need state, target, outcome).
- **Behavioral Habits (Short/Medium-Term)**: Repeated actions adjust habit weights that bias the agent's autonomous offline decisions (e.g., repeated theft increases the likelihood of choosing theft again when logged off). Habits decay slowly over time and can be reshaped through conscious online play or scheduled practices (work, study, meditation).
- **Karma (Long-Term Cosmic Ledger)**: Moral/spiritual balance derived from context and intent—distinct from local legality (e.g., stealing food while starving or breaking an unjust law weighs differently than harming an innocent for greed). Governs **Rebirth** realm placement, **Enlightenment**, and subtle world/spiritual interactions.

### 2. Agent-Based Simulation (3-Layer Hybrid AI)
- **Layer 1 — Needs & Psychology (Soft Maslow Weighting)**: Agents track continuous needs across Physiological (hunger, thirst, sleep, health), Safety (shelter, threat, financial stability), Belonging (relationships, community), Esteem (reputation, mastery), and Self-Actualization (purpose, spiritual growth). Lower tiers sharply amplify urgency without hard cliffs, allowing realistic trade-offs.
- **Layer 2 — Economic Decision Making & Bounded Rationality**: Agents evaluate candidate actions using perceived expected utility (`P(success) × Benefit − P(failure) × Cost`), shaped by human cognitive biases (loss aversion, present bias / hyperbolic discounting, sunk cost, availability bias after recent arrests/threats, and individual risk tolerance).
- **Layer 3 — Execution (`gdx-ai` Behavior Trees)**: The chosen high-level goal activates a focused Behavior Tree responsible only for executing that task—keeping economic reasoning out of tree structure.

### 3. Persistent Headless Servers, Player Control & Federation
- **One Player, One Agent**: Each connected user controls a single persistent agent within a district server; when they disconnect, the autonomous AI takes over that exact same entity.
- **Headless-First Simulation**: Every server instance must run without graphics or audio (leveraging the `headless` module). Simulation state (physics, AI, economy, laws, karma) must remain cleanly decoupled from rendering (`Sprite`, `TextureAtlas`, `TiledMap`, `RayHandler`).
- **Gateway & Inter-Server Travel**: A future gateway service handles authentication, server placement/load-balancing, and cross-server state transfer so agents and goods can travel or trade between persistent instances (with transit time, tariffs, and customs checks).

### 4. Localized Governance & Law
- **District Policy Profiles**: Each server instance defines local laws, tax rates (income, sales, import/export), policing intensity, contraband rules, fines, and prison sentences.
- **Emergent Pressure**: Policy differences between instances drive authentic economic behavior—e.g., high taxes and weak enforcement spawn black markets and cross-server smuggling, while strict policing raises safety and prison populations (connecting directly to the city's **Police Station**, **Hospital**, and **Prison** districts).

### 5. Offline Autonomy & 24-Hour Schedule
- **Per-Hour Daily Schedule**: Players configure a high-level daily plan in 1-hour blocks (e.g., `08:00 WORK`, `12:00 EAT`, `18:00 MEDITATE`, `23:00 SLEEP`).
- **Strict Override Hierarchy**:
  1. **Survival & Reflexes** (lethal threats, dodging/combat evasion, critical hunger/thirst/injury) — *always overrides everything*.
  2. **Mandatory World Constraints** (arrest/incarceration, hospitalization, unconsciousness).
  3. **User Daily Schedule** (soft high-level intent for the current hour).
  4. **Habits & Utility** (fills unscheduled hours and determines *how* scheduled tasks are performed—e.g., buying lunch vs. stealing it).
- **Return Summary** *(target UX)*: Log key offline events so returning players can review what their agent earned, spent, risked, and how their habits/karma shifted.

### 6. Rebirth Cycle (Samsara) & Enlightenment
- **Karma-Driven Respawn**: On death, the agent is reborn into a realm determined by accumulated karma: **Insect → Animal → Human**.
  - **Insect**: Brief, survival-focused lifecycle with limited agency; teaches caution and lets players cycle back quickly rather than getting stuck.
  - **Animal**: Enhanced senses, pack/territory instincts, scavenging/companion roles.
  - **Human**: Highest biological realm—full economy, jobs, laws, scheduling, and moral agency.
- **Physical Reset**: Body, wealth, and legal record reset on rebirth, while the karma ledger (and optionally faint traits/echoes) carries forward.
- **Enlightenment (Emergent State & Aura)**: Not a separate realm, but a rare, earned state visible as a subtle **aura** around the agent.
  - **Karmic Signature**: Achieved when an agent's karmic log consistently reflects non-dual care—acting as though the entire server and everyone in it are themselves (non-harm, generosity, forgiveness, selfless service across time).
  - **Behavioral Signature**: Remains calm under stress, threat, or injustice; does not react negatively or retaliate; consistently chooses compassion and loving-kindness in both online and autonomous offline decisions.
  - **Graceful Loss/Maintenance**: Because it is rooted in ongoing action rather than a permanent unlock, drifting back into reactive or harmful habits fades the aura naturally.

### 7. Tiered Locomotion (Pathfinding + Steering)
- Behavior Trees select whichever movement layer is most efficient for the task:
  - **Macro Pathfinding** (graph/A* routing across roads, sidewalks, and doorways) for long-distance travel.
  - **Meso Path Following** to traverse waypoints cleanly along streets and interiors.
  - **Micro Steering** (`gdx-ai` steering + Box2D raycast feelers) for obstacle avoidance, crowd separation, pursuit, evasion, and projectile dodging.

### 8. Production, Assembly & Services (Real-Space Economy)
- **Firms & Physical Presence**: Workshops, retail stalls, clinics, transport, and spiritual services own physical buildings, stations, inventories, and treasuries. Output only advances while workers are physically present at their stations.
- **Supply Chains**: Raw inputs → Production/Assembly → Goods & Services → Local Retail or Cross-Server Export.
- **Productivity Factors**: Individual output scales with **education**, **domain skills**, **role experience/tenure**, **physical state** (hunger, fatigue, injury/illness), and **mental state** (stress, morale, safety, spiritual calm).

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

### 0. Ashley ECS & Headless Simulation (`sim/`, `ecs/`)
- `SimulationWorld` (`sim/SimulationWorld.java`): Headless-safe simulation core owning the Ashley `Engine`, Box2D `World`, fixed-timestep accumulator (`1/60s`), and day/night ambient clock. Zero rendering, audio, `TiledMap`, `Sprite`, or `RayHandler` dependencies.
- `HeadlessServerApp` (`sim/HeadlessServerApp.java`): Minimal headless server app wired into `headless/.../HeadlessLauncher.java` (`updatesPerSecond = 60`).
- **Components** (`ecs/components/`, O(1) lookups via `Mappers`):
  - Simulation (headless-safe): `TransformComponent`, `PhysicsBodyComponent`, `AgentComponent`, `ProjectileComponent`, `PropComponent`, `DestroyComponent` (deferred safe Box2D body cleanup), `IntentComponent` (`PLAYER`/`GAMEPAD`/`AI`/`NETWORK`), `NeedsComponent` (soft Maslow tiers + `threatTimer`), `KarmaLedgerComponent` (append-only log + `karmaScore` + `enlightenmentProgress`), `HabitsComponent`, `ScheduleComponent` (24-hour `Activity[]`), `EnlightenedComponent` (aura state + calm factor), `FirmComponent`, `WorkerComponent`, `BehaviorTreeComponent`.
  - Client-only: `SpriteRenderComponent` (layered: `LAYER_PROP`, `LAYER_PROJECTILE`, `LAYER_AGENT`), `CrosshairComponent`, `CameraTargetComponent`, `LightComponent`.
- **Systems** (`ecs/systems/`):
  - Headless-safe: `PhysicsStepSystem`, `TransformSyncSystem`, `ThreatDetectionSystem` (provokes non-enlightened NPCs on nearby projectiles/aiming; Enlightened agents stay calm), `BehaviorTreeSystem`, `AgentControlSystem`, `DayNightSystem`, `DestroySystem`.
  - Client-only: `InputSystem` (writes player `IntentComponent`), `CameraFollowSystem`, `TileMapRenderSystem`, `SpriteRenderSystem` (draws props, projectiles, pulsing procedural **Enlightenment aura**, agents, and crosshairs), `LightingSystem`.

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
- `AIAgentController`: Real-time combat & evasion AI targeting the MNK player (`KeyboardAgentController`, fallback to any non-AI `HumanAgent`). Combat is gated by `setCombatEnabled(boolean)` driven by the NPC's Behavior Tree (`PATROL` vs. `COMBAT`):
  - Chases/orbits within `2.8–5.5 m`, backs off if too close.
  - Leads target slightly, checks Box2D line-of-sight, charges snowballs (`0.35–0.90 s`) and throws with a cooldown (`0.65–1.25 s`).
  - Scans `ProjectileFactory.getInstance().getProjectiles()` to turbo-dodge incoming snowballs perpendicularly (flipping sides if blocked).
  - Anticipates when the player aims within a ~`21°` cone inside `10 m` and jukes defensively.
  - Uses 3 Box2D raycast feelers (center + ±`32°`) to steer around physical obstacles and soft map-boundary avoidance.
- **ECS Behavior Tree** (`assets/ai/human_combat.tree` + `ai/ecs/*`): Uses `gdx-ai`'s `dynamicGuardSelector` pattern (`IsProvokedCondition` → `SnowballSkirmishTask`, `IsHungryEcsCondition`/`IsThirstyEcsCondition` → `SatisfyNeedTask`, fallback → `PatrolIdleTask`).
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
  - Default spawned agents (`MAX_LOCAL_SLOTS = 3`) near the main avenue intersection (`30×32, 22×32`), all registered as Ashley entities with core simulation components:
    1. `AIAgentController` (`agent_police`) — `WorkerComponent` + `BehaviorTreeComponent` (`ai/human_combat.tree`); starts in `PATROL`, switches to `COMBAT` when provoked.
    2. `GamepadAgentController` (`agent_monk`) — spawned with `EnlightenedComponent` (renders pulsing gold-cyan aura; remains calm under provocation).
    3. `KeyboardAgentController` (`agent_civilian`, default `CameraTargetComponent`, `IntentComponent.Source.PLAYER`).
  - Ambient props (`addProp`), dynamic lights (`GameLight`), and spawned projectiles (`ProjectileFactory.attachEngine`) are also registered as Ashley entities.
  - HUD displays live `NPC: <STATE>` alongside FPS and build mode.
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
