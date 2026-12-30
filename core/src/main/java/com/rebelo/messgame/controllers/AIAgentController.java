package com.rebelo.messgame.controllers;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.Fixture;
import com.badlogic.gdx.physics.box2d.RayCastCallback;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.rebelo.messgame.MessGame;
import com.rebelo.messgame.ai.steering.Box2dSteeringEntity;
import com.rebelo.messgame.ai.steering.Box2dSteeringUtils;
import com.rebelo.messgame.entities.HumanAgent;
import com.rebelo.messgame.map.MessMap;
import com.rebelo.messgame.objects.projectiles.Projectile;
import com.rebelo.messgame.services.ProjectileFactory;
import com.rebelo.messgame.utils.GamePadSteering;

/**
 * AI controller that chases the human player, charges/throws snowballs,
 * dodges incoming snowballs, anticipates when the player is aiming at it,
 * and steers around physical obstacles using Box2D raycasts.
 */
public class AIAgentController implements IAgentController, Pool.Poolable {

    private static final float STEERING_EPSILON = 0.05f;
    private static final float INPUT_FORCE = 1f;

    // Combat distance bands (meters)
    private static final float PREFERRED_MIN_DIST = 2.8f;
    private static final float PREFERRED_MAX_DIST = 5.5f;
    private static final float THROW_MAX_DIST = 9.0f;

    // Snowball charging & cooldown (seconds)
    private static final float MIN_CHARGE_TIME = 0.35f;
    private static final float MAX_CHARGE_TIME = 0.90f;
    private static final float MIN_COOLDOWN = 0.65f;
    private static final float MAX_COOLDOWN = 1.25f;

    // Defensive evasion (meters / dot product)
    private static final float DODGE_RANGE = 6.5f;
    private static final float DODGE_MISS_THRESHOLD = 1.25f;
    private static final float AIM_ALERT_RANGE = 10.0f;
    private static final float AIM_ALERT_DOT = 0.93f; // ~21 degree cone

    // Obstacle avoidance raycast feelers (meters)
    private static final float FEELER_LENGTH = 1.6f;
    private static final float SIDE_FEELER_ANGLE_RAD = 32f * MathUtils.degreesToRadians;

    private HumanAgent _humanAgent;
    private GamePadSteering<Vector2> _steering;

    // Combat gating driven by Behavior Tree (calm patrol when false, snowball skirmish when true)
    private boolean _combatEnabled = false;

    // Throwing state
    private boolean _isCharging;
    private float _chargeTimer;
    private float _targetChargeTime;
    private float _cooldownTimer = 0.5f;

    public void setCombatEnabled(boolean enabled) {
        if (_combatEnabled == enabled) return;
        _combatEnabled = enabled;
        if (!enabled && _humanAgent != null) {
            _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
            _humanAgent.turboEnabled(false);
            _isCharging = false;
            _rotationTarget.setZero();
            _humanAgent.showTarget(_rotationTarget);
        }
    }

    public boolean isCombatEnabled() {
        return _combatEnabled;
    }

    // Strafe state
    private float _strafeSign = 1f;
    private float _strafeSwitchTimer = 1.8f;

    // Reusable scratch vectors (avoid per-frame GC)
    private final Vector2 _desiredMove = new Vector2();
    private final Vector2 _dodgeForce = new Vector2();
    private final Vector2 _avoidForce = new Vector2();
    private final Vector2 _toTarget = new Vector2();
    private final Vector2 _aimDir = new Vector2();
    private final Vector2 _playerFacing = new Vector2();
    private final Vector2 _perp = new Vector2();
    private final Vector2 _toNpc = new Vector2();
    private final Vector2 _projVelNorm = new Vector2();
    private final Vector2 _feelerDir = new Vector2();
    private final Vector2 _feelerEnd = new Vector2();
    private final Vector2 _rotationTarget = new Vector2();
    private final Vector2 _predictedTarget = new Vector2();

    // Reusable raycast callback
    private final ObstacleRayCallback _obstacleRayCallback = new ObstacleRayCallback();
    private final LineOfSightCallback _losCallback = new LineOfSightCallback();

    public AIAgentController(HumanAgent humanAgent) {
        _humanAgent = humanAgent;
        _steering = new GamePadSteering<Vector2>(_humanAgent, STEERING_EPSILON);
    }

    @Override
    public void setOwner(Box2dSteeringEntity agent) {
        reset();
        _humanAgent = (HumanAgent) agent;
        _steering = new GamePadSteering<Vector2>(_humanAgent, STEERING_EPSILON);
        _humanAgent.setSteeringBehavior(_steering);
    }

