package ru.open.cu.student.index;

import ru.open.cu.student.storage.TID;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Binary persistence for BTreeIndex. */
public class IndexStore {

    private static final int MAGIC = 0x49445831; // "IDX1"

    public void save(BTreeIndex idx, Path file) {
        try {
            Path parent = file.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
                out.writeInt(MAGIC);
                out.writeUTF(idx.getKeyType().name());
                TreeMap<Object, List<TID>> snap = idx.snapshot();
                out.writeInt(snap.size());
                for (var e : snap.entrySet()) {
                    writeKey(out, idx.getKeyType(), e.getKey());
                    List<TID> tids = e.getValue();
                    out.writeInt(tids.size());
                    for (TID t : tids) {
                        out.writeInt(t.pageId());
                        out.writeInt(t.slotId());
                    }
                }
                out.flush();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save index to " + file, e);
        }
    }

    public BTreeIndex load(Path file) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            int magic = in.readInt();
            if (magic != MAGIC) throw new IllegalStateException("Bad index file magic: " + file);
            String typeName = in.readUTF();
            var keyType = ru.open.cu.student.memory.model.DataType.valueOf(typeName);
            BTreeIndex idx = new BTreeIndex(keyType);
            int keyCount = in.readInt();

            @SuppressWarnings({"rawtypes", "unchecked"})
            TreeMap<Object, List<TID>> snap = new TreeMap<>((a, b) -> ((Comparable) a).compareTo(b));

            for (int i = 0; i < keyCount; i++) {
                Object key = readKey(in, keyType);
                int tidCount = in.readInt();
                List<TID> tids = new ArrayList<>(tidCount);
                for (int j = 0; j < tidCount; j++) {
                    int pageId = in.readInt();
                    int slotId = in.readInt();
                    tids.add(new TID(pageId, slotId));
                }
                snap.put(key, tids);
            }
            idx.loadFromSnapshot(snap);
            return idx;
        } catch (IOException e) {
            throw new RuntimeException("Failed to load index from " + file, e);
        }
    }

    private static void writeKey(DataOutputStream out, ru.open.cu.student.memory.model.DataType type, Object key) throws IOException {
        switch (type) {
            case INT64 -> out.writeLong((Long) key);
            case VARCHAR -> out.writeUTF(key.toString());
        }
    }

    private static Object readKey(DataInputStream in, ru.open.cu.student.memory.model.DataType type) throws IOException {
        return switch (type) {
            case INT64 -> in.readLong();
            case VARCHAR -> in.readUTF();
        };
    }
}
