package ru.open.cu.student.catalog.manager.impl;

import ru.open.cu.student.catalog.manager.CatalogManager;
import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.memory.model.DataType;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Simple persistent catalog:
 * - heap file is a shared file: <dbRoot>/heap.db (managed by storage & buffer pool)
 * - catalog is stored in <dbRoot>/catalog.meta
 */
public class PersistentCatalogManager implements CatalogManager {

    public static final String CATALOG_FILE = "catalog.meta";

    private final Path dbRoot;
    private final Path catalogPath;

    private final Map<String, TableDefinition> tables = new HashMap<>();

    public PersistentCatalogManager(Path dbRoot) {
        this.dbRoot = Objects.requireNonNull(dbRoot, "dbRoot");
        this.catalogPath = dbRoot.resolve(CATALOG_FILE);
        load();
    }

    @Override
    public synchronized TableDefinition createTable(String name, List<ColumnDefinition> columns) {
        String key = normalize(name);
        if (tables.containsKey(key)) {
            throw new IllegalArgumentException("Table already exists: " + name);
        }
        TableDefinition td = new TableDefinition(name, columns, new ArrayList<>());
        tables.put(key, td);
        save();
        return td;
    }

    @Override
    public synchronized TableDefinition getTable(String tableName) {
        return tables.get(normalize(tableName));
    }

    @Override
    public synchronized ColumnDefinition getColumn(TableDefinition table, String columnName) {
        for (ColumnDefinition c : table.getColumns()) {
            if (c.getName().equalsIgnoreCase(columnName)) return c;
        }
        return null;
    }

    @Override
    public synchronized List<TableDefinition> listTables() {
        return new ArrayList<>(tables.values());
    }

    /** Persist only metadata. Storage layer owns page allocation and updates pageIds. */
    public synchronized void save() {
        try {
            Files.createDirectories(dbRoot);
            try (BufferedWriter w = Files.newBufferedWriter(catalogPath, StandardCharsets.UTF_8)) {
                for (TableDefinition t : tables.values()) {
                    w.write("TABLE|" + escape(t.getName()) + "|" + joinInts(t.getPageIds()));
                    w.newLine();
                    for (ColumnDefinition c : t.getColumns()) {
                        w.write("COLUMN|" + escape(t.getName()) + "|" + escape(c.getName()) + "|" + c.getType().name() + "|" + c.isNullable());
                        w.newLine();
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save catalog to " + catalogPath, e);
        }
    }

    private synchronized void load() {
        tables.clear();
        if (!Files.exists(catalogPath)) return;

        // 1) read all table headers
        Map<String, List<String>> tableToColumnLines = new HashMap<>();
        try (BufferedReader r = Files.newBufferedReader(catalogPath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("\\|", -1);
                if (parts.length < 2) continue;
                if (parts[0].equals("TABLE")) {
                    String name = unescape(parts[1]);
                    List<Integer> pages = (parts.length >= 3) ? parseInts(parts[2]) : new ArrayList<>();
                    TableDefinition td = new TableDefinition(name, new ArrayList<>(), pages);
                    tables.put(normalize(name), td);
                } else if (parts[0].equals("COLUMN")) {
                    if (parts.length < 5) continue;
                    String table = unescape(parts[1]);
                    tableToColumnLines.computeIfAbsent(normalize(table), k -> new ArrayList<>()).add(line);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load catalog from " + catalogPath, e);
        }

        // 2) attach columns
        for (var entry : tableToColumnLines.entrySet()) {
            TableDefinition td = tables.get(entry.getKey());
            if (td == null) continue;
            List<ColumnDefinition> cols = new ArrayList<>();
            for (String line : entry.getValue()) {
                String[] parts = line.split("\\|", -1);
                String colName = unescape(parts[2]);
                DataType type = DataType.valueOf(parts[3]);
                boolean nullable = Boolean.parseBoolean(parts[4]);
                cols.add(new ColumnDefinition(colName, type, nullable));
            }
            // replace by creating new immutable columns list while keeping same pageIds reference
            TableDefinition updated = new TableDefinition(td.getName(), cols, td.getPageIds());
            tables.put(entry.getKey(), updated);
        }
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    private static String joinInts(List<Integer> ints) {
        if (ints == null || ints.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ints.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(ints.get(i));
        }
        return sb.toString();
    }

    private static List<Integer> parseInts(String s) {
        List<Integer> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        for (String p : s.split(",")) {
            if (p.isBlank()) continue;
            out.add(Integer.parseInt(p.trim()));
        }
        return out;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("|", "\\|");
    }

    private static String unescape(String s) {
        // simple unescape matching escape(); handles \| and \\
        StringBuilder out = new StringBuilder();
        boolean esc = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (esc) {
                out.append(ch);
                esc = false;
            } else if (ch == '\\') {
                esc = true;
            } else {
                out.append(ch);
            }
        }
        if (esc) out.append('\\');
        return out.toString();
    }
}
