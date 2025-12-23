package ru.open.cu.student.sql.plan;

import ru.open.cu.student.catalog.model.TableDefinition;

public record LSeqScan(TableDefinition table) implements LogicalNode {
}
