package com.factory.machineevents.controller;

import java.time.Instant;

public class StatsResponse {

    public String machineId;
    public Instant start;
    public Instant end;

    public long eventsCount;
    public long defectsCount;
    public double avgDefectRate;
    public String status;
}
