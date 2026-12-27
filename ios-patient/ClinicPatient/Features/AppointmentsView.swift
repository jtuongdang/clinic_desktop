import SwiftUI

struct AppointmentsView: View {
    @EnvironmentObject private var session: SessionStore
    @State private var appointments: [Appointment] = []
    @State private var filter: AppointmentFilter = .upcoming
    @State private var isLoading = true
    @State private var errorMessage: String?
    @State private var appointmentToCancel: Appointment?

    private var visibleAppointments: [Appointment] {
        let filtered = appointments.filter { appointment in
            switch filter {
            case .all: return true
            case .upcoming: return PatientFormat.isAppointmentInFuture(date: appointment.date, time: appointment.time) && !isCancelled(appointment)
            case .cancelled: return isCancelled(appointment)
            }
        }
        return filtered.sorted { ($0.date + $0.time) < ($1.date + $1.time) }
    }

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 14) {
                    intro
                    filterPicker
                    if let errorMessage {
                        Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                            .font(.caption)
                            .foregroundStyle(PatientTheme.red)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(12)
                            .background(PatientTheme.redSoft, in: RoundedRectangle(cornerRadius: 12))
                    }
                    if isLoading {
                        ProgressView("Đang tải lịch hẹn…").frame(maxWidth: .infinity).padding(.vertical, 35)
                    } else if visibleAppointments.isEmpty {
                        PatientEmptyState(
                            icon: filter == .cancelled ? "calendar.badge.minus" : "calendar",
                            title: filter == .cancelled ? "Chưa có lịch đã hủy" : "Chưa có lịch hẹn",
                            message: filter == .upcoming ? "Bạn có thể chọn chuyên khoa và giờ khám phù hợp." : "Lịch hẹn của bạn sẽ hiển thị tại đây."
                        )
                        .patientCard(padding: 10, radius: 18)
                    } else {
                        ForEach(visibleAppointments) { appointment in
                            AppointmentCard(appointment: appointment,
                                            canCancel: canCancel(appointment),
                                            onCancel: { appointmentToCancel = appointment })
                        }
                    }
                }
                .padding(18)
                .frame(maxWidth: 640)
                .frame(maxWidth: .infinity)
            }
            .refreshable { await load() }
        }
        .navigationTitle("Lịch hẹn")
        .navigationBarTitleDisplayMode(.inline)
        .task { await load() }
        .sheet(item: $appointmentToCancel) { appointment in
            CancelAppointmentSheet(appointment: appointment) { reason in
                try await cancel(appointment, reason: reason)
            }
            .presentationDetents([.medium, .large])
            .presentationDragIndicator(.visible)
        }
    }

    private var intro: some View {
        HStack(spacing: 13) {
            Image(systemName: "calendar.badge.clock")
                .font(.system(size: 22, weight: .semibold))
                .foregroundStyle(PatientTheme.primary)
                .frame(width: 48, height: 48)
                .background(PatientTheme.primarySoft, in: RoundedRectangle(cornerRadius: 14))
            VStack(alignment: .leading, spacing: 3) {
                Text("Lịch khám của bạn")
                    .font(.system(size: 18, weight: .bold, design: .rounded))
                    .foregroundStyle(PatientTheme.text)
                Text("Theo dõi trạng thái và thông tin từng lịch hẹn.")
                    .font(.caption)
                    .foregroundStyle(PatientTheme.secondaryText)
            }
            Spacer(minLength: 0)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var filterPicker: some View {
        HStack(spacing: 7) {
            ForEach(AppointmentFilter.allCases) { option in
                Button { filter = option } label: {
                    Text(option.title)
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(filter == option ? .white : PatientTheme.secondaryText)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(filter == option ? PatientTheme.primary : .white, in: Capsule())
                        .overlay(Capsule().stroke(filter == option ? PatientTheme.primary : PatientTheme.border, lineWidth: 1))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(4)
        .background(PatientTheme.border.opacity(0.5), in: Capsule())
    }

    private func load() async {
        guard let token = session.token else { return }
        isLoading = true
        do {
            appointments = try await session.api.appointments(token: token)
            errorMessage = nil
        } catch { errorMessage = error.localizedDescription }
        isLoading = false
    }

    private func cancel(_ appointment: Appointment, reason: String) async throws {
        guard let token = session.token else { return }
        do {
            try await session.api.cancelAppointment(code: appointment.code, token: token, reason: reason)
            appointmentToCancel = nil
            await load()
        } catch {
            errorMessage = error.localizedDescription
            throw error
        }
    }

    private func isCancelled(_ appointment: Appointment) -> Bool {
        ["CANCELLED", "DA_HUY"].contains(appointment.status.uppercased())
    }

    private func canCancel(_ appointment: Appointment) -> Bool {
        ["PENDING", "CONFIRMED"].contains(appointment.status.uppercased())
    }
}

private enum AppointmentFilter: String, CaseIterable, Identifiable {
    case upcoming, all, cancelled
    var id: String { rawValue }
    var title: String {
        switch self {
        case .upcoming: return "Sắp tới"
        case .all: return "Tất cả"
        case .cancelled: return "Đã hủy"
        }
    }
}

private struct AppointmentCard: View {
    let appointment: Appointment
    let canCancel: Bool
    let onCancel: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 13) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("\(PatientFormat.displayDate(appointment.date)) · \(PatientFormat.displayTime(appointment.time))")
                        .font(.system(size: 15, weight: .bold, design: .rounded))
                        .foregroundStyle(PatientTheme.text)
                    Text("Mã lịch: \(appointment.code)")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(PatientTheme.primary)
                }
                Spacer(minLength: 6)
                PatientStatusBadge(status: appointment.status)
            }
            Rectangle().fill(PatientTheme.border).frame(height: 1)
            VStack(alignment: .leading, spacing: 9) {
                Label(appointment.departmentName ?? "Chuyên khoa", systemImage: "cross.case.fill")
                if let doctor = appointment.doctorName, !doctor.isEmpty {
                    Label(doctor, systemImage: "person.fill")
                }
                if let reason = appointment.displayReason, !reason.isEmpty {
                    Label(reason, systemImage: "text.bubble.fill")
                        .lineLimit(2)
                }
            }
            .font(.caption)
            .foregroundStyle(PatientTheme.secondaryText)
            if canCancel {
                Button(role: .destructive, action: onCancel) {
                    Label("Hủy lịch hẹn", systemImage: "xmark.circle")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(PatientTheme.red)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 9)
                        .background(PatientTheme.redSoft.opacity(0.8), in: Capsule())
                }
                .buttonStyle(.plain)
            }
        }
        .patientCard(padding: 15, radius: 16)
    }
}

