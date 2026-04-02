package com.example.virtualthreads;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/virtual-threads")
public class VirtualThreadController {

    private final VirtualThreadService service;

    public VirtualThreadController(VirtualThreadService service) {
        this.service = service;
    }

    /**
     * GET /api/virtual-threads/info
     * Shows info about the thread handling this request.
     * With spring.threads.virtual.enabled=true this should be a virtual thread.
     */
    @GetMapping("/info")
    public VirtualThreadService.ThreadInfo threadInfo() {
        return service.currentThreadInfo();
    }

    /**
     * GET /api/virtual-threads/single
     * Creates and runs one virtual thread.
     */
    @GetMapping("/single")
    public VirtualThreadService.ThreadInfo singleThread() throws InterruptedException {
        return service.runSingleVirtualThread();
    }

    /**
     * GET /api/virtual-threads/benchmark?count=1000
     * Runs benchmark comparing virtual vs platform threads.
     */
    @GetMapping("/benchmark")
    public Map<String, Object> benchmark(@RequestParam(defaultValue = "500") int count)
            throws InterruptedException {
        var virtual = service.runManyVirtualThreads(count);
        var platform = service.runManyPlatformThreads(count);

        return Map.of(
                "taskCount", count,
                "virtualThreads", Map.of("durationMs", virtual.durationMs()),
                "platformThreads", Map.of("durationMs", platform.durationMs()),
                "speedupFactor", String.format("%.2fx",
                        (double) platform.durationMs() / virtual.durationMs())
        );
    }

    /**
     * POST /api/virtual-threads/concurrent
     * Processes a list of tasks concurrently on virtual threads.
     */
    @PostMapping("/concurrent")
    public List<String> concurrent(@RequestBody List<String> tasks) throws InterruptedException {
        return service.fetchConcurrently(tasks);
    }
}
