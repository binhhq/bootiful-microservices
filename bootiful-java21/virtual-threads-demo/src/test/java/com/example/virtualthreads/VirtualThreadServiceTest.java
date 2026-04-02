package com.example.virtualthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class VirtualThreadServiceTest {

    private final VirtualThreadService service = new VirtualThreadService();

    @Test
    void singleVirtualThread_isVirtual() throws InterruptedException {
        var info = service.runSingleVirtualThread();

        assertThat(info.virtual()).isTrue();
        assertThat(info.name()).isEqualTo("my-virtual-thread");
        assertThat(info.id()).isPositive();
    }

    @Test
    @Timeout(10)
    void manyVirtualThreads_completesQuickly() throws InterruptedException {
        var result = service.runManyVirtualThreads(200);

        assertThat(result.type()).isEqualTo("virtual");
        assertThat(result.tasks()).isEqualTo(200);
        assertThat(result.durationMs()).isLessThan(5000L);
    }

    @Test
    @Timeout(30)
    void benchmark_virtualFasterThanPlatform() throws InterruptedException {
        int taskCount = 300;
        var virtual = service.runManyVirtualThreads(taskCount);
        var platform = service.runManyPlatformThreads(taskCount);

        // Virtual threads should complete faster due to less context switching overhead
        // with I/O-bound tasks (capped platform pool vs unlimited virtual threads)
        assertThat(virtual.durationMs()).isLessThanOrEqualTo(platform.durationMs());
    }

    @Test
    void concurrentTasks_allProcessed() throws InterruptedException {
        List<String> tasks = List.of("task-A", "task-B", "task-C", "task-D", "task-E");
        var results = service.fetchConcurrently(tasks);

        assertThat(results).hasSize(5);
        results.forEach(r -> assertThat(r).contains("virtual=true"));
    }

    @Test
    void virtualThread_createdViaOfVirtual() throws InterruptedException {
        AtomicInteger count = new AtomicInteger();

        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new java.util.ArrayList<>();
            for (int i = 0; i < 100; i++) {
                futures.add(exec.submit(() -> {
                    assertThat(Thread.currentThread().isVirtual()).isTrue();
                    count.incrementAndGet();
                }));
            }
            for (Future<?> f : futures) {
                try { f.get(); } catch (ExecutionException ignored) {}
            }
        }

        assertThat(count.get()).isEqualTo(100);
    }

    @Test
    void virtualThread_canRunMillionsWithoutOOM() throws InterruptedException {
        int totalThreads = 10_000;
        CountDownLatch latch = new CountDownLatch(totalThreads);

        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < totalThreads; i++) {
                exec.submit(() -> {
                    latch.countDown();
                    return null;
                });
            }
        }

        boolean completed = latch.await(10, TimeUnit.SECONDS);
        assertThat(completed).isTrue();
    }

    @Test
    void threadOfVirtual_nameAndDaemon() {
        Thread vt = Thread.ofVirtual().name("demo-vt").unstarted(() -> {});

        assertThat(vt.isVirtual()).isTrue();
        assertThat(vt.getName()).isEqualTo("demo-vt");
        assertThat(vt.isDaemon()).isTrue(); // virtual threads are always daemon threads
    }

    @Test
    void virtualThread_supportsThreadLocal() throws InterruptedException {
        ThreadLocal<String> threadLocal = new ThreadLocal<>();
        CompletableFuture<String> result = new CompletableFuture<>();

        Thread.ofVirtual().start(() -> {
            threadLocal.set("virtual-value");
            result.complete(threadLocal.get());
        });

        assertThat(result.join()).isEqualTo("virtual-value");
    }
}
