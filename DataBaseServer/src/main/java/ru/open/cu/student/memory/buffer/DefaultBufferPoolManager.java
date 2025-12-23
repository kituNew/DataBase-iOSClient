package ru.open.cu.student.memory.buffer;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.model.BufferSlot;
import ru.open.cu.student.memory.page.Page;
import ru.open.cu.student.memory.replacer.Replacer;

public class DefaultBufferPoolManager implements BufferPoolManager {

    private final int poolSize;
    private final PageFileManager fileManager;
    private final Replacer replacer;
    private final Path dbPath;

    private final Map<Integer, BufferSlot> table = new HashMap<>();

    public DefaultBufferPoolManager(int poolSize,
                                    PageFileManager fileManager,
                                    Replacer replacer,
                                    Path dbPath) {
        if (poolSize <= 0) throw new IllegalArgumentException("poolSize must be >0");
        this.poolSize = poolSize;
        this.fileManager = Objects.requireNonNull(fileManager);
        this.replacer = Objects.requireNonNull(replacer);
        this.dbPath = Objects.requireNonNull(dbPath);
    }

    @Override
    public synchronized BufferSlot getPage(int pageId) {
        BufferSlot slot = table.get(pageId);
        if (slot != null) {
            if (!slot.isPinned()) replacer.push(slot);
            slot.incrementUsage();
            return slot;
        }

        ensureCapacity();

        Page page = fileManager.read(pageId, dbPath);
        slot = new BufferSlot(pageId, page);
        table.put(pageId, slot);

        replacer.push(slot);
        slot.incrementUsage();
        return slot;
    }

    @Override
    public synchronized void updatePage(int pageId, Page page) {
        BufferSlot slot = table.get(pageId);
        if (slot == null) {
            ensureCapacity();
            slot = new BufferSlot(pageId, page);
            table.put(pageId, slot);
        } else {
            slot.setPage(page);
        }
        slot.setDirty(true);
        if (!slot.isPinned()) replacer.push(slot);
        slot.incrementUsage();
    }

    @Override
    public synchronized void pinPage(int pageId) {
        BufferSlot slot = table.get(pageId);
        if (slot == null) {
            slot = getPage(pageId);
        }
        slot.setPinned(true);
        replacer.delete(pageId);
    }

    @Override
    public synchronized void flushPage(int pageId) {
        BufferSlot slot = table.get(pageId);
        if (slot == null) return;
        if (slot.isDirty()) {
            fileManager.write(slot.getPage(), dbPath);
            slot.setDirty(false);
        }
    }

    @Override
    public synchronized void flushAllPages() {
        for (BufferSlot slot : table.values()) {
            if (slot.isDirty()) {
                fileManager.write(slot.getPage(), dbPath);
                slot.setDirty(false);
            }
        }
    }

    @Override
    public synchronized List<BufferSlot> getDirtyPages() {
        List<BufferSlot> dirty = new ArrayList<>();
        for (BufferSlot slot : table.values()) {
            if (slot.isDirty()) dirty.add(slot);
        }
        return dirty;
    }


    private void ensureCapacity() {
        if (table.size() < poolSize) return;

        BufferSlot victim;
        do {
            victim = replacer.pickVictim();
            if (victim == null) {
                throw new IllegalStateException("No evictable pages: all are pinned");
            }
        } while (victim.isPinned());

        if (victim.isDirty()) {
            fileManager.write(victim.getPage(), dbPath);
            victim.setDirty(false);
        }

        table.remove(victim.getPageId());
    }
}
