//
//  QueryResult.swift
//  DataBaseClient
//
//  Created by Zaitsev Vladislav on 23.12.2025.
//

import Foundation

struct QueryResult: Identifiable {
    let id = UUID()
    let tableName: String
    let columns: [String]
    let rows: [[String]]
    let plan: String?
    let scan: String?
}