private struct CancelAppointmentSheet: View {
    @Environment(\.dismiss) private var dismiss
    let appointment: Appointment
    let onConfirm: (String) async throws -> Void
    @State private var reason = ""
    @State private var isSubmitting = false
    @State private var errorMessage: String?

    var body: some View {
        NavigationStack {
            ZStack {
                PatientTheme.background.ignoresSafeArea()
                VStack(alignment: .leading, spacing: 16) {
                    VStack(alignment: .leading, spacing: 5) {
                        Text("Hủy lịch hẹn")
                            .font(.system(size: 21, weight: .bold, design: .rounded))
                            .foregroundStyle(PatientTheme.text)
                        Text("\(PatientFormat.displayDate(appointment.date)) · \(PatientFormat.displayTime(appointment.time)) · \(appointment.code)")
                            .font(.caption)
                            .foregroundStyle(PatientTheme.secondaryText)
                    }
                    PatientInputField(label: "Lý do hủy (không bắt buộc)", icon: "text.bubble.fill") {
                        TextField("Nhập lý do", text: $reason)
                    }
                    if let errorMessage {
                        Text(errorMessage).font(.caption).foregroundStyle(PatientTheme.red)
                    }
                    PatientActionButton(title: "Xác nhận hủy", icon: "xmark.circle.fill", isLoading: isSubmitting, color: PatientTheme.red) {
                        Task {
                            isSubmitting = true
                            do {
                                try await onConfirm(reason.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Bệnh nhân hủy qua ứng dụng" : reason)
                                dismiss()
                            } catch {
                                errorMessage = error.localizedDescription
                            }
                            isSubmitting = false
                        }
                    }
                    Button("Giữ lịch hẹn") { dismiss() }
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(PatientTheme.secondaryText)
                        .frame(maxWidth: .infinity)
                    Spacer(minLength: 0)
                }
                .padding(22)
            }
            .toolbar { ToolbarItem(placement: .topBarTrailing) { Button("Đóng") { dismiss() } } }
        }
    }
}