    @Override
    public void update(float delta) {
        if (_humanAgent == null || _humanAgent.getMap() == null) {
            return;
        }

        if (!_combatEnabled) {
            _steering.setVelocity(0f, 0f);
            return;
        }

        MessMap map = _humanAgent.getMap();
        HumanAgent target = findTargetPlayer(map);
        if (target == null) {
            _steering.setVelocity(0f, 0f);
            _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
            return;
        }

        Vector2 myPos = _humanAgent.getPosition();
        Vector2 targetPos = target.getPosition();

        // Update strafe direction periodically so movement feels lively
        _strafeSwitchTimer -= delta;
        if (_strafeSwitchTimer <= 0f) {
            _strafeSwitchTimer = MathUtils.random(1.2f, 2.6f);
            if (MathUtils.randomBoolean(0.65f)) {
                _strafeSign = -_strafeSign;
            }
        }

        // Vector from NPC to player
        _toTarget.set(targetPos).sub(myPos);
        float distToTarget = _toTarget.len();
        Vector2 dirToTarget = distToTarget > 0.001f ? _aimDir.set(_toTarget).scl(1f / distToTarget) : _aimDir.set(0f, 1f);

        // Compute base chase / skirmish / strafe movement
        _desiredMove.setZero();
        if (distToTarget > PREFERRED_MAX_DIST) {
            // Chase the player with a slight flank offset
            _desiredMove.set(dirToTarget);
            _perp.set(-dirToTarget.y, dirToTarget.x).scl(0.25f * _strafeSign);
            _desiredMove.add(_perp);
        } else if (distToTarget < PREFERRED_MIN_DIST) {
            // Back off while strafing
            _desiredMove.set(-dirToTarget.x * 0.7f, -dirToTarget.y * 0.7f);
            _perp.set(-dirToTarget.y, dirToTarget.x).scl(0.85f * _strafeSign);
            _desiredMove.add(_perp);
        } else {
            // Orbit / strafe at ideal throwing distance
            _perp.set(-dirToTarget.y, dirToTarget.x).scl(_strafeSign);
            _desiredMove.set(_perp);
        }

        // Defensive: check incoming snowballs first (highest priority)
        boolean dodgingProjectile = computeIncomingProjectileDodge(myPos, _dodgeForce);
        boolean playerAimingAtMe = isPlayerAimingAtMe(target, myPos, distToTarget);

        if (dodgingProjectile) {
            _desiredMove.set(_dodgeForce);
            _humanAgent.turboEnabled(true);
        } else if (playerAimingAtMe) {
            // Anticipate the shot and juke perpendicular to the player's aim
            _perp.set(-dirToTarget.y, dirToTarget.x).scl(_strafeSign);
            _desiredMove.scl(0.35f).add(_perp.x * 1.1f, _perp.y * 1.1f);
            _humanAgent.turboEnabled(true);
        } else {
            _humanAgent.turboEnabled(distToTarget > PREFERRED_MAX_DIST + 2.5f);
        }

        // Normalize desired move before adding obstacle avoidance
        if (_desiredMove.len2() > 1f) {
            _desiredMove.nor();
        }

        // Avoid physical obstacles on the map with Box2D raycast feelers
        computeObstacleAvoidance(myPos, _desiredMove, _avoidForce);
        if (!_avoidForce.isZero(0.01f)) {
            _desiredMove.add(_avoidForce.x * 1.8f, _avoidForce.y * 1.8f);
        }

        // Soft map boundary avoidance so NPC stays inside the map
        applyMapBoundaryAvoidance(map, myPos, _desiredMove);

        if (_desiredMove.len2() > 0.001f) {
            _desiredMove.nor();
            _steering.setVelocity(_desiredMove.x * INPUT_FORCE, _desiredMove.y * INPUT_FORCE);
        } else {
            _steering.setVelocity(0f, 0f);
        }

        // Aim with slight lead prediction
        float leadTime = MathUtils.clamp(distToTarget * 0.06f, 0f, 0.35f);
        Vector2 targetVel = target.getLinearVelocity();
        _predictedTarget.set(
                targetPos.x + targetVel.x * leadTime,
                targetPos.y + targetVel.y * leadTime
        );
        _aimDir.set(_predictedTarget).sub(myPos);
        if (!_aimDir.isZero(0.01f)) {
            _aimDir.nor();
            _humanAgent.getBody().setTransform(myPos.x, myPos.y, Box2dSteeringUtils.vectorToAngle(_aimDir));
            _rotationTarget.set(myPos.x + _aimDir.x, myPos.y + _aimDir.y);
            _humanAgent.showTarget(_rotationTarget);
        } else {
            _rotationTarget.setZero();
            _humanAgent.showTarget(_rotationTarget);
        }

        // Charge and throw snowballs when in range with clear line of sight
        updateSnowballAttack(myPos, target, distToTarget, delta);
    }

