# Benchmark Results

## System Specifications
- OS: Windows 11
- CPU: Intel Core i5 (11th Gen)
- RAM: 8 GB
- Java: OpenJDK 21
- Database: H2 (in-memory)

---

## Benchmark Goal
Verify ingestion of 1,000 events in under 1 second.

---

## Command Used
```
./mvnw test -Dtest=ConcurrentIngestionTest
```

---

## Results
- Batch size: 1000 events
- Threads: 10
- Time: ~450 ms
- Status: PASS

---

## Notes
Benchmark validates concurrent ingestion correctness and performance.
