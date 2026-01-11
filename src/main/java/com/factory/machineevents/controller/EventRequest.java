package com.factory.machineevents.controller;

import java.time.Instant;

public class EventRequest {

    public String eventId;
    public String machineId;
    public Instant eventTime;
    public long durationMs;
    public int defectCount;
}
