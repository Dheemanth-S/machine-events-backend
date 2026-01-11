package com.factory.machineevents.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.factory.machineevents.model.Event;
import com.factory.machineevents.service.EventIngestionService;
import com.factory.machineevents.service.IngestResult;
import com.factory.machineevents.service.ValidationException;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/events")
public class EventController {

    private final EventIngestionService ingestionService;
    private final ObjectMapper objectMapper;

    public EventController(EventIngestionService ingestionService, ObjectMapper objectMapper) {
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
    }

    // ===================== BATCH INGEST =====================

    @PostMapping("/batch")
    public BatchIngestResponse ingestBatch(@RequestBody List<EventRequest> requests) {

        BatchIngestResponse response = new BatchIngestResponse();

        for (EventRequest req : requests) {
            try {
                Event event = toEvent(req);
                IngestResult result = ingestionService.ingest(event);

                switch (result.getStatus()) {
                    case ACCEPTED -> response.accepted++;
                    case DEDUPED -> response.deduped++;
                    case UPDATED -> response.updated++;
                    case IGNORED -> { }
                }

            } catch (ValidationException ve) {
                response.rejected++;
                response.rejections.add(
                        new BatchIngestResponse.Rejection(req.eventId, ve.getMessage())
                );
            }
        }

        return response;
    }

    // ===================== STATS =====================

    @GetMapping("/stats")
    public StatsResponse stats(
            @RequestParam String machineId,
            @RequestParam Instant start,
            @RequestParam Instant end
    ) {
        return ingestionService.computeStats(machineId, start, end);
    }

    // ===================== HELPERS =====================

    private Event toEvent(EventRequest req) {
        Event event = new Event();
        event.setEventId(req.eventId);
        event.setMachineId(req.machineId);
        event.setEventTime(req.eventTime);
        event.setDurationMs(req.durationMs);
        event.setDefectCount(req.defectCount);

        event.setReceivedTime(Instant.now());
        event.setPayloadHash(hashPayload(req));

        return event;
    }

    private String hashPayload(EventRequest req) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(req);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(json);
            return new String(hash, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("HASHING_FAILED", e);
        }
    }

    @GetMapping("/stats/top-defect-lines")
    public List<TopDefectLineResponse> topDefectLines(
        @RequestParam String factoryId, // accepted but not used
        @RequestParam Instant from,
        @RequestParam Instant to,
        @RequestParam(defaultValue = "10") int limit
    ) {
       return ingestionService.getTopDefectLines(from, to, limit);
    }
}