    private void updateSnowballAttack(Vector2 myPos, HumanAgent target, float distToTarget, float delta) {
        if (_cooldownTimer > 0f) {
            _cooldownTimer -= delta;
            _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
            _isCharging = false;
            return;
        }

        boolean hasLOS = hasLineOfSight(myPos, target);
        if (!_isCharging) {
            if (distToTarget <= THROW_MAX_DIST && hasLOS) {
                _isCharging = true;
                _chargeTimer = 0f;
                // Charge longer when the player is farther away
                float distFactor = MathUtils.clamp(distToTarget / THROW_MAX_DIST, 0f, 1f);
                _targetChargeTime = MathUtils.lerp(MIN_CHARGE_TIME, MAX_CHARGE_TIME, distFactor)
                        * MathUtils.random(0.85f, 1.15f);
            } else {
                _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
                return;
            }
        }

        _chargeTimer += delta;
        _humanAgent.useHand(HumanAgent.Hand.RIGHT, 1f, delta);

        // Release when charged (or if LOS is lost after a brief charge)
        if (_chargeTimer >= _targetChargeTime || (!hasLOS && _chargeTimer >= MIN_CHARGE_TIME * 0.6f)) {
            _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
            _isCharging = false;
            _cooldownTimer = MathUtils.random(MIN_COOLDOWN, MAX_COOLDOWN);
        }
    }

    private boolean computeIncomingProjectileDodge(Vector2 myPos, Vector2 outDodge) {
        outDodge.setZero();
        Array<Projectile> projectiles = ProjectileFactory.getInstance().getProjectiles();
        float bestThreatScore = 0f;

        for (int i = 0; i < projectiles.size; i++) {
            Projectile p = projectiles.get(i);
            if (!p.isAlive()) {
                continue;
            }

            Vector2 vel = p.getLinearVelocity();
            float speed2 = vel.len2();
            if (speed2 < 4f) {
                continue;
            }

            _toNpc.set(myPos).sub(p.getPosition());
            float dist = _toNpc.len();
            if (dist > DODGE_RANGE || dist < 0.05f) {
                continue;
            }

            float invSpeed = 1f / (float) Math.sqrt(speed2);
            _projVelNorm.set(vel.x * invSpeed, vel.y * invSpeed);

            // Projection along velocity vector (must be moving toward the NPC)
            float forwardDist = _toNpc.dot(_projVelNorm);
            if (forwardDist <= 0f) {
                continue;
            }

            // Perpendicular miss distance from NPC center to projectile path
            float perpDist = Math.abs(_toNpc.x * -_projVelNorm.y + _toNpc.y * _projVelNorm.x);
            if (perpDist > DODGE_MISS_THRESHOLD) {
                continue;
            }

            float threatScore = (DODGE_RANGE - dist) + (DODGE_MISS_THRESHOLD - perpDist) * 2f;
            if (threatScore > bestThreatScore) {
                bestThreatScore = threatScore;
                // Choose perpendicular side away from the projectile trajectory
                float signedPerp = _toNpc.x * -_projVelNorm.y + _toNpc.y * _projVelNorm.x;
                float side = signedPerp >= 0f ? 1f : -1f;
                _perp.set(-_projVelNorm.y * side, _projVelNorm.x * side);

                // If that side is blocked by an obstacle, flip to the other side
                if (isFeelerBlocked(myPos, _perp, 1.1f)) {
                    _perp.scl(-1f);
                }
                outDodge.set(_perp);
            }
        }

        return bestThreatScore > 0f;
    }

    private boolean isPlayerAimingAtMe(HumanAgent target, Vector2 myPos, float distToTarget) {
        if (distToTarget > AIM_ALERT_RANGE || distToTarget < 0.05f) {
            return false;
        }
        Box2dSteeringUtils.angleToVector(_playerFacing, target.getBody().getAngle());
        if (_playerFacing.len2() < 0.001f) {
            return false;
        }
        _playerFacing.nor();
        _toNpc.set(myPos).sub(target.getPosition()).nor();
        return _playerFacing.dot(_toNpc) >= AIM_ALERT_DOT;
    }

    private void computeObstacleAvoidance(Vector2 myPos, Vector2 moveDir, Vector2 outAvoid) {
        outAvoid.setZero();
        if (moveDir.len2() < 0.01f) {
            return;
        }

        // Center feeler
        _feelerDir.set(moveDir).nor();
        accumulateFeelerAvoidance(myPos, _feelerDir, FEELER_LENGTH, 1.4f, outAvoid);

        // Left feeler
        _feelerDir.set(moveDir).nor().rotateRad(SIDE_FEELER_ANGLE_RAD);
        accumulateFeelerAvoidance(myPos, _feelerDir, FEELER_LENGTH * 0.85f, 1.0f, outAvoid);

        // Right feeler
        _feelerDir.set(moveDir).nor().rotateRad(-SIDE_FEELER_ANGLE_RAD);
        accumulateFeelerAvoidance(myPos, _feelerDir, FEELER_LENGTH * 0.85f, 1.0f, outAvoid);
    }

