package com.rebelo.messgame.ecs.components;

import com.badlogic.ashley.core.Component;

/**
 * Represents a firm/business/institution (workshop, hospital, monastery, police station)
 * that requires physically present workers to produce goods or services.
 * Headless-safe.
 */
public class FirmComponent implements Component {
    public String name = "Unnamed Firm";
    public String sector = "service"; // production, assembly, service
    public float treasury = 1000f;
    public float baseWagePerHour = 15f;
    public int requiredWorkers = 1;
    public int presentWorkers = 0;
    public float currentOutputRate = 0f;

    public FirmComponent() {}

    public FirmComponent(String name, String sector, int requiredWorkers) {
        this.name = name;
        this.sector = sector;
        this.requiredWorkers = requiredWorkers;
    }
}
