package com.rebelo.messgame.ai.ecs;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.rebelo.messgame.controllers.AIAgentController;
import com.rebelo.messgame.ecs.components.AgentComponent;
import com.rebelo.messgame.ecs.components.BehaviorTreeComponent;
import com.rebelo.messgame.ecs.components.Mappers;

/**
 * Engages the NPC's snowball chase, strafe, dodge, and throw combat behavior.
 */
public class SnowballSkirmishTask extends LeafTask<Entity> {
    @Override
    public Status execute() {
        Entity entity = getObject();
        BehaviorTreeComponent btc = Mappers.behaviorTree.get(entity);
        if (btc != null) btc.activeState = "COMBAT";

        AgentComponent ac = Mappers.agent.get(entity);
        if (ac != null && ac.agent != null && ac.agent.getController() instanceof AIAgentController) {
            ((AIAgentController) ac.agent.getController()).setCombatEnabled(true);
        }
        return Status.RUNNING;
    }

    @Override
    protected Task<Entity> copyTo(Task<Entity> task) {
        return task;
    }
}
