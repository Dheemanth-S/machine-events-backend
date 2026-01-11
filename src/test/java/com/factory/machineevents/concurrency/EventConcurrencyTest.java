package com.factory.machineevents.concurrency;

import com.factory.machineevents.model.Event;
import com.factory.machineevents.repository.EventRepository;
import com.factory.machineevents.service.EventIngestionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class EventConcurrencyTest {

    @Autowired
    private EventIngestionService ingestionService;

    @Autowired
    private EventRepository eventRepository;

    @Test
    void concurrentIngestion_sameEventId_shouldNotDuplicate() throws InterruptedException {

        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    Event event = new Event();
                    event.setEventId("E-CONCURRENT");
                    event.setMachineId("M-001");
                    event.setEventTime(Instant.now().minusSeconds(60));
                    event.setReceivedTime(Instant.now());
                    event.setDurationMs(1000);
                    event.setDefectCount(1);
                    event.setPayloadHash("same-payload");

                    ingestionService.ingest(event);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(1, eventRepository.findAll().size());
    }
}
