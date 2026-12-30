package com.rebelo.messgame.ai.ecs;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.rebelo.messgame.controllers.AIAgentController;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.BehaviorTreeComponent;
import com.rebelo.messgame.ecs.components.Mappers;

/**
 * Calm patrol / standby state while no threat or urgent need is active.
 */
public class PatrolIdleTask extends LeafTask<Entity> {
    @Override
    public Status execute() {
        Entity entity = getObject();
        BehaviorTreeComponent btc = Mappers.behaviorTree.get(entity);
        if (btc != null) btc.activeState = "PATROL";

        AgentComponent ac = Mappers.agent.get(entity);
        if (ac != null && ac.agent != null && ac.agent.getController() instanceof AIAgentController) {
            ((AIAgentController) ac.agent.getController()).setCombatEnabled(false);
        }
        return Status.RUNNING;
    }

    @Override
    protected Task<Entity> copyTo(Task<Entity> task) {
        return task;
    }
}
