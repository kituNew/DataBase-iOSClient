//
//  TCPFramedConnection.swift
//  DataBaseClient
//
//  Created by Zaitsev Vladislav on 23.12.2025.
//

import Foundation
import Network

/// Length-prefixed UTF-8 TCP connection.
/// Frame = int32 big-endian length + payload bytes.
actor TCPFramedConnection {
    private var connection: NWConnection?
    private var buffer = Data()

    func connect(host: String, port: UInt16) async throws {
        await disconnect()

        guard let nwPort = NWEndpoint.Port(rawValue: port) else {
            throw NSError(domain: "DBMSClient", code: 1, userInfo: [NSLocalizedDescriptionKey: "Invalid port"])
        }

        let conn = NWConnection(host: NWEndpoint.Host(host), port: nwPort, using: .tcp)
        self.connection = conn

        try await withCheckedThrowingContinuation { (cont: CheckedContinuation<Void, Error>) in
            var finished = false
            conn.stateUpdateHandler = { state in
                guard !finished else { return }
                switch state {
                case .ready:
                    finished = true
                    conn.stateUpdateHandler = nil
                    cont.resume()
                case .failed(let error):
                    finished = true
                    conn.stateUpdateHandler = nil
                    cont.resume(throwing: error)
                default:
                    break
                }
            }
            conn.start(queue: DispatchQueue(label: "dbms.tcp"))
        }
    }

    func disconnect() async {
        if let conn = connection {
            conn.stateUpdateHandler = nil
            conn.cancel()
        }
        connection = nil
        buffer.removeAll(keepingCapacity: false)
    }

    func execute(payload: String) async throws -> String {
        try await sendFrame(payload)
        return try await readFrame()
    }

    func sendFrame(_ payload: String) async throws {
        guard let conn = connection else {
            throw NSError(domain: "DBMSClient", code: 2, userInfo: [NSLocalizedDescriptionKey: "Not connected"])
        }

        let body = Data(payload.utf8)
        var len = UInt32(body.count).bigEndian
        let header = withUnsafeBytes(of: &len) { Data($0) }
        let frame = header + body

        try await withCheckedThrowingContinuation { (cont: CheckedContinuation<Void, Error>) in
            conn.send(content: frame, completion: .contentProcessed { error in
                if let error { cont.resume(throwing: error) }
                else { cont.resume() }
            })
        }
    }

    func readFrame() async throws -> String {
        let header = try await receiveExactly(4)
        let len = header.withUnsafeBytes { raw -> UInt32 in
            raw.load(as: UInt32.self).bigEndian
        }
        if len > 16_777_216 {
            throw NSError(domain: "DBMSClient", code: 3, userInfo: [NSLocalizedDescriptionKey: "Frame too large: \(len)"])
        }
        let body = try await receiveExactly(Int(len))
        return String(decoding: body, as: UTF8.self)
    }

    private func receiveExactly(_ n: Int) async throws -> Data {
        guard n >= 0 else { return Data() }
        while buffer.count < n {
            let chunk = try await receiveOnce(max: 64 * 1024)
            if chunk.isEmpty {
                throw NSError(domain: "DBMSClient", code: 4, userInfo: [NSLocalizedDescriptionKey: "Connection closed"])
            }
            buffer.append(chunk)
        }
        let out = buffer.prefix(n)
        buffer.removeFirst(n)
        return Data(out)
    }

    private func receiveOnce(max: Int) async throws -> Data {
        guard let conn = connection else {
            throw NSError(domain: "DBMSClient", code: 2, userInfo: [NSLocalizedDescriptionKey: "Not connected"])
        }

        return try await withCheckedThrowingContinuation { (cont: CheckedContinuation<Data, Error>) in
            conn.receive(minimumIncompleteLength: 1, maximumLength: max) { data, _, isComplete, error in
                if let error {
                    cont.resume(throwing: error)
                    return
                }
                if isComplete {
                    cont.resume(returning: data ?? Data())
                    return
                }
                cont.resume(returning: data ?? Data())
            }
        }
    }
}
