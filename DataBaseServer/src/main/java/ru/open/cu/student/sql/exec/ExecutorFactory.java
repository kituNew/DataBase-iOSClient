package ru.open.cu.student.sql.exec;

import ru.open.cu.student.sql.plan.physical.*;

import java.util.Objects;

/** Builds Volcano executors from a physical plan. */
public class ExecutorFactory {

    private final ExecutionContext ctx;

    public ExecutorFactory(ExecutionContext ctx) {
        this.ctx = Objects.requireNonNull(ctx, "ctx");
    }

    public Executor create(PhysicalPlan plan) {
        Objects.requireNonNull(plan, "plan");
        if (plan instanceof PCreateTable ct) {
            return new CreateTableExecutor(ctx, ct.tableName(), ct.columns());
        }
        if (plan instanceof PInsert ins) {
            return new InsertExecutor(ctx, ins.table(), ins.row());
        }
        if (plan instanceof PCreateIndex ci) {
            return new CreateIndexExecutor(ctx, ci.indexName(), ci.table(), ci.columnName());
        }
        if (plan instanceof PSelectRoot sel) {
            return build(sel.root());
        }
        throw new IllegalArgumentException("Unsupported physical plan: " + plan);
    }

    private Executor build(PhysicalNode node) {
        if (node instanceof PSeqScan s) {
            return new SeqScanExecutor(ctx, s.table());
        }
        if (node instanceof PIndexScan s) {
            return new IndexScanExecutor(ctx, s.table(), s.columnName(), s.columnIndex(), s.op(), s.value());
        }
        if (node instanceof PFilter f) {
            return new FilterExecutor(build(f.child()), f.predicate());
        }
        if (node instanceof PProject p) {
            return new ProjectExecutor(build(p.child()), p.projection());
        }
        throw new IllegalArgumentException("Unknown physical node: " + node);
    }
}
