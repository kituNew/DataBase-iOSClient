package ru.open.cu.student.sql.plan;

import ru.open.cu.student.index.CompareOp;
import ru.open.cu.student.index.IndexManager;
import ru.open.cu.student.sql.plan.physical.*;
import ru.open.cu.student.sql.semantic.*;

import java.util.Objects;

/**
 * Rule-based optimizer:
 * If WHERE contains a comparable predicate on an indexed column, replace SeqScan with IndexScan.
 */
public class Optimizer {

    private final IndexManager indexManager;

    public Optimizer(IndexManager indexManager) {
        this.indexManager = Objects.requireNonNull(indexManager, "indexManager");
    }

    public PhysicalPlan optimize(LogicalPlan logical) {
        Objects.requireNonNull(logical, "logical");
        if (logical instanceof LCreateTable ct) {
            return new PCreateTable(ct.tableName(), ct.columns());
        }
        if (logical instanceof LInsert ins) {
            return new PInsert(ins.table(), ins.row());
        }
        if (logical instanceof LCreateIndex ci) {
            return new PCreateIndex(ci.indexName(), ci.table(), ci.columnName());
        }
        if (logical instanceof LSelectRoot sel) {
            PhysicalNode root = toPhysical(sel.root());
            return new PSelectRoot(root);
        }
        throw new IllegalArgumentException("Unsupported logical plan: " + logical);
    }

    private PhysicalNode toPhysical(LogicalNode node) {
        if (node instanceof LSeqScan s) {
            return new PSeqScan(s.table());
        }
        if (node instanceof LProject p) {
            return new PProject(p.projection(), toPhysical(p.child()));
        }
        if (node instanceof LFilter f) {
            // try to push index scan
            if (f.child() instanceof LSeqScan scan) {
                PredCompare best = findFirstIndexable(f.predicate());
                if (best != null) {
                    String colName = scan.table().getColumns().get(best.columnIndex()).getName();
                    if (indexManager.findIndex(scan.table().getName(), colName).isPresent()) {
                        PhysicalNode idxScan = new PIndexScan(scan.table(), colName, best.columnIndex(), best.op(), best.value());
                        // keep filter for full predicate (correctness); still demonstrates index usage
                        return new PFilter(f.predicate(), idxScan);
                    }
                }
            }
            return new PFilter(f.predicate(), toPhysical(f.child()));
        }
        throw new IllegalArgumentException("Unknown logical node: " + node);
    }

    private PredCompare findFirstIndexable(Predicate p) {
        if (p instanceof PredCompare c) {
            if (c.op() == CompareOp.EQ || c.op() == CompareOp.LT || c.op() == CompareOp.LTE || c.op() == CompareOp.GT || c.op() == CompareOp.GTE) {
                return c;
            }
            return null;
        }
        if (p instanceof PredAnd a) {
            PredCompare left = findFirstIndexable(a.left());
            if (left != null) return left;
            return findFirstIndexable(a.right());
        }
        return null;
    }
}
