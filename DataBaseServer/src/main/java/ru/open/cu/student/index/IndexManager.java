package ru.open.cu.student.index;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.memory.model.DataType;
import ru.open.cu.student.storage.*;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Manages indexes in memory and persists them to disk.
 * Metadata is stored in <dbRoot>/indexes.meta
 */
public class IndexManager {

    public static final String INDEX_META = "indexes.meta";

    private final Path dbRoot;
    private final Path metaPath;
    private final IndexStore store = new IndexStore();

    // table -> column -> handle
    private final Map<String, Map<String, Handle>> byTable = new HashMap<>();

    public IndexManager(Path dbRoot) {
        this.dbRoot = Objects.requireNonNull(dbRoot, "dbRoot");
        this.metaPath = dbRoot.resolve(INDEX_META);
        load();
    }

    public synchronized Optional<IndexDefinition> findIndex(String table, String column) {
        Handle h = getHandle(table, column);
        return h == null ? Optional.empty() : Optional.of(h.def);
    }

    public synchronized BTreeIndex getIndex(String table, String column) {
        Handle h = getHandle(table, column);
        if (h == null) return null;
        return h.index;
    }

    public synchronized List<IndexDefinition> listIndexes() {
        List<IndexDefinition> out = new ArrayList<>();
        for (var m : byTable.values()) for (var h : m.values()) out.add(h.def);
        return out;
    }

    public synchronized void createAndBuildIndex(
            String indexName,
            TableDefinition table,
            String column,
            IndexType type,
            TableHeap heap,
            RowSerializer rowSerializer
    ) {
        if (getHandle(table.getName(), column) != null) {
            throw new IllegalArgumentException("Index already exists for " + table.getName() + "." + column);
        }
        int colIdx = table.columnIndex(column);
        if (colIdx < 0) throw new IllegalArgumentException("Unknown column: " + column);
        ColumnDefinition cd = table.getColumns().get(colIdx);
        DataType dt = cd.getType();

        IndexDefinition def = new IndexDefinition(indexName, table.getName(), cd.getName(), type, dt);
        Path indexFile = dbRoot.resolve("indexes").resolve(indexName + ".idx");

        BTreeIndex idx = new BTreeIndex(dt);
        // build by scanning table
        for (TupleRecord tr : heap.scan(table)) {
            Row row = rowSerializer.deserialize(tr.bytes(), table);
            Object key = row.get(colIdx);
            if (key != null) idx.insert(key, tr.tid());
        }

        // persist index data and meta
        store.save(idx, indexFile);
        putHandle(def, idx, indexFile);
        saveMeta();
    }

    public synchronized void onInsert(TableDefinition table, Row row, TID tid) {
        Map<String, Handle> m = byTable.get(normalize(table.getName()));
        if (m == null || m.isEmpty()) return;
        for (Handle h : m.values()) {
            int colIdx = table.columnIndex(h.def.getColumnName());
            if (colIdx < 0) continue;
            Object key = row.get(colIdx);
            if (key == null) continue;
            h.index.insert(key, tid);
            store.save(h.index, h.file); // simple: sync persistence
        }
    }

    private Handle getHandle(String table, String column) {
        Map<String, Handle> m = byTable.get(normalize(table));
        if (m == null) return null;
        return m.get(normalize(column));
    }

    private void putHandle(IndexDefinition def, BTreeIndex idx, Path file) {
        byTable
                .computeIfAbsent(normalize(def.getTableName()), _t -> new HashMap<>())
                .put(normalize(def.getColumnName()), new Handle(def, idx, file));
    }

    private void load() {
        byTable.clear();
        if (!Files.exists(metaPath)) return;
        try (BufferedReader r = Files.newBufferedReader(metaPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\|", -1);
                if (p.length < 7) continue;
                if (!p[0].equals("INDEX")) continue;

                String name = unescape(p[1]);
                String table = unescape(p[2]);
                String column = unescape(p[3]);
                IndexType type = IndexType.valueOf(p[4]);
                DataType dt = DataType.valueOf(p[5]);
                Path file = dbRoot.resolve(p[6]);

                BTreeIndex idx = store.load(file);
                IndexDefinition def = new IndexDefinition(name, table, column, type, dt);
                putHandle(def, idx, file);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load index meta from " + metaPath, e);
        }
    }

    private void saveMeta() {
        try {
            Files.createDirectories(dbRoot);
            try (BufferedWriter w = Files.newBufferedWriter(metaPath, StandardCharsets.UTF_8)) {
                for (var m : byTable.values()) {
                    for (Handle h : m.values()) {
                        w.write("INDEX|" + escape(h.def.getName()) + "|" + escape(h.def.getTableName()) + "|" +
                                escape(h.def.getColumnName()) + "|" + h.def.getType().name() + "|" +
                                h.def.getColumnType().name() + "|" + dbRoot.relativize(h.file));
                        w.newLine();
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save index meta", e);
        }
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("|", "\\|");
    }

    private static String unescape(String s) {
        StringBuilder out = new StringBuilder();
        boolean esc = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (esc) { out.append(ch); esc = false; }
            else if (ch == '\\') esc = true;
            else out.append(ch);
        }
        if (esc) out.append('\\');
        return out.toString();
    }

    private static class Handle {
        final IndexDefinition def;
        final BTreeIndex index;
        final Path file;

        Handle(IndexDefinition def, BTreeIndex index, Path file) {
            this.def = def;
            this.index = index;
            this.file = file;
        }
    }
}
