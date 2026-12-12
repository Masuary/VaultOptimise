package com.dog.vaultoptimise.ai;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcludedEntityTypesTest {

    @Test
    void cachesPerKeyAndRefreshesOnConfigChangeOrClear() {
        ExcludedEntityTypes.LookupCache<String> cache = new ExcludedEntityTypes.LookupCache<>();
        List<String> firstConfig = List.of("taterzens:npc");
        List<String> secondConfig = List.of("taterzens:npc", "the_vault:fighter");
        AtomicInteger resolves = new AtomicInteger();

        Optional<String> first = cache.matchingEntry("the_vault:fighter", firstConfig, (exclusions, id) -> {
            resolves.incrementAndGet();
            return exclusions.matchingEntry(id, tag -> false);
        });
        Optional<String> cached = cache.matchingEntry("the_vault:fighter", firstConfig, (exclusions, id) -> {
            resolves.incrementAndGet();
            return exclusions.matchingEntry(id, tag -> false);
        });

        assertEquals(Optional.empty(), first);
        assertEquals(Optional.empty(), cached);
        assertEquals(1, resolves.get());

        cache.clear();
        cache.matchingEntry("the_vault:fighter", firstConfig, (exclusions, id) -> {
            resolves.incrementAndGet();
            return exclusions.matchingEntry(id, tag -> false);
        });
        assertEquals(2, resolves.get());

        Optional<String> updated = cache.matchingEntry("the_vault:fighter", secondConfig, (exclusions, id) -> {
            resolves.incrementAndGet();
            return exclusions.matchingEntry(id, tag -> false);
        });
        assertEquals(Optional.of("the_vault:fighter"), updated);
        assertEquals(3, resolves.get());
    }

    @Test
    void handlesConcurrentVaultWorkerLookupsConfigReloadsAndClearsWithoutException() throws Exception {
        ExcludedEntityTypes.LookupCache<String> cache = new ExcludedEntityTypes.LookupCache<>();
        List<String> configA = List.of("taterzens:npc", "yungscavebiomes:sand_snapper");
        List<String> configB = List.of("taterzens:npc", "yungscavebiomes:sand_snapper", "#forge:bosses");
        AtomicReference<List<String>> activeConfig = new AtomicReference<>(configA);

        int workerCount = 8;
        int iterationsPerWorker = 4_000;
        List<String> entityIds = new ArrayList<>();
        entityIds.add("taterzens:npc");
        entityIds.add("yungscavebiomes:sand_snapper");
        for (int i = 0; i < 64; i++) {
            entityIds.add("the_vault:mob_" + i);
        }

        ExecutorService pool = Executors.newFixedThreadPool(workerCount);
        CountDownLatch ready = new CountDownLatch(workerCount);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int worker = 0; worker < workerCount; worker++) {
                final int workerIndex = worker;
                Callable<Void> task = () -> {
                    ready.countDown();
                    assertTrue(start.await(5, TimeUnit.SECONDS));
                    for (int i = 0; i < iterationsPerWorker; i++) {
                        if (workerIndex == 0 && i % 200 == 0) {
                            activeConfig.set((i / 200) % 2 == 0 ? configB : configA);
                        }
                        if (workerIndex == 1 && i % 250 == 0) {
                            cache.clear();
                        }
                        String id = entityIds.get((i + workerIndex * 7) % entityIds.size());
                        Optional<String> match = cache.matchingEntry(id, activeConfig.get(),
                                (exclusions, key) -> exclusions.matchingEntry(key, tag -> false));
                        if (id.equals("taterzens:npc") || id.equals("yungscavebiomes:sand_snapper")) {
                            assertEquals(Optional.of(id), match);
                        } else {
                            assertEquals(Optional.empty(), match);
                        }
                    }
                    return null;
                };
                futures.add(pool.submit(task));
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            for (Future<Void> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
