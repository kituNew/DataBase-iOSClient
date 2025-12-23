package ru.open.cu.student.sql.semantic;

import ru.open.cu.student.catalog.model.TableDefinition;

public record QTCreateIndex(String indexName, TableDefinition table, String columnName) implements QueryTree {
}
