package ru.open.cu.student.memory.io.impl;

import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.io.DirtyPageWriter;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Background flush + checkpoint (best-effort).
 * Not strictly required for correctness in this educational project,
 * but demonstrates dirty-page flushing without explicit calls from executors.
 */
public class ScheduledDirtyPageWriter implements DirtyPageWriter {

    private final BufferPoolManager bpm;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public ScheduledDirtyPageWriter(BufferPoolManager bpm) {
        this.bpm = Objects.requireNonNull(bpm, "bpm");
    }

    @Override
    public void startBackgroundWriter() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                for (var slot : bpm.getDirtyPages()) {
                    bpm.flushPage(slot.getPageId());
                }
            } catch (Throwable t) {
                // swallow: background task must never kill server
                t.printStackTrace();
            }
        }, 2, 2, TimeUnit.SECONDS);
    }

    @Override
    public void startCheckPointer() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                bpm.flushAllPages();
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }, 10, 10, TimeUnit.SECONDS);
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
