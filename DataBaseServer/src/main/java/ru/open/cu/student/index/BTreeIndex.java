package ru.open.cu.student.index;

import ru.open.cu.student.memory.model.DataType;
import ru.open.cu.student.storage.TID;

import java.util.*;

/**
 * Educational B+Tree-like index: uses TreeMap under the hood.
 * Supports duplicates and range scans.
 */
public class BTreeIndex {

    private final DataType keyType;

    // Keys are always either Long or String in this project.
    @SuppressWarnings({"rawtypes", "unchecked"})
    private final TreeMap<Object, List<TID>> map = new TreeMap<>((a, b) -> ((Comparable) a).compareTo(b));

    public BTreeIndex(DataType keyType) {
        this.keyType = Objects.requireNonNull(keyType, "keyType");
    }

    public DataType getKeyType() {
        return keyType;
    }

    private Object key(Object value) {
        return switch (keyType) {
            case INT64 -> {
                if (value instanceof Long l) yield l;
                if (value instanceof Integer i) yield i.longValue();
                yield Long.parseLong(value.toString());
            }
            case VARCHAR -> value.toString();
        };
    }

    public synchronized void insert(Object value, TID tid) {
        Object k = key(value);
        map.computeIfAbsent(k, _k -> new ArrayList<>()).add(tid);
    }

    public synchronized List<TID> searchEquals(Object value) {
        List<TID> res = map.get(key(value));
        return res == null ? List.of() : List.copyOf(res);
    }

    public synchronized List<TID> searchRange(CompareOp op, Object value) {
        Object k = key(value);
        NavigableMap<Object, List<TID>> sub;
        switch (op) {
            case LT -> sub = map.headMap(k, false);
            case LTE -> sub = map.headMap(k, true);
            case GT -> sub = map.tailMap(k, false);
            case GTE -> sub = map.tailMap(k, true);
            case EQ -> {
                return searchEquals(value);
            }
            case NEQ -> {
                List<TID> out = new ArrayList<>();
                for (var e : map.entrySet()) {
                    if (!Objects.equals(e.getKey(), k)) out.addAll(e.getValue());
                }
                return out;
            }
            default -> throw new IllegalArgumentException("Unsupported op: " + op);
        }
        List<TID> out = new ArrayList<>();
        for (var e : sub.entrySet()) out.addAll(e.getValue());
        return out;
    }

    public synchronized int sizeKeys() {
        return map.size();
    }

    synchronized TreeMap<Object, List<TID>> snapshot() {
        TreeMap<Object, List<TID>> copy = new TreeMap<>(map.comparator());
        for (var e : map.entrySet()) copy.put(e.getKey(), new ArrayList<>(e.getValue()));
        return copy;
    }

    synchronized void loadFromSnapshot(TreeMap<Object, List<TID>> snap) {
        map.clear();
        map.putAll(snap);
    }
}
