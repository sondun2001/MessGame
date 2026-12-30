package com.rebelo.messgame.ecs.systems;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.badlogic.gdx.math.Vector2;
import com.rebelo.messgame.ai.steering.Box2dSteeringUtils;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.IntentComponent;
import com.rebelo.messgame.ecs.components.Mappers;
import com.rebelo.messgame.ecs.components.NeedsComponent;
import com.rebelo.messgame.ecs.components.ProjectileComponent;
import com.rebelo.messgame.ecs.components.TransformComponent;

/**
 * Headless-safe perception system that monitors nearby thrown projectiles and aimed players.
 * Non-enlightened agents become provoked (NeedsComponent.threatTimer > 0), triggering
 * the Behavior Tree to switch from calm patrol into snowball skirmish/chase!
 * Enlightened agents remain calm and do not react negatively.
 */
public class ThreatDetectionSystem extends EntitySystem {
    private static final float PROJECTILE_ALERT_RADIUS = 5.5f;
    private static final float AIM_PROVOKE_RANGE = 6.0f;
    private static final float AIM_PROVOKE_DOT = 0.94f;
    private static final float PROVOKE_DURATION = 10.0f;

    private ImmutableArray<Entity> agents;
    private ImmutableArray<Entity> projectiles;

    private final Vector2 tmpToNpc = new Vector2();
    private final Vector2 tmpPlayerFacing = new Vector2();

    public ThreatDetectionSystem(int priority) {
        super(priority);
    }

    @Override
    public void addedToEngine(Engine engine) {
        agents = engine.getEntitiesFor(Family.all(AgentComponent.class, NeedsComponent.class, TransformComponent.class).get());
        projectiles = engine.getEntitiesFor(Family.all(ProjectileComponent.class, TransformComponent.class).get());
    }

    @Override
    public void update(float deltaTime) {
        if (agents == null) return;

        // Find player entity for aim provocation check
        Entity player = null;
        for (int i = 0; i < agents.size(); i++) {
            Entity e = agents.get(i);
            IntentComponent intent = Mappers.intent.get(e);
            if (intent != null && intent.source == IntentComponent.Source.PLAYER) {
                player = e;
                break;
            }
        }

        for (int i = 0; i < agents.size(); i++) {
            Entity npc = agents.get(i);
            NeedsComponent needs = Mappers.needs.get(npc);
            if (needs.threatTimer > 0f) {
                needs.threatTimer = Math.max(0f, needs.threatTimer - deltaTime);
            }

            // Enlightened agents remain calm and do not react negatively to provocation!
            if (Mappers.enlightened.has(npc)) {
                needs.threatTimer = 0f;
                needs.stress = Math.max(0f, needs.stress - deltaTime * 0.25f);
                continue;
            }

            // Skip player entities
            IntentComponent npcIntent = Mappers.intent.get(npc);
            if (npcIntent != null && npcIntent.source == IntentComponent.Source.PLAYER) {
                continue;
            }

            TransformComponent npcTransform = Mappers.transform.get(npc);
            boolean provoked = false;

            // 1. Check nearby flying projectiles
            if (projectiles != null) {
                for (int j = 0; j < projectiles.size(); j++) {
                    Entity pEntity = projectiles.get(j);
                    ProjectileComponent pc = Mappers.projectile.get(pEntity);
                    if (pc.projectile == null || !pc.projectile.isAlive()) continue;
                    TransformComponent pTransform = Mappers.transform.get(pEntity);
                    float dist2 = npcTransform.position.dst2(pTransform.position);
                    if (dist2 <= PROJECTILE_ALERT_RADIUS * PROJECTILE_ALERT_RADIUS) {
                        provoked = true;
                        break;
                    }
                }
            }

            // 2. Check if the player is aiming right at the NPC while clicking/holding a throw
            if (!provoked && player != null && player != npc) {
                TransformComponent playerTransform = Mappers.transform.get(player);
                IntentComponent playerIntent = Mappers.intent.get(player);
                float dist = npcTransform.position.dst(playerTransform.position);
                if (playerIntent != null && playerIntent.useRightHand && dist <= AIM_PROVOKE_RANGE && dist > 0.05f) {
                    Box2dSteeringUtils.angleToVector(tmpPlayerFacing, playerTransform.rotationRad);
                    tmpToNpc.set(npcTransform.position).sub(playerTransform.position).nor();
                    if (tmpPlayerFacing.dot(tmpToNpc) >= AIM_PROVOKE_DOT) {
                        provoked = true;
                    }
                }
            }

            if (provoked) {
                needs.threatTimer = PROVOKE_DURATION;
                needs.stress = Math.min(1f, needs.stress + 0.1f * deltaTime);
            } else {
                needs.stress = Math.max(0f, needs.stress - 0.05f * deltaTime);
            }
        }
    }
}
