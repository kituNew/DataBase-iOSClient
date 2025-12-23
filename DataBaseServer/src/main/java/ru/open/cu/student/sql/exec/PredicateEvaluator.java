package ru.open.cu.student.sql.exec;

import ru.open.cu.student.index.CompareOp;
import ru.open.cu.student.sql.semantic.*;
import ru.open.cu.student.storage.Row;

public class PredicateEvaluator {

    public static boolean eval(Predicate p, Row row) {
        if (p == null) return true;
        if (p instanceof PredAnd a) {
            return eval(a.left(), row) && eval(a.right(), row);
        }
        if (p instanceof PredCompare c) {
            Object lhs = row.get(c.columnIndex());
            if (lhs == null) return false;
            Object rhs = c.value();
            int cmp = compare(lhs, rhs);
            return switch (c.op()) {
                case EQ -> cmp == 0;
                case NEQ -> cmp != 0;
                case LT -> cmp < 0;
                case LTE -> cmp <= 0;
                case GT -> cmp > 0;
                case GTE -> cmp >= 0;
            };
        }
        throw new IllegalArgumentException("Unknown predicate: " + p);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int compare(Object a, Object b) {
        if (a instanceof Comparable ca && b != null) {
            return ca.compareTo(b);
        }
        return String.valueOf(a).compareTo(String.valueOf(b));
    }
}
