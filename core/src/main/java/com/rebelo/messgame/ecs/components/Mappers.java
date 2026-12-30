package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.ComponentMapper;

/**
 * Central O(1) ComponentMapper registry for Ashley ECS systems.
 * Always use these instead of entity.getComponent(...) inside update loops.
 */
public final class Mappers {
    public static final ComponentMapper<TransformComponent> transform = ComponentMapper.getFor(TransformComponent.class);
    public static final ComponentMapper<PhysicsBodyComponent> physicsBody = ComponentMapper.getFor(PhysicsBodyComponent.class);
    public static final ComponentMapper<AgentComponent> agent = ComponentMapper.getFor(AgentComponent.class);
    public static final ComponentMapper<ProjectileComponent> projectile = ComponentMapper.getFor(ProjectileComponent.class);
    public static final ComponentMapper<PropComponent> prop = ComponentMapper.getFor(PropComponent.class);
    public static final ComponentMapper<DestroyComponent> destroy = ComponentMapper.getFor(DestroyComponent.class);

    public static final ComponentMapper<IntentComponent> intent = ComponentMapper.getFor(IntentComponent.class);
    public static final ComponentMapper<NeedsComponent> needs = ComponentMapper.getFor(NeedsComponent.class);
    public static final ComponentMapper<KarmaLedgerComponent> karma = ComponentMapper.getFor(KarmaLedgerComponent.class);
    public static final ComponentMapper<HabitsComponent> habits = ComponentMapper.getFor(HabitsComponent.class);
    public static final ComponentMapper<ScheduleComponent> schedule = ComponentMapper.getFor(ScheduleComponent.class);
    public static final ComponentMapper<EnlightenedComponent> enlightened = ComponentMapper.getFor(EnlightenedComponent.class);
    public static final ComponentMapper<FirmComponent> firm = ComponentMapper.getFor(FirmComponent.class);
    public static final ComponentMapper<WorkerComponent> worker = ComponentMapper.getFor(WorkerComponent.class);
    public static final ComponentMapper<BehaviorTreeComponent> behaviorTree = ComponentMapper.getFor(BehaviorTreeComponent.class);

    // Client-only mappers
    public static final ComponentMapper<SpriteRenderComponent> spriteRender = ComponentMapper.getFor(SpriteRenderComponent.class);
    public static final ComponentMapper<CrosshairComponent> crosshair = ComponentMapper.getFor(CrosshairComponent.class);
    public static final ComponentMapper<CameraTargetComponent> cameraTarget = ComponentMapper.getFor(CameraTargetComponent.class);
    public static final ComponentMapper<LightComponent> light = ComponentMapper.getFor(LightComponent.class);

    private Mappers() {}
}
