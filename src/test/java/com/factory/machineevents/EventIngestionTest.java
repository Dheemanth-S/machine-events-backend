package com.factory.machineevents;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.factory.machineevents.controller.StatsResponse;
import com.factory.machineevents.model.Event;
import com.factory.machineevents.repository.EventRepository;
import com.factory.machineevents.service.EventIngestionService;

@SpringBootTest
@Transactional
class EventIngestionTest {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventIngestionService ingestionService;

    @BeforeEach
    void cleanDb() {
        eventRepository.deleteAll();
    }

    @Test
    void startInclusive_endExclusive_shouldWorkCorrectly() {
        // Fixed reference time (no Instant.now() reuse bugs)
        Instant base = Instant.parse("2026-01-01T10:00:00Z");

        Instant start = base;
        Instant end = base.plus(Duration.ofMinutes(10));

        // Event exactly at END (must be excluded)
        Event eventAtEnd = new Event();
        eventAtEnd.setEventId("E-END");
        eventAtEnd.setMachineId("M-1");
        eventAtEnd.setEventTime(end); // exactly equal to end
        eventAtEnd.setDurationMs(1000);
        eventAtEnd.setDefectCount(1);
        eventAtEnd.setPayloadHash("hash-end");
        eventAtEnd.setReceivedTime(base.minusSeconds(1));

        ingestionService.ingest(eventAtEnd);

        StatsResponse stats =
                ingestionService.computeStats("M-1", start, end);

        assertEquals(0, stats.eventsCount);
        assertEquals(0, stats.defectsCount);
    }

    @Test
    void startInclusive_shouldIncludeEventAtStart() {
        Instant base = Instant.parse("2026-01-01T10:00:00Z");

        Instant start = base;
        Instant end = base.plus(Duration.ofMinutes(10));

        // Event exactly at START (must be included)
        Event eventAtStart = new Event();
        eventAtStart.setEventId("E-START");
        eventAtStart.setMachineId("M-1");
        eventAtStart.setEventTime(start);
        eventAtStart.setDurationMs(1000);
        eventAtStart.setDefectCount(2);
        eventAtStart.setPayloadHash("hash-start");
        eventAtStart.setReceivedTime(base.minusSeconds(1));

        ingestionService.ingest(eventAtStart);

        StatsResponse stats =
                ingestionService.computeStats("M-1", start, end);

        assertEquals(1, stats.eventsCount);
        assertEquals(2, stats.defectsCount);
    }

    @Test
    void defectCountMinusOne_shouldBeIgnoredInAggregation() {
        Instant base = Instant.parse("2026-01-01T10:00:00Z");

        Event event = new Event();
        event.setEventId("E-NEG");
        event.setMachineId("M-1");
        event.setEventTime(base);
        event.setDurationMs(1000);
        event.setDefectCount(-1);
        event.setPayloadHash("hash-neg");
        event.setReceivedTime(base.minusSeconds(1));

        ingestionService.ingest(event);

        StatsResponse stats =
                ingestionService.computeStats(
                        "M-1",
                        base.minusSeconds(10),
                        base.plusSeconds(10)
                );

        assertEquals(1, stats.eventsCount);
        assertEquals(0, stats.defectsCount);
    }

    @Test
    void multipleEvents_shouldAggregateCorrectly() {
        Instant base = Instant.parse("2026-01-01T10:00:00Z");

        Event e1 = new Event();
        e1.setEventId("E1");
        e1.setMachineId("M-1");
        e1.setEventTime(base.plusSeconds(1));
        e1.setDurationMs(1000);
        e1.setDefectCount(2);
        e1.setPayloadHash("h1");
        e1.setReceivedTime(base.minusSeconds(1));

        Event e2 = new Event();
        e2.setEventId("E2");
        e2.setMachineId("M-1");
        e2.setEventTime(base.plusSeconds(2));
        e2.setDurationMs(1000);
        e2.setDefectCount(3);
        e2.setPayloadHash("h2");
        e2.setReceivedTime(base.minusSeconds(1));

        ingestionService.ingest(e1);
        ingestionService.ingest(e2);

        StatsResponse stats =
                ingestionService.computeStats(
                        "M-1",
                        base,
                        base.plusSeconds(10)
                );

        assertEquals(2, stats.eventsCount);
        assertEquals(5, stats.defectsCount);
    }
}
