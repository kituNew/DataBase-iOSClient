package ru.open.cu.student.sql.parser;

import ru.open.cu.student.sql.ast.*;
import ru.open.cu.student.sql.lexer.Token;
import ru.open.cu.student.sql.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;

public class SqlParser {

    private final List<Token> tokens;
    private int pos = 0;

    public SqlParser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public Statement parse() {
        if (match(TokenType.CREATE)) {
            if (match(TokenType.TABLE)) return parseCreateTable();
            if (match(TokenType.INDEX)) return parseCreateIndex();
            throw error(peek(), "Expected TABLE or INDEX after CREATE");
        }
        if (match(TokenType.INSERT)) {
            return parseInsert();
        }
        if (match(TokenType.SELECT)) {
            return parseSelect();
        }
        throw error(peek(), "Expected CREATE/INSERT/SELECT");
    }

    private CreateTableStmt parseCreateTable() {
        String table = consume(TokenType.IDENT, "table name").lexeme();
        consume(TokenType.LPAREN, "(");
        List<CreateTableStmt.ColumnSpec> cols = new ArrayList<>();
        do {
            String name = consume(TokenType.IDENT, "column name").lexeme();
            String type = consume(TokenType.IDENT, "type").lexeme();
            cols.add(new CreateTableStmt.ColumnSpec(name, type));
        } while (match(TokenType.COMMA));
        consume(TokenType.RPAREN, ")");
        optional(TokenType.SEMICOLON);
        consume(TokenType.EOF, "EOF");
        return new CreateTableStmt(table, cols);
    }

    private CreateIndexStmt parseCreateIndex() {
        String index = consume(TokenType.IDENT, "index name").lexeme();
        consume(TokenType.ON, "ON");
        String table = consume(TokenType.IDENT, "table name").lexeme();
        consume(TokenType.LPAREN, "(");
        String col = consume(TokenType.IDENT, "column name").lexeme();
        consume(TokenType.RPAREN, ")");
        optional(TokenType.SEMICOLON);
        consume(TokenType.EOF, "EOF");
        return new CreateIndexStmt(index, table, col);
    }

    private InsertStmt parseInsert() {
        consume(TokenType.INTO, "INTO");
        String table = consume(TokenType.IDENT, "table name").lexeme();
        consume(TokenType.VALUES, "VALUES");
        consume(TokenType.LPAREN, "(");
        List<Literal> vals = new ArrayList<>();
        do {
            vals.add(parseLiteral());
        } while (match(TokenType.COMMA));
        consume(TokenType.RPAREN, ")");
        optional(TokenType.SEMICOLON);
        consume(TokenType.EOF, "EOF");
        return new InsertStmt(table, vals);
    }

    private SelectStmt parseSelect() {
        boolean star = false;
        List<String> cols = new ArrayList<>();
        if (match(TokenType.STAR)) {
            star = true;
        } else {
            cols.add(consume(TokenType.IDENT, "column").lexeme());
            while (match(TokenType.COMMA)) {
                cols.add(consume(TokenType.IDENT, "column").lexeme());
            }
        }
        consume(TokenType.FROM, "FROM");
        String table = consume(TokenType.IDENT, "table name").lexeme();
        Expr where = null;
        if (match(TokenType.WHERE)) {
            where = parseExpr();
        }
        optional(TokenType.SEMICOLON);
        consume(TokenType.EOF, "EOF");
        return new SelectStmt(table, star, cols, where);
    }

    private Expr parseExpr() {
        Expr left = parseCompare();
        while (match(TokenType.AND)) {
            Expr right = parseCompare();
            left = new AndExpr(left, right);
        }
        return left;
    }

    private Expr parseCompare() {
        String col = consume(TokenType.IDENT, "column").lexeme();
        Token op = advance();
        String opStr = switch (op.type()) {
            case EQ -> "=";
            case NEQ -> "!=";
            case LT -> "<";
            case LTE -> "<=";
            case GT -> ">";
            case GTE -> ">=";
            default -> throw error(op, "Expected comparison operator");
        };
        Literal lit = parseLiteral();
        return new CompareExpr(col, opStr, lit);
    }

    private Literal parseLiteral() {
        if (match(TokenType.NUMBER)) {
            long v = Long.parseLong(prev().lexeme());
            return new LongLiteral(v);
        }
        if (match(TokenType.STRING)) {
            return new StringLiteral(prev().lexeme());
        }
        throw error(peek(), "Expected literal (NUMBER or STRING)");
    }

    // helpers

    private boolean match(TokenType type) {
        if (peek().type() == type) { pos++; return true; }
        return false;
    }

    private void optional(TokenType type) {
        if (peek().type() == type) pos++;
    }

    private Token consume(TokenType type, String what) {
        Token t = peek();
        if (t.type() != type) throw error(t, "Expected " + what + ", got " + t.type());
        pos++;
        return t;
    }

    private Token advance() {
        Token t = peek();
        pos++;
        return t;
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private Token prev() {
        return tokens.get(pos - 1);
    }

    private static IllegalArgumentException error(Token t, String msg) {
        return new IllegalArgumentException("Parser error at pos " + t.pos() + ": " + msg);
    }
}
