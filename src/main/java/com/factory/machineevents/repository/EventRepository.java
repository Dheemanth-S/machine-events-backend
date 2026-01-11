package com.factory.machineevents.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.factory.machineevents.model.Event;

public interface EventRepository extends JpaRepository<Event, Long> {

    Optional<Event> findByEventId(String eventId);

    List<Event> findByMachineIdAndEventTimeGreaterThanEqualAndEventTimeLessThan(
            String machineId,
            Instant start,
            Instant end
    );

    @Query("""
        SELECT 
            e.machineId as lineId,
            SUM(CASE WHEN e.defectCount >= 0 THEN e.defectCount ELSE 0 END) as totalDefects,
            COUNT(e) as eventCount
        FROM Event e
        WHERE e.eventTime >= :from
          AND e.eventTime < :to
        GROUP BY e.machineId
        ORDER BY totalDefects DESC
    """)
    List<Object[]> findTopDefectLines(Instant from, Instant to);
}
