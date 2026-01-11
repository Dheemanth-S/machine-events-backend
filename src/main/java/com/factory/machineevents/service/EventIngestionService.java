package com.factory.machineevents.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.factory.machineevents.controller.StatsResponse;
import com.factory.machineevents.controller.TopDefectLineResponse;
import com.factory.machineevents.model.Event;
import com.factory.machineevents.repository.EventRepository;


@Service
public class EventIngestionService {

    private static final long MAX_DURATION_MS = Duration.ofHours(6).toMillis();

    private final EventRepository eventRepository;

    public EventIngestionService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional
    public IngestResult ingest(Event incomingEvent) {

        validate(incomingEvent);

        var existingOpt = eventRepository.findByEventId(incomingEvent.getEventId());

        if (existingOpt.isEmpty()) {
            eventRepository.save(incomingEvent);
            return IngestResult.accepted();
        }

        Event existing = existingOpt.get();

        if (Objects.equals(existing.getPayloadHash(), incomingEvent.getPayloadHash())) {
            return IngestResult.deduped();
        }

        if (incomingEvent.getReceivedTime().isAfter(existing.getReceivedTime())) {
            existing.setMachineId(incomingEvent.getMachineId());
            existing.setEventTime(incomingEvent.getEventTime());
            existing.setReceivedTime(incomingEvent.getReceivedTime());
            existing.setDurationMs(incomingEvent.getDurationMs());
            existing.setDefectCount(incomingEvent.getDefectCount());
            existing.setPayloadHash(incomingEvent.getPayloadHash());

            eventRepository.save(existing);
            return IngestResult.updated();
        }

        return IngestResult.ignored();
    }

    private void validate(Event event) {
        if (event.getDurationMs() < 0 || event.getDurationMs() > MAX_DURATION_MS) {
            throw new ValidationException("INVALID_DURATION");
        }

        if (event.getEventTime().isAfter(Instant.now().plus(Duration.ofMinutes(15)))) {
            throw new ValidationException("EVENT_TIME_IN_FUTURE");
        }
    }

    // ===================== STATS LOGIC =====================

    public StatsResponse computeStats(
            String machineId,
            Instant start,
            Instant end
    ) {
        List<Event> events =
                eventRepository.findByMachineIdAndEventTimeGreaterThanEqualAndEventTimeLessThan(
                        machineId, start, end
                );

        long eventsCount = events.size();

        long defectsCount = events.stream()
                .filter(e -> e.getDefectCount() >= 0)
                .mapToLong(Event::getDefectCount)
                .sum();

        double windowHours =
                (end.toEpochMilli() - start.toEpochMilli()) / 3600000.0;

        double avgDefectRate =
                windowHours > 0 ? defectsCount / windowHours : 0.0;

        StatsResponse response = new StatsResponse();
        response.machineId = machineId;
        response.start = start;
        response.end = end;
        response.eventsCount = eventsCount;
        response.defectsCount = defectsCount;
        response.avgDefectRate = avgDefectRate;
        response.status = avgDefectRate < 2.0 ? "Healthy" : "Warning";

        return response;
    }

    public List<TopDefectLineResponse> getTopDefectLines(
        Instant from,
        Instant to,
        int limit
) {
    return eventRepository.findTopDefectLines(from, to)
            .stream()
            .limit(limit)
            .map(row -> {
                String lineId = (String) row[0];
                long totalDefects = (long) row[1];
                long eventCount = (long) row[2];

                double percent =
                        eventCount == 0 ? 0.0 :
                                BigDecimal.valueOf((totalDefects * 100.0) / eventCount)
                                        .setScale(2, RoundingMode.HALF_UP)
                                        .doubleValue();

                TopDefectLineResponse resp = new TopDefectLineResponse();
                resp.lineId = lineId;
                resp.totalDefects = totalDefects;
                resp.eventCount = eventCount;
                resp.defectsPercent = percent;
                return resp;
            })
            .collect(Collectors.toList());
}

}


