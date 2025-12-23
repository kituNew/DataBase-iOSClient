package ru.open.cu.student.storage;

import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.page.HeapPage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import static ru.open.cu.student.memory.page.HeapPage.PAGE_SIZE;

/**
 * Allocates new HeapPages in the shared heap file.
 */
public class PageAllocator {
    private final Path heapFile;
    private final PageFileManager pfm;
    private final AtomicInteger nextPageId;

    public PageAllocator(Path heapFile, PageFileManager pfm) {
        this.heapFile = Objects.requireNonNull(heapFile, "heapFile");
        this.pfm = Objects.requireNonNull(pfm, "pfm");
        this.nextPageId = new AtomicInteger(initNextPageId());
    }

    private int initNextPageId() {
        try {
            if (!Files.exists(heapFile)) {
                Path parent = heapFile.getParent();
                if (parent != null) Files.createDirectories(parent);
                Files.createFile(heapFile);
                return 0;
            }
            long size = Files.size(heapFile);
            if (size == 0) return 0;
            return (int) (size / PAGE_SIZE);
        } catch (IOException e) {
            throw new RuntimeException("Failed to init page allocator", e);
        }
    }

    public synchronized int allocateNewPage() {
        int pageId = nextPageId.getAndIncrement();
        // write empty initialized page to disk so it becomes readable later
        pfm.write(new HeapPage(pageId), heapFile);
        return pageId;
    }
}
