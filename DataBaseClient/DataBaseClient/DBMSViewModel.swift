//
//  DBMSViewModel.swift
//  DataBaseClient
//
//  Created by Zaitsev Vladislav on 23.12.2025.
//

import SwiftUI

final class DBMSViewModel: ObservableObject {
    @Published var host: String = "127.0.0.1"
    @Published var port: String = "54321"
    @Published var sql: String = "SELECT * FROM users WHERE id = 2;"
    
    @Published var useJson: Bool = true

    @Published var isConnected: Bool = false
    @Published var isBusy: Bool = false
    @Published var response: String = ""
    @Published var errorText: String? = nil

    @Published var result: QueryResult? = nil

    private let conn = TCPFramedConnection()

    @MainActor
    func connect() {
        errorText = nil
        guard let p = UInt16(port) else {
            errorText = "Invalid port"
            return
        }
        Task {
            do {
                try await conn.connect(host: host, port: p)
                await MainActor.run { self.isConnected = true }
            } catch {
                await MainActor.run {
                    self.isConnected = false
                    self.errorText = error.localizedDescription
                }
            }
        }
    }

    @MainActor
    func disconnect() {
        Task {
            await conn.disconnect()
            await MainActor.run {
                self.isConnected = false
                self.result = nil
            }
        }
    }

    @MainActor
    func send() {
        errorText = nil
        guard isConnected else {
            errorText = "Not connected"
            return
        }

        let payload = useJson ? ("@json " + sql) : sql

        isBusy = true
        Task {
            do {
                let raw = try await conn.execute(payload: payload)

                await MainActor.run {
                    self.response = prettifyIfJson(raw)
                    self.isBusy = false

                    if self.useJson, let parsed = self.parseQueryResult(rawJson: raw, originalSql: self.sql) {
                        self.result = parsed
                    } else {
                        self.result = nil
                    }
                }
            } catch {
                await MainActor.run {
                    self.isBusy = false
                    self.errorText = error.localizedDescription
                    self.result = nil
                }
            }
        }
    }

    private func prettifyIfJson(_ s: String) -> String {
        guard useJson else { return s }
        guard let data = s.data(using: .utf8) else { return s }
        do {
            let obj = try JSONSerialization.jsonObject(with: data)
            let pretty = try JSONSerialization.data(withJSONObject: obj, options: [.prettyPrinted, .sortedKeys])
            return String(decoding: pretty, as: UTF8.self)
        } catch {
            return s
        }
    }

    private func parseQueryResult(rawJson: String, originalSql: String) -> QueryResult? {
        guard let data = rawJson.data(using: .utf8) else { return nil }
        guard let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }

        // если сервер вернул ok=false
        if let ok = obj["ok"] as? Bool, ok == false { return nil }

        guard let columns = obj["columns"] as? [String] else { return nil }
        guard let rowsAny = obj["rows"] as? [Any] else { return nil }

        let rows: [[String]] = rowsAny.compactMap { row in
            guard let arr = row as? [Any] else { return nil }
            return arr.map { v in
                if v is NSNull { return "NULL" }
                return String(describing: v)
            }
        }

        let plan = obj["plan"] as? String
        let scan = obj["scan"] as? String

        let tableName = extractTableName(from: originalSql) ?? "(unknown table)"
        return QueryResult(tableName: tableName, columns: columns, rows: rows, plan: plan, scan: scan)
    }

    private func extractTableName(from sql: String) -> String? {
        // очень простой разбор: ищем FROM <ident>
        // работает для SELECT ... FROM users ...
        let pattern = #"(?i)\bfrom\s+([a-zA-Z_][a-zA-Z0-9_]*)"#  // case-insensitive
        guard let re = try? NSRegularExpression(pattern: pattern) else { return nil }
        let range = NSRange(sql.startIndex..<sql.endIndex, in: sql)
        guard let m = re.firstMatch(in: sql, range: range), m.numberOfRanges >= 2 else { return nil }
        guard let r = Range(m.range(at: 1), in: sql) else { return nil }
        return String(sql[r])
    }
}
