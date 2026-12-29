import Foundation

struct Patient: Codable, Identifiable {
    let id: Int
    let patientCode: String?
    var fullName: String
    var phone: String
    var email: String?
    var birthDate: String
    var gender: String
}

struct AuthResponse: Decodable {
    let token: String
    let patient: Patient
}

struct PatientEnvelope: Decodable {
    let patient: Patient
}

struct Department: Decodable, Identifiable, Hashable {
    let id: String
    let name: String
}

struct Doctor: Decodable, Identifiable, Hashable {
    let id: String
    let departmentId: String
    let name: String
    let title: String?
    let years: Int?
    let focus: String?
}

struct Appointment: Decodable, Identifiable {
    var id: String { code }
    let code: String
    let status: String
    let cancelReason: String?
    let departmentId: String?
    let doctorId: String?
    let date: String
    let time: String
    let fullName: String
    let phone: String
    let reason: String?
    let departmentName: String?
    let doctorName: String?

    var displayReason: String? {
        guard let reason else { return nil }
        let clean = reason
            .components(separatedBy: " [BHYT:").first?
            .components(separatedBy: " [Gói:").first?
            .trimmingCharacters(in: .whitespacesAndNewlines)
        return clean?.isEmpty == false ? clean : nil
    }
}

struct Visit: Decodable, Identifiable {
    let id: Int
    let code: String
    let date: String
    let department: String
    let doctor: String
    let visitType: String
    let status: String
    let appointmentLinked: Bool
    let diagnosis: String
}

struct Page<T: Decodable>: Decodable {
    let items: [T]
    let total: Int
    let page: Int
    let pageSize: Int
    let totalPages: Int
}

struct Slot: Decodable, Identifiable {
    var id: String { time }
    let time: String
    let available: Bool
}

struct Diagnosis: Decodable, Identifiable {
    var id: String { text }
    let text: String
    let primary: Bool
}

struct PrescriptionItem: Decodable, Identifiable {
    var id: String { "\(medicine)-\(prescriptionDate)-\(dosage ?? "")" }
    let prescriptionDate: String
    let instruction: String?
    let medicine: String
    let strength: String?
    let dosage: String?
    let frequency: String?
    let days: Int?
    let route: String?
}

struct LabIndicator: Decodable, Identifiable {
    var id: String { "\(name)-\(value ?? "")" }
    let name: String
    let value: String?
    let unit: String?
    let referenceRange: String?
    let evaluation: String?
}

struct ServiceResult: Decodable, Identifiable {
    var id: String { "\(service)-\(status ?? "")" }
    let service: String
    let status: String?
    let conclusion: String?
    let indicators: [LabIndicator]
}

struct VisitDetail: Decodable {
    let visit: Visit
    let reason: String?
    let clinicalSummary: String?
    let treatmentAdvice: String?
    let doctorInstructions: String?
    let followUpDate: String?
    let clinicalReleased: Bool
    let diagnoses: [Diagnosis]
    let prescriptions: [PrescriptionItem]
    let serviceResults: [ServiceResult]
}

struct AppointmentRequest: Encodable {
    let departmentId: String
    let doctorId: String?
    let date: String
    let packageId: String?
    let time: String
    let payment: String
    let email: String?
    let international: Bool
    let fullName: String
    let phone: String
    let birthDate: String
    let gender: String
    let insuranceNumber: String?
    let reason: String
}

struct RegisterRequest: Encodable {
    let fullName: String
    let phone: String
    let password: String
    let birthDate: String
    let gender: String
    let email: String?
}

struct LoginRequest: Encodable {
    let phone: String
    let password: String
}

struct ProfileUpdateRequest: Encodable {
    let fullName: String
    let email: String?
    let birthDate: String
    let gender: String
}

struct CancelRequest: Encodable {
    let reason: String
}

struct ErrorPayload: Decodable {
    let error: String?
    let message: String?
}
struct PatientInvoice: Decodable, Identifiable {
    let id: Int
    let number: String
    let amountDue: Decimal
    let amountPaid: Decimal
}

struct PatientQrPayment: Decodable {
    enum Status: String, Decodable {
        case pending = "CHO_THANH_TOAN"
        case paid = "THANH_CONG"
        case expired = "HET_HAN"
    }

    let reference: String
    let amount: Decimal
    let status: Status
    let payUrl: String?
}
