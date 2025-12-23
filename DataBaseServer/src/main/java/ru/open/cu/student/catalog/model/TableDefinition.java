package ru.open.cu.student.catalog.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Table metadata: name, schema (columns) and the list of pageIds belonging to the table.
 *
 * Pages live in the shared heap file, but ownership is tracked in the catalog.
 */
public class TableDefinition {
    private final String name;
    private final List<ColumnDefinition> columns;
    /** Mutable list of page ids; persistence is handled by CatalogManager. */
    private final List<Integer> pageIds;

    public TableDefinition(String name, List<ColumnDefinition> columns, List<Integer> pageIds) {
        this.name = Objects.requireNonNull(name, "name");
        this.columns = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(columns, "columns")));
        this.pageIds = Objects.requireNonNull(pageIds, "pageIds");
    }

    public String getName() {
        return name;
    }

    public List<ColumnDefinition> getColumns() {
        return columns;
    }

    public List<Integer> getPageIds() {
        return pageIds;
    }

    public int columnIndex(String columnName) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).getName().equalsIgnoreCase(columnName)) return i;
        }
        return -1;
    }

    @Override
    public String toString() {
        return "TableDefinition{" +
                "name='" + name + '\'' +
                ", columns=" + columns +
                ", pageIds=" + pageIds +
                '}';
    }
}
