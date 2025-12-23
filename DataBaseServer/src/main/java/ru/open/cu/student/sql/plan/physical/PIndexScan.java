package ru.open.cu.student.sql.plan.physical;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.index.CompareOp;

public record PIndexScan(TableDefinition table, String columnName, int columnIndex, CompareOp op, Object value) implements PhysicalNode {
}
