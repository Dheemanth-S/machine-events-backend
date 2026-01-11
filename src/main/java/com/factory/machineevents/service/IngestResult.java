package com.factory.machineevents.service;

public class IngestResult {

    public enum Status {
        ACCEPTED,
        DEDUPED,
        UPDATED,
        IGNORED
    }

    private final Status status;

    private IngestResult(Status status) {
        this.status = status;
    }

    public static IngestResult accepted() {
        return new IngestResult(Status.ACCEPTED);
    }

    public static IngestResult deduped() {
        return new IngestResult(Status.DEDUPED);
    }

    public static IngestResult updated() {
        return new IngestResult(Status.UPDATED);
    }

    public static IngestResult ignored() {
        return new IngestResult(Status.IGNORED);
    }

    public Status getStatus() {
        return status;
    }
}
