package com.exam.analytics_service;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@CrossOrigin
public class Analytics {
    public record Stats(long count, double total) {}

    private final TreeMap<Long, Stats> windows = new TreeMap<>();
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public synchronized void push(long windowStart, Stats s) {
        windows.put(windowStart, s);
        while (windows.size() > 12) windows.pollFirstEntry();
        var row = Map.of("windowStart", windowStart, "count", s.count(), "total", s.total());
        emitters.removeIf(e -> { try { e.send(row); return false; } catch (Exception x) { return true; } });
    }

    public synchronized Map<Long, Stats> windows() { return new TreeMap<>(windows); }

    @GetMapping("/analytics/windows")
    public Map<Long, Stats> latest() { return windows(); }

    @GetMapping(value = "/analytics/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() { var e = new SseEmitter(0L); emitters.add(e); return e; }
}