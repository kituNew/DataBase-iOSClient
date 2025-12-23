package ru.open.cu.student.dbms;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.dbms.util.Log;
import ru.open.cu.student.index.IndexManager;
import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.memory.buffer.DefaultBufferPoolManager;
import ru.open.cu.student.memory.io.impl.ScheduledDirtyPageWriter;
import ru.open.cu.student.memory.manager.HeapPageFileManager;
import ru.open.cu.student.memory.manager.PageFileManager;
import ru.open.cu.student.memory.replacer.impl.LruReplacer;
import ru.open.cu.student.sql.exec.ExecutionContext;
import ru.open.cu.student.sql.exec.Executor;
import ru.open.cu.student.sql.exec.ExecutorFactory;
import ru.open.cu.student.sql.lexer.SqlLexer;
import ru.open.cu.student.sql.parser.SqlParser;
import ru.open.cu.student.sql.plan.Optimizer;
import ru.open.cu.student.sql.plan.Planner;
import ru.open.cu.student.sql.plan.physical.PSelectRoot;
import ru.open.cu.student.sql.plan.physical.PhysicalNode;
import ru.open.cu.student.sql.plan.physical.PhysicalPlan;
import ru.open.cu.student.sql.semantic.QTSelect;
import ru.open.cu.student.sql.semantic.QueryTree;
import ru.open.cu.student.sql.semantic.SemanticAnalyzer;
import ru.open.cu.student.storage.PageAllocator;
import ru.open.cu.student.storage.Row;
import ru.open.cu.student.storage.RowSerializer;
import ru.open.cu.student.storage.TableHeap;

// Lexer -> Parser -> Semantic -> Planner -> Optimizer -> ExecutorFactory -> Volcano executors.
public class DatabaseEngine implements AutoCloseable {

    public static final String HEAP_FILE = "heap.db";

    private final Path dbRoot;
    private final Path heapFile;

    private final PersistentCatalogManager catalog;
    private final BufferPoolManager bpm;
    private final PageAllocator allocator;
    private final TableHeap tableHeap;
    private final RowSerializer rowSerializer;
    private final IndexManager indexManager;

    private final ExecutionContext ctx;
    private final SemanticAnalyzer semantic;
    private final Planner planner;
    private final Optimizer optimizer;
    private final ExecutorFactory execFactory;

    private final ScheduledDirtyPageWriter backgroundWriter;

    public DatabaseEngine(Path dbRoot, int bufferPoolSize) {
        this.dbRoot = Objects.requireNonNull(dbRoot, "dbRoot");
        this.heapFile = dbRoot.resolve(HEAP_FILE);

        this.catalog = new PersistentCatalogManager(dbRoot);
        this.indexManager = new IndexManager(dbRoot);

        PageFileManager pfm = new HeapPageFileManager();
        this.allocator = new PageAllocator(heapFile, pfm);

        this.bpm = new DefaultBufferPoolManager(
                bufferPoolSize,
                pfm,
                new LruReplacer(),
                heapFile
        );

        this.tableHeap = new TableHeap(bpm, allocator);
        this.rowSerializer = new RowSerializer();

        this.ctx = new ExecutionContext(dbRoot, catalog, bpm, allocator, tableHeap, rowSerializer, indexManager);

        this.semantic = new SemanticAnalyzer(catalog);
        this.planner = new Planner();
        this.optimizer = new Optimizer(indexManager);
        this.execFactory = new ExecutorFactory(ctx);

        this.backgroundWriter = new ScheduledDirtyPageWriter(bpm);
        this.backgroundWriter.startBackgroundWriter();
        this.backgroundWriter.startCheckPointer();

        Log.info("DB root: " + dbRoot.toAbsolutePath());
        Log.info("Heap file: " + heapFile.toAbsolutePath());
    }

    public Path dbRoot() {
        return dbRoot;
    }

    public synchronized String execute(String sqlText) {
        String sql = (sqlText == null) ? "" : sqlText.trim();
        if (sql.isEmpty()) return "ERROR: empty query\n";

        try {
            // 1) Lexer
            List<ru.open.cu.student.sql.lexer.Token> tokens = new SqlLexer().tokenize(sql);
            Log.stage("TOKENS", tokens);

            // 2) Parser
            var ast = new SqlParser(tokens).parse();
            Log.stage("AST", ast);

            // 3) Semantic
            QueryTree qt = semantic.analyze(ast);
            Log.stage("QUERY_TREE", qt);

            // 4) Planner
            var logical = planner.plan(qt);
            Log.stage("LOGICAL_PLAN", logical);

            // 5) Optimizer
            PhysicalPlan physical = optimizer.optimize(logical);
            Log.stage("PHYSICAL_PLAN", physical);

            // 6) ExecutorFactory
            Executor exec = execFactory.create(physical);
            Log.stage("EXECUTOR", exec.getClass().getSimpleName());

            // 7) Volcano execution
            exec.open();
            List<Row> rows = new ArrayList<>();
            while (true) {
                Optional<Row> r = exec.next();
                if (r.isEmpty()) break;
                rows.add(r.get());
            }
            exec.close();

            bpm.flushAllPages();

            return formatResult(qt, physical, rows);
        } catch (Throwable t) {
            Log.error("Query failed: " + sql, t);
            try { bpm.flushAllPages(); } catch (Throwable ignored) {}
            return "ERROR: " + t.getMessage() + "\n";
        }
    }

