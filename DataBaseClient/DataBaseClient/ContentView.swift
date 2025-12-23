//
//  TCPFramedConnection.swift
//  DataBaseClient
//
//  Created by Zaitsev Vladislav on 23.12.2025.
//

import SwiftUI

struct ContentView: View {
    @StateObject private var vm = DBMSViewModel()

    var body: some View {
        HStack(spacing: 12) {
            leftPanel
                .frame(width: 360)

            Divider()

            rightPanel
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .padding(12)
        .navigationTitle("Моя База Данных")
    }

    private var leftPanel: some View {
        VStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 12) {
                TextField("Host", text: $vm.host)
                    .textFieldStyle(RoundedBorderTextFieldStyle())

                TextField("Port", text: $vm.port)
                    .textFieldStyle(RoundedBorderTextFieldStyle())
                    .frame(width: 120)

                HStack {
                    if vm.isConnected {
                        Button("Disconnect") { vm.disconnect() }
                    } else {
                        Button("Connect") { vm.connect() }
                    }

                    Toggle("JSON", isOn: $vm.useJson)
                        .toggleStyle(SwitchToggleStyle())
                }
            }

            HStack {
                Text("SQL")
                    .font(.headline)
                Spacer()
                Button(vm.isBusy ? "Sending..." : "Send") {
                    vm.send()
                }
                .disabled(vm.isBusy || !vm.isConnected)
            }

            TextEditor(text: $vm.sql)
                .font(.system(.body, design: .monospaced))
                .frame(minHeight: 140)
                .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.secondary.opacity(0.3)))

            if let err = vm.errorText {
                Text(err)
                    .foregroundColor(.red)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }

            Text("Response (raw)")
                .font(.headline)
                .frame(maxWidth: .infinity, alignment: .leading)

            ScrollView {
                Text(vm.response.isEmpty ? "(empty)" : vm.response)
                    .font(.system(.body, design: .monospaced))
                    .frame(maxWidth: .infinity, alignment: .topLeading)
                    .padding(8)
            }
            .frame(minHeight: 200)
            .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.secondary.opacity(0.3)))

            Spacer(minLength: 0)
        }
    }

    private var rightPanel: some View {
        VStack(alignment: .leading, spacing: 10) {
            if let r = vm.result {
                HStack {
                    Text("Table: \(r.tableName)")
                        .font(.title3)
                        .bold()
                    Spacer()
                    if let scan = r.scan {
                        Text("SCAN: \(scan)")
                            .font(.headline)
                    }
                }

                ResultsTableView(columns: r.columns, rows: r.rows)
            } else {
                Text("No structured result")
                    .foregroundColor(.secondary)

                Text("Tip: enable JSON toggle to show table rows here.")
                    .foregroundColor(.secondary)
                    .font(.footnote)

                Spacer()
            }
        }
    }
}

struct ResultsTableView: View {
    let columns: [String]
    let rows: [[String]]

    var body: some View {
        VStack(spacing: 0) {
            // Header
            HStack {
                ForEach(columns.indices, id: \.self) { i in
                    Text(columns[i])
                        .bold()
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .padding(8)
            .background(Color.secondary.opacity(0.12))

            Divider()

            // Rows
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 0) {
                    if rows.isEmpty {
                        Text("(no rows)")
                            .foregroundColor(.secondary)
                            .padding(8)
                    } else {
                        ForEach(rows.indices, id: \.self) { r in
                            HStack {
                                ForEach(columns.indices, id: \.self) { c in
                                    Text(valueAt(row: rows[r], index: c))
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                }
                            }
                            .font(.system(.body, design: .monospaced))
                            .padding(8)

                            Divider()
                        }
                    }
                }
            }
        }
        .overlay(RoundedRectangle(cornerRadius: 8).stroke(Color.secondary.opacity(0.3)))
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }

    private func valueAt(row: [String], index: Int) -> String {
        if index < row.count { return row[index] }
        return ""
    }
}
