import Foundation

enum ClinicAPIError: LocalizedError {
    case invalidURL
    case server(String)
    case unauthorized
    case unreachable(String)

    var errorDescription: String? {
        switch self {
        case .invalidURL: return "Địa chỉ máy chủ chưa được cấu hình đúng."
        case .server(let message): return message
        case .unauthorized: return "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
        case .unreachable(let address):
            return "Không kết nối được API tại \(address). Hãy kiểm tra clinic-api đang chạy và địa chỉ ClinicAPIBaseURL."
        }
    }
}

final class ClinicAPI {
    private let baseURL: URL
    private let decoder = JSONDecoder()
    private let encoder = JSONEncoder()

    init() {
        let raw = Bundle.main.object(forInfoDictionaryKey: "ClinicAPIBaseURL") as? String
            ?? "http://127.0.0.1:8080"
        baseURL = URL(string: raw.trimmingCharacters(in: CharacterSet(charactersIn: "/"))) ?? URL(string: "http://127.0.0.1:8080")!
    }

    func login(phone: String, password: String) async throws -> AuthResponse {
        try await send(path: "/api/auth/login", method: "POST", body: encoder.encode(LoginRequest(phone: phone, password: password)))
    }

    func register(_ request: RegisterRequest) async throws -> AuthResponse {
        try await send(path: "/api/auth/register", method: "POST", body: encoder.encode(request))
    }

    func profile(token: String) async throws -> Patient {
        let response: PatientEnvelope = try await send(path: "/api/auth/me", token: token)
        return response.patient
    }

    func updateProfile(_ request: ProfileUpdateRequest, token: String) async throws -> Patient {
        let response: PatientEnvelope = try await send(path: "/api/auth/profile", method: "PUT", body: encoder.encode(request), token: token)
        return response.patient
    }

    func departments() async throws -> [Department] {
        try await send(path: "/api/public/departments")
    }

    func doctors() async throws -> [Doctor] {
        try await send(path: "/api/public/doctors")
    }

    func slots(departmentId: String, doctorId: String?, date: String) async throws -> [Slot] {
        var components = URLComponents()
        components.path = "/api/public/slots"
        components.queryItems = [
            URLQueryItem(name: "departmentId", value: departmentId),
            URLQueryItem(name: "doctorId", value: doctorId),
            URLQueryItem(name: "date", value: date)
        ]
        return try await send(path: components.string ?? "/api/public/slots")
    }

    func book(_ request: AppointmentRequest, token: String) async throws -> Appointment {
        try await send(path: "/api/public/appointments", method: "POST", body: encoder.encode(request), token: token)
    }

    func appointments(token: String) async throws -> [Appointment] {
        let page: Page<Appointment> = try await send(path: "/api/auth/appointments?page=1&pageSize=100", token: token)
        return page.items
    }

    func cancelAppointment(code: String, token: String, reason: String = "Bệnh nhân hủy qua ứng dụng") async throws {
        let _: Appointment = try await send(path: "/api/auth/appointments/\(code)/cancel", method: "PATCH",
                                            body: encoder.encode(CancelRequest(reason: reason)), token: token)
    }

    func visits(token: String) async throws -> [Visit] {
        let page: Page<Visit> = try await send(path: "/api/auth/visits?page=1&pageSize=100", token: token)
        return page.items
    }

    func visitDetail(id: Int, token: String) async throws -> VisitDetail {
        try await send(path: "/api/auth/visits/\(id)", token: token)
    }

    func visitInvoices(id: Int, token: String) async throws -> [PatientInvoice] {
        try await send(path: "/api/auth/invoices?visitId=\(id)", token: token)
    }

    func createInvoiceQr(id: Int, token: String) async throws -> PatientQrPayment {
        try await send(path: "/api/auth/invoices/\(id)/qr", method: "POST", token: token)
    }

    func invoiceQrStatus(reference: String, token: String) async throws -> PatientQrPayment {
        try await send(path: "/api/auth/qr-payments/\(reference)", token: token)
    }

    func confirmInvoiceQr(reference: String, token: String) async throws -> PatientQrPayment {
        try await send(path: "/api/auth/qr-payments/\(reference)", method: "POST", token: token)
    }

    private func send<T: Decodable>(path: String, method: String = "GET", body: Data? = nil, token: String? = nil) async throws -> T {
        guard let url = URL(string: path, relativeTo: baseURL)?.absoluteURL else { throw ClinicAPIError.invalidURL }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.timeoutInterval = 20
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        if let body {
            request.httpBody = body
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        if let token { request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await URLSession.shared.data(for: request)
        } catch let error as URLError where [
            .cannotConnectToHost,
            .cannotFindHost,
            .dnsLookupFailed,
            .timedOut,
            .networkConnectionLost,
            .notConnectedToInternet
        ].contains(error.code) {
            throw ClinicAPIError.unreachable(baseURL.absoluteString)
        }
        guard let http = response as? HTTPURLResponse else {
            throw ClinicAPIError.server("Không nhận được phản hồi từ máy chủ.")
        }
        guard (200..<300).contains(http.statusCode) else {
            if http.statusCode == 401 { throw ClinicAPIError.unauthorized }
            let payload = try? decoder.decode(ErrorPayload.self, from: data)
            throw ClinicAPIError.server(payload?.message ?? "Máy chủ trả về lỗi \(http.statusCode).")
        }
        return try decoder.decode(T.self, from: data)
    }
}