    public synchronized String executeJson(String sqlText) {
        String sql = (sqlText == null) ? "" : sqlText.trim();
        if (sql.isEmpty()) {
            return "{\"ok\":false,\"error\":{\"message\":\"empty query\"}}\n";
        }

        try {
            // 1) Lexer
            List<ru.open.cu.student.sql.lexer.Token> tokens = new SqlLexer().tokenize(sql);
            Log.stage("TOKENS", tokens);

            // 2) Parser
            var ast = new SqlParser(tokens).parse();
            Log.stage("AST", ast);

            // 3) Semantic
            QueryTree qt = semantic.analyze(ast);
            Log.stage("QUERY_TREE", qt);

            // 4) Planner
            var logical = planner.plan(qt);
            Log.stage("LOGICAL_PLAN", logical);

            // 5) Optimizer
            PhysicalPlan physical = optimizer.optimize(logical);
            Log.stage("PHYSICAL_PLAN", physical);

            // 6) ExecutorFactory
            Executor exec = execFactory.create(physical);
            Log.stage("EXECUTOR", exec.getClass().getSimpleName());

            // 7) Volcano execution
            exec.open();
            List<Row> rows = new ArrayList<>();
            while (true) {
                Optional<Row> r = exec.next();
                if (r.isEmpty()) break;
                rows.add(r.get());
            }
            exec.close();

            bpm.flushAllPages();

            return formatJsonResult(qt, physical, rows);
        } catch (Throwable t) {
            Log.error("Query failed: " + sql, t);
            try { bpm.flushAllPages(); } catch (Throwable ignored) {}
            String msg = t.getMessage();
            if (msg == null || msg.isBlank()) msg = t.getClass().getSimpleName();
            return "{\"ok\":false,\"error\":{\"message\":" + ru.open.cu.student.dbms.util.Json.q(msg) + ",\"type\":" + ru.open.cu.student.dbms.util.Json.q(t.getClass().getName()) + "}}\n";
        }
    }

    private String formatResult(QueryTree qt, PhysicalPlan physical, List<Row> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("PLAN: ").append(physical).append("\n");

        if (qt instanceof QTSelect sel) {
            List<String> header = new ArrayList<>();
            for (int idx : sel.projection()) {
                header.add(sel.table().getColumns().get(idx).getName());
            }
            sb.append(String.join("\t", header)).append("\n");
            for (Row r : rows) {
                List<String> vals = new ArrayList<>(r.values().size());
                for (Object v : r.values()) vals.add(v == null ? "NULL" : v.toString());
                sb.append(String.join("\t", vals)).append("\n");
            }
            sb.append("ROWS: ").append(rows.size()).append("\n");
            sb.append("SCAN: ").append(containsIndexScan(physical) ? "INDEX" : "SEQ").append("\n");
            return sb.toString();
        }

        for (Row r : rows) {
            sb.append(r).append("\n");
        }
        if (rows.isEmpty()) sb.append("OK\n");
        return sb.toString();
    }

    private String formatJsonResult(QueryTree qt, PhysicalPlan physical, List<Row> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"ok\":true,");
        sb.append("\"plan\":").append(ru.open.cu.student.dbms.util.Json.q(String.valueOf(physical))).append(",");

        if (qt instanceof QTSelect sel) {
            // columns
            sb.append("\"columns\":[");
            List<String> cols = new ArrayList<>();
            for (int idx : sel.projection()) {
                cols.add(sel.table().getColumns().get(idx).getName());
            }
            for (int i = 0; i < cols.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(ru.open.cu.student.dbms.util.Json.q(cols.get(i)));
            }
            sb.append("],");

            // rows
            sb.append("\"rows\":[");
            for (int r = 0; r < rows.size(); r++) {
                if (r > 0) sb.append(',');
                sb.append('[');
                List<Object> vals = rows.get(r).values();
                for (int c = 0; c < vals.size(); c++) {
                    if (c > 0) sb.append(',');
                    sb.append(ru.open.cu.student.dbms.util.Json.v(vals.get(c)));
                }
                sb.append(']');
            }
            sb.append("],");

            sb.append("\"rowsCount\":").append(rows.size()).append(',');
            sb.append("\"scan\":").append(ru.open.cu.student.dbms.util.Json.q(containsIndexScan(physical) ? "INDEX" : "SEQ"));
            sb.append("}");
            sb.append("\n");
            return sb.toString();
        }

        // non-select commands
        sb.append("\"message\":");
        if (rows.isEmpty()) {
            sb.append(ru.open.cu.student.dbms.util.Json.q("OK"));
        } else {
            // join row strings
            List<String> msgs = new ArrayList<>();
            for (Row r : rows) msgs.add(String.valueOf(r));
            sb.append(ru.open.cu.student.dbms.util.Json.q(String.join("\\n", msgs)));
        }
        sb.append("}");
        sb.append("\n");
        return sb.toString();
    }

    private boolean containsIndexScan(PhysicalPlan plan) {
        if (plan instanceof PSelectRoot s) {
            return containsIndexScanNode(s.root());
        }
        return false;
    }

    private boolean containsIndexScanNode(PhysicalNode node) {
        if (node instanceof ru.open.cu.student.sql.plan.physical.PIndexScan) return true;
        if (node instanceof ru.open.cu.student.sql.plan.physical.PFilter f) return containsIndexScanNode(f.child());
        if (node instanceof ru.open.cu.student.sql.plan.physical.PProject p) return containsIndexScanNode(p.child());
        return false;
    }

    @Override
    public void close() {
        try {
            bpm.flushAllPages();
        } catch (Throwable ignored) {
        }
        try {
            backgroundWriter.shutdown();
        } catch (Throwable ignored) {
        }
    }
}
