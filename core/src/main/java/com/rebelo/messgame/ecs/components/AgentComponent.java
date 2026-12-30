package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;
import com.rebelo.messgame.entities.HumanAgent;

/**
 * Marks an entity as an autonomous/playable agent.
 * Carries a bridge reference to HumanAgent during incremental migration.
 */
public class AgentComponent implements Component {
    public String role = "civilian";
    public int slotIndex = -1;
    public HumanAgent agent;

    public AgentComponent() {}

    public AgentComponent(String role, int slotIndex, HumanAgent agent) {
        this.role = role;
        this.slotIndex = slotIndex;
        this.agent = agent;
    }
}
