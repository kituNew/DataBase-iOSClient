package ru.open.cu.student.memory.replacer.impl;

import ru.open.cu.student.memory.model.BufferSlot;
import ru.open.cu.student.memory.replacer.Replacer;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple LRU replacer for buffer slots.
 * push() marks slot as most recently used.
 */
public class LruReplacer implements Replacer {

    private final LinkedHashMap<Integer, BufferSlot> lru = new LinkedHashMap<>(16, 0.75f, true);

    @Override
    public synchronized void push(BufferSlot bufferSlot) {
        if (bufferSlot == null) return;
        lru.put(bufferSlot.getPageId(), bufferSlot);
    }

    @Override
    public synchronized void delete(int pageId) {
        lru.remove(pageId);
    }

    @Override
    public synchronized BufferSlot pickVictim() {
        if (lru.isEmpty()) return null;
        Iterator<Map.Entry<Integer, BufferSlot>> it = lru.entrySet().iterator();
        if (!it.hasNext()) return null;
        Map.Entry<Integer, BufferSlot> e = it.next();
        it.remove();
        return e.getValue();
    }
}
