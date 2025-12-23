package ru.open.cu.student.sql.semantic;

import ru.open.cu.student.index.CompareOp;

public record PredCompare(int columnIndex, CompareOp op, Object value) implements Predicate {
}
