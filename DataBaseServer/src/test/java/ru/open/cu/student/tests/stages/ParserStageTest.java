package ru.open.cu.student.tests.stages;

import ru.open.cu.student.sql.ast.*;
import ru.open.cu.student.sql.lexer.SqlLexer;
import ru.open.cu.student.sql.parser.SqlParser;
import ru.open.cu.student.tests.framework.Assertions;
import ru.open.cu.student.tests.framework.Test;

public class ParserStageTest {

    @Test("parses CREATE TABLE into AST")
    public void testCreateTableAst() {
        String sql = "CREATE TABLE users (id INT64, name VARCHAR);";
        Statement st = new SqlParser(new SqlLexer().tokenize(sql)).parse();
        Assertions.assertTrue(st instanceof CreateTableStmt, "Expected CreateTableStmt");
        CreateTableStmt ct = (CreateTableStmt) st;
        Assertions.assertEquals("users", ct.tableName());
        Assertions.assertEquals(2, ct.columns().size());
        Assertions.assertEquals("id", ct.columns().get(0).name());
        Assertions.assertEquals("INT64", ct.columns().get(0).typeName());
        Assertions.assertEquals("name", ct.columns().get(1).name());
        Assertions.assertEquals("VARCHAR", ct.columns().get(1).typeName());
    }

    @Test("parses SELECT with AND predicates")
    public void testSelectAstWhereAnd() {
        String sql = "SELECT id, name FROM users WHERE id >= 2 AND name != 'Bob';";
        Statement st = new SqlParser(new SqlLexer().tokenize(sql)).parse();
        Assertions.assertTrue(st instanceof SelectStmt, "Expected SelectStmt");
        SelectStmt sel = (SelectStmt) st;
        Assertions.assertEquals("users", sel.tableName());
        Assertions.assertFalse(sel.star(), "Expected explicit projection");
        Assertions.assertEquals(2, sel.columns().size());
        Assertions.assertEquals("id", sel.columns().get(0));
        Assertions.assertEquals("name", sel.columns().get(1));

        Assertions.assertNotNull(sel.where(), "Expected WHERE expr");
        Assertions.assertTrue(sel.where() instanceof AndExpr, "Expected AndExpr");
        AndExpr and = (AndExpr) sel.where();

        Assertions.assertTrue(and.left() instanceof CompareExpr, "Expected CompareExpr");
        CompareExpr c1 = (CompareExpr) and.left();
        Assertions.assertEquals("id", c1.column());
        Assertions.assertEquals(">=", c1.op());
        Assertions.assertTrue(c1.literal() instanceof LongLiteral, "Expected LongLiteral");
        Assertions.assertEquals(2L, ((LongLiteral) c1.literal()).value());

        Assertions.assertTrue(and.right() instanceof CompareExpr, "Expected CompareExpr");
        CompareExpr c2 = (CompareExpr) and.right();
        Assertions.assertEquals("name", c2.column());
        Assertions.assertEquals("!=", c2.op());
        Assertions.assertTrue(c2.literal() instanceof StringLiteral, "Expected StringLiteral");
        Assertions.assertEquals("Bob", ((StringLiteral) c2.literal()).value());
    }
}
