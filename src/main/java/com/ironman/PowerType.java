package com.ironman;

public enum PowerType {
    REPULSOR("Repulsor Blast", 8),
    UNIBEAM("Plasma Uni-Beam", 20),
    MISSILES("Shoulder Missiles", 25),
    FLIGHT_BOOST("Flight Boost", 10),
    SHIELD("Energy Shield", 15);

    private final String label;
    private final int energyCost;

    PowerType(String label, int energyCost) {
        this.label = label;
        this.energyCost = energyCost;
    }

    public String getLabel() {
        return label;
    }

    public int getEnergyCost() {
        return energyCost;
    }
}
