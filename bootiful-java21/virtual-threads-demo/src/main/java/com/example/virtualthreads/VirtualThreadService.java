package com.example.virtualthreads;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

@Service
public class VirtualThreadService {

    private static final Logger log = LoggerFactory.getLogger(VirtualThreadService.class);

    /**
     * Demo 1: Create and run a single virtual thread
     */
    public ThreadInfo runSingleVirtualThread() throws InterruptedException {
        Thread vt = Thread.ofVirtual()
                .name("my-virtual-thread")
                .start(() -> {
                    log.info("Running in virtual thread: {}", Thread.currentThread());
                    simulateWork(100);
                });

        vt.join();
        return new ThreadInfo(vt.getName(), vt.isVirtual(), vt.threadId());
    }

    /**
     * Demo 2: Run many virtual threads concurrently using newVirtualThreadPerTaskExecutor
     */
    public BenchmarkResult runManyVirtualThreads(int threadCount) throws InterruptedException {
        long start = System.currentTimeMillis();
        List<Future<?>> futures = new ArrayList<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < threadCount; i++) {
                final int taskId = i;
                futures.add(executor.submit(() -> {
                    simulateWork(50); // simulate I/O
                    return taskId;
                }));
            }
        }

        long duration = System.currentTimeMillis() - start;
        return new BenchmarkResult("virtual", threadCount, duration);
    }

    /**
     * Demo 3: Run same workload with platform threads (fixed pool)
     */
    public BenchmarkResult runManyPlatformThreads(int threadCount) throws InterruptedException {
        long start = System.currentTimeMillis();
        int poolSize = Math.min(threadCount, 200); // cap platform threads

        try (ExecutorService executor = Executors.newFixedThreadPool(poolSize)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                final int taskId = i;
                futures.add(executor.submit(() -> {
                    simulateWork(50);
                    return taskId;
                }));
            }
            for (Future<?> f : futures) {
                try { f.get(); } catch (ExecutionException e) { /* ignore */ }
            }
        }

        long duration = System.currentTimeMillis() - start;
        return new BenchmarkResult("platform", threadCount, duration);
    }

    /**
     * Demo 4: Structured Concurrency - fetch multiple results concurrently
     */
    public List<String> fetchConcurrently(List<String> tasks) throws InterruptedException {
        List<String> results = new CopyOnWriteArrayList<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<String>> futures = tasks.stream()
                    .map(task -> executor.submit(() -> processTask(task)))
                    .toList();

            for (Future<String> future : futures) {
                try {
                    results.add(future.get());
                } catch (ExecutionException e) {
                    results.add("ERROR: " + e.getCause().getMessage());
                }
            }
        }

        return results;
    }

    /**
     * Demo 5: Thread info inspection
     */
    public ThreadInfo currentThreadInfo() {
        Thread t = Thread.currentThread();
        return new ThreadInfo(t.getName(), t.isVirtual(), t.threadId());
    }

    private void simulateWork(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String processTask(String task) {
        simulateWork(30);
        return "Result[" + task + "] on " + Thread.currentThread().getName()
               + " (virtual=" + Thread.currentThread().isVirtual() + ")";
    }

    public record ThreadInfo(String name, boolean virtual, long id) {}

    public record BenchmarkResult(String type, int tasks, long durationMs) {}
}
