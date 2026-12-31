package com.ironman;

public enum SuitType {
    MARK_85("mark_85", "Mark 85", 1000, 1.0, true, false),
    MARK_86("mark_86", "Mark 86 (Gantry)", 900, 0.9, false, false),
    MARK_3("mark_3", "Mark 3", 700, 0.85, false, false),
    MARK_15("mark_15", "Mark 15 (Stealth)", 650, 1.15, false, false),
    HULKBUSTER("hulkbuster", "Hulkbuster", 1800, 0.5, false, true);

    public final String id;
    public final String displayName;
    public final int maxPower;
    public final double flightSpeedMultiplier;
    public final boolean nanotechInstant;
    public final boolean rideableMech;

    SuitType(
        String id,
        String displayName,
        int maxPower,
        double flightSpeedMultiplier,
        boolean nanotechInstant,
        boolean rideableMech
    ) {
        this.id = id;
        this.displayName = displayName;
        this.maxPower = maxPower;
        this.flightSpeedMultiplier = flightSpeedMultiplier;
        this.nanotechInstant = nanotechInstant;
        this.rideableMech = rideableMech;
    }
}
