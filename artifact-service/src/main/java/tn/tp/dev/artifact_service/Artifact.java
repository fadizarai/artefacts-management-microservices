package tn.tp.dev.artifact_service;

import java.util.*;

public class Artifact {
    public record Version(int number, String content, String creator) {}

    public final String id = UUID.randomUUID().toString();
    public String name;
    public String type;
    public String description;
    public final String createdAt = java.time.LocalDate.now().toString();
    public String owner;
    public Map<String, String> characteristics;
    public State state = State.BROUILLON;
    public final List<Version> versions = new ArrayList<>();
    public final List<String> requests = new ArrayList<>();
}
