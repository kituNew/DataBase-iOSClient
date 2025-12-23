package ru.open.cu.student.tests.stages;

import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.buffer.DefaultBufferPoolManager;
import ru.open.cu.student.memory.manager.HeapPageFileManager;
import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.model.BufferSlot;
import ru.open.cu.student.memory.page.HeapPage;
import ru.open.cu.student.memory.replacer.impl.LruReplacer;
import ru.open.cu.student.storage.PageAllocator;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class BufferPoolStageTest {

    @Test("evicts dirty pages and flushes them to disk")
    public void testDirtyEvictionFlush() throws Exception {
        Path dir = Files.createTempDirectory("dbms-bpm-");
        Path heapFile = dir.resolve("heap.db");
        PageFileManager pfm = new HeapPageFileManager();
        PageAllocator alloc = new PageAllocator(heapFile, pfm);

        int p0 = alloc.allocateNewPage();
        int p1 = alloc.allocateNewPage();

        BufferPoolManager bpm = new DefaultBufferPoolManager(1, pfm, new LruReplacer(), heapFile);

        // Load page0, modify it, mark dirty
        BufferSlot s0 = bpm.getPage(p0);
        HeapPage page0 = (HeapPage) s0.getPage();
        page0.write("rec0".getBytes(StandardCharsets.UTF_8));
        bpm.updatePage(p0, page0);

        // Load page1 -> capacity 1 forces eviction of page0. It was dirty, so should flush to disk.
        bpm.getPage(p1);

        // Verify persisted content by reading page0 directly from disk
        HeapPage disk0 = (HeapPage) pfm.read(p0, heapFile);
        Assertions.assertEquals("rec0", new String(disk0.read(0), StandardCharsets.UTF_8));
    }
}
