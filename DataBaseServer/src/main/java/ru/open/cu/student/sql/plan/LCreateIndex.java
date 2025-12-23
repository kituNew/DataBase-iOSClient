package ru.open.cu.student.sql.plan;

import ru.open.cu.student.catalog.model.TableDefinition;

public record LCreateIndex(String indexName, TableDefinition table, String columnName) implements LogicalPlan {
}