    private void accumulateFeelerAvoidance(Vector2 origin, Vector2 dir, float length, float weight, Vector2 outAvoid) {
        _feelerEnd.set(origin.x + dir.x * length, origin.y + dir.y * length);
        _obstacleRayCallback.reset(_humanAgent.getBody());
        MessMap.world.rayCast(_obstacleRayCallback, origin, _feelerEnd);

        if (_obstacleRayCallback.hit) {
            float closeness = 1f - _obstacleRayCallback.closestFraction;
            outAvoid.add(
                    _obstacleRayCallback.hitNormal.x * closeness * weight,
                    _obstacleRayCallback.hitNormal.y * closeness * weight
            );
        }
    }

    private boolean isFeelerBlocked(Vector2 origin, Vector2 dir, float length) {
        _feelerEnd.set(origin.x + dir.x * length, origin.y + dir.y * length);
        _obstacleRayCallback.reset(_humanAgent.getBody());
        MessMap.world.rayCast(_obstacleRayCallback, origin, _feelerEnd);
        return _obstacleRayCallback.hit;
    }

    private boolean hasLineOfSight(Vector2 origin, HumanAgent target) {
        _losCallback.reset(_humanAgent.getBody(), target.getBody());
        MessMap.world.rayCast(_losCallback, origin, target.getPosition());
        return !_losCallback.blocked;
    }

    private void applyMapBoundaryAvoidance(MessMap map, Vector2 pos, Vector2 moveDir) {
        float margin = 1.0f;
        float maxW = map.getPixelWidth() / MessGame.PIXELS_PER_METER;
        float maxH = map.getPixelHeight() / MessGame.PIXELS_PER_METER;
        if (pos.x < margin) {
            moveDir.x += 1f;
        } else if (pos.x > maxW - margin) {
            moveDir.x -= 1f;
        }
        if (pos.y < margin) {
            moveDir.y += 1f;
        } else if (pos.y > maxH - margin) {
            moveDir.y -= 1f;
        }
    }

    private HumanAgent findTargetPlayer(MessMap map) {
        Array<HumanAgent> agents = map.getAgents();
        HumanAgent fallback = null;
        for (int i = 0; i < agents.size; i++) {
            HumanAgent candidate = agents.get(i);
            if (candidate == _humanAgent) {
                continue;
            }
            if (candidate.getController() instanceof KeyboardAgentController) {
                return candidate;
            }
            if (fallback == null && !(candidate.getController() instanceof AIAgentController)) {
                fallback = candidate;
            }
        }
        return fallback;
    }

    @Override
    public void destroy() {
        reset();
    }

    @Override
    public void reset() {
        if (_humanAgent != null) {
            _humanAgent.stopUsingHand(HumanAgent.Hand.RIGHT);
        }
        _isCharging = false;
        _chargeTimer = 0f;
        _cooldownTimer = 0.5f;
        _humanAgent = null;
    }

    private static class ObstacleRayCallback implements RayCastCallback {
        Body ignoreBody;
        boolean hit;
        float closestFraction;
        final Vector2 hitNormal = new Vector2();

        void reset(Body ignoreBody) {
            this.ignoreBody = ignoreBody;
            this.hit = false;
            this.closestFraction = 1f;
            this.hitNormal.setZero();
        }

        @Override
        public float reportRayFixture(Fixture fixture, Vector2 point, Vector2 normal, float fraction) {
            if (fixture.isSensor()) {
                return -1f;
            }
            Body b = fixture.getBody();
            if (b == ignoreBody || !b.isActive()) {
                return -1f;
            }
            Object userData = b.getUserData();
            if (userData instanceof Projectile) {
                return -1f;
            }
            hit = true;
            closestFraction = fraction;
            hitNormal.set(normal);
            return fraction;
        }
    }

    private static class LineOfSightCallback implements RayCastCallback {
        Body selfBody;
        Body targetBody;
        boolean blocked;

        void reset(Body selfBody, Body targetBody) {
            this.selfBody = selfBody;
            this.targetBody = targetBody;
            this.blocked = false;
        }

        @Override
        public float reportRayFixture(Fixture fixture, Vector2 point, Vector2 normal, float fraction) {
            if (fixture.isSensor()) {
                return -1f;
            }
            Body b = fixture.getBody();
            if (b == selfBody || b == targetBody || !b.isActive()) {
                return -1f;
            }
            Object userData = b.getUserData();
            if (userData instanceof Projectile || userData instanceof HumanAgent) {
                return -1f;
            }
            blocked = true;
            return 0f;
        }
    }
}