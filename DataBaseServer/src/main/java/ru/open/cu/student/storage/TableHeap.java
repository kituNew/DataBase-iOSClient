package ru.open.cu.student.storage;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.model.BufferSlot;
import ru.open.cu.student.memory.page.HeapPage;
import ru.open.cu.student.memory.page.Page;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

public class TableHeap {

    private final BufferPoolManager bpm;
    private final PageAllocator allocator;

    public TableHeap(BufferPoolManager bpm, PageAllocator allocator) {
        this.bpm = Objects.requireNonNull(bpm, "bpm");
        this.allocator = Objects.requireNonNull(allocator, "allocator");
    }

    public synchronized TID insert(TableDefinition table, byte[] recordBytes) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(recordBytes, "recordBytes");

        List<Integer> pages = table.getPageIds();
        if (pages.isEmpty()) {
            pages.add(allocator.allocateNewPage());
        }

        for (int i = pages.size() - 1; i >= 0; i--) {
            int pageId = pages.get(i);
            BufferSlot slot = bpm.getPage(pageId);
            HeapPage page = (HeapPage) slot.getPage();
            try {
                page.write(recordBytes);
                bpm.updatePage(pageId, page);
                return new TID(pageId, page.size() - 1);
            } catch (IllegalArgumentException noSpace) {
                // try another page
            }
        }

        int newPageId = allocator.allocateNewPage();
        pages.add(newPageId);
        BufferSlot slot = bpm.getPage(newPageId);
        HeapPage page = (HeapPage) slot.getPage();
        page.write(recordBytes);
        bpm.updatePage(newPageId, page);
        return new TID(newPageId, page.size() - 1);
    }

    public byte[] fetch(TableDefinition table, TID tid) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(tid, "tid");
        if (!table.getPageIds().contains(tid.pageId())) {
            throw new IllegalArgumentException("TID page does not belong to table " + table.getName() + ": " + tid);
        }
        BufferSlot slot = bpm.getPage(tid.pageId());
        Page page = slot.getPage();
        return page.read(tid.slotId());
    }

    public Iterable<TupleRecord> scan(TableDefinition table) {
        Objects.requireNonNull(table, "table");
        return () -> new ScanIterator(bpm, table.getPageIds());
    }

    private static class ScanIterator implements Iterator<TupleRecord> {
        private final BufferPoolManager bpm;
        private final List<Integer> pageIds;

        private int pageIdx = 0;
        private int slotIdx = 0;
        private HeapPage currentPage;

        ScanIterator(BufferPoolManager bpm, List<Integer> pageIds) {
            this.bpm = bpm;
            this.pageIds = pageIds;
        }

        private void advanceToNextAvailable() {
            while (true) {
                if (pageIdx >= pageIds.size()) {
                    currentPage = null;
                    return;
                }
                int pid = pageIds.get(pageIdx);
                BufferSlot slot = bpm.getPage(pid);
                currentPage = (HeapPage) slot.getPage();
                if (slotIdx < currentPage.size()) {
                    return;
                }
                pageIdx++;
                slotIdx = 0;
            }
        }

        @Override
        public boolean hasNext() {
            advanceToNextAvailable();
            return currentPage != null;
        }

        @Override
        public TupleRecord next() {
            if (!hasNext()) throw new NoSuchElementException();
            int pid = pageIds.get(pageIdx);
            byte[] bytes = currentPage.read(slotIdx);
            TID tid = new TID(pid, slotIdx);
            slotIdx++;
            return new TupleRecord(tid, bytes);
        }
    }
}
