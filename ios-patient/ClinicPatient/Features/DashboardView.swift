import SwiftUI

struct DashboardView: View {
    @EnvironmentObject private var session: SessionStore
    @Binding var selectedTab: Int
    @State private var appointments: [Appointment] = []
    @State private var departments: [Department] = []
    @State private var doctors: [Doctor] = []
    @State private var isLoading = true
    @State private var errorMessage: String?
    @State private var showNotice = false

    private var upcomingAppointment: Appointment? {
        return appointments
            .filter { PatientFormat.isAppointmentInFuture(date: $0.date, time: $0.time) && !["CANCELLED", "DA_HUY"].contains($0.status.uppercased()) }
            .sorted { ($0.date + $0.time) < ($1.date + $1.time) }
            .first
    }

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 22) {
                    header
                    if let errorMessage {
                        Text(errorMessage)
                            .font(.caption)
                            .foregroundStyle(PatientTheme.red)
                            .padding(.horizontal, 20)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    if let appointment = upcomingAppointment {
                        upcomingCard(appointment)
                    } else {
                        bookingBanner
                    }
                    quickActions
                    specialtiesSection
                    if !doctors.isEmpty { doctorsSection }
                    clinicNote
                }
                .padding(.top, 12)
                .padding(.bottom, 28)
            }
            .refreshable { await loadDashboard() }
        }
        .navigationBarHidden(true)
        .task { await loadDashboard() }
        .alert("Lịch khám sắp tới", isPresented: $showNotice) {
            Button("Đóng", role: .cancel) { }
        } message: {
            if let appointment = upcomingAppointment {
                Text("Bạn có lịch khám ngày \(PatientFormat.displayDate(appointment.date)) lúc \(PatientFormat.displayTime(appointment.time)). Mã lịch: \(appointment.code).")
            } else {
                Text("Bạn chưa có lịch khám sắp tới.")
            }
        }
    }

    private var header: some View {
        HStack(spacing: 13) {
            ZStack {
                Circle().fill(LinearGradient(colors: [PatientTheme.primary, PatientTheme.primaryDark], startPoint: .topLeading, endPoint: .bottomTrailing))
                Text(String(session.patient?.fullName.prefix(1) ?? "A").uppercased())
                    .font(.system(size: 21, weight: .bold, design: .rounded))
                    .foregroundStyle(.white)
            }
            .frame(width: 52, height: 52)
            .shadow(color: PatientTheme.primary.opacity(0.22), radius: 6, x: 0, y: 3)

            VStack(alignment: .leading, spacing: 3) {
                Text("Xin chào,").font(.caption).foregroundStyle(PatientTheme.secondaryText)
                Text(session.patient?.fullName ?? "Bệnh nhân")
                    .font(.system(size: 17, weight: .bold, design: .rounded))
                    .foregroundStyle(PatientTheme.text)
                    .lineLimit(1)
                if let code = session.patient?.patientCode, !code.isEmpty {
                    Text("Mã BN: \(code)").font(.system(size: 11, weight: .semibold)).foregroundStyle(PatientTheme.primary)
                }
            }
            Spacer(minLength: 8)
            Button { showNotice = true } label: {
                Image(systemName: "bell.fill")
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(PatientTheme.text)
                    .frame(width: 42, height: 42)
                    .background(.white, in: Circle())
                    .shadow(color: .black.opacity(0.05), radius: 5, x: 0, y: 2)
                    .overlay(alignment: .topTrailing) {
                        if upcomingAppointment != nil {
                            Circle().fill(PatientTheme.red).frame(width: 9, height: 9).offset(x: -1, y: 1)
                        }
                    }
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Thông tin lịch khám")
        }
        .padding(.horizontal, 20)
    }

    private func upcomingCard(_ appointment: Appointment) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Label("LỊCH KHÁM SẮP TỚI", systemImage: "calendar.badge.clock")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(PatientTheme.green)
                Spacer()
                PatientStatusBadge(status: appointment.status)
            }
            Rectangle().fill(PatientTheme.border).frame(height: 1)
            HStack(spacing: 14) {
                VStack(spacing: 5) {
                    Image(systemName: "calendar")
                        .font(.title3)
                        .foregroundStyle(PatientTheme.primary)
                    Text(PatientFormat.displayDate(appointment.date))
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundStyle(PatientTheme.text)
                    Text(PatientFormat.displayTime(appointment.time))
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(PatientTheme.primaryDark)
                }
                .padding(11)
                .background(PatientTheme.primarySoft.opacity(0.65), in: RoundedRectangle(cornerRadius: 13))
                VStack(alignment: .leading, spacing: 5) {
                    Text(appointment.doctorName ?? "Bác sĩ phòng khám")
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(PatientTheme.text)
                    Text(appointment.departmentName ?? "Chuyên khoa")
                        .font(.subheadline)
                        .foregroundStyle(PatientTheme.secondaryText)
                    Text("Mã lịch: \(appointment.code)")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(PatientTheme.primary)
                }
                Spacer(minLength: 0)
            }
            Button { selectedTab = 2 } label: {
                HStack(spacing: 8) {
                    Image(systemName: "list.bullet.rectangle")
                    Text("Xem chi tiết lịch hẹn")
                }
                .font(.subheadline.weight(.semibold))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 11)
                .foregroundStyle(.white)
                .background(PatientTheme.primary, in: RoundedRectangle(cornerRadius: 11))
            }
            .buttonStyle(.plain)
        }
        .patientCard(padding: 16, radius: 18)
        .padding(.horizontal, 20)
    }

    private var bookingBanner: some View {
        HStack(spacing: 14) {
            VStack(alignment: .leading, spacing: 8) {
                Text("Bạn cần khám bệnh?")
                    .font(.system(size: 18, weight: .bold, design: .rounded))
                    .foregroundStyle(.white)
                Text("Chọn chuyên khoa, bác sĩ và giờ khám trong vài thao tác.")
                    .font(.caption)
                    .foregroundStyle(.white.opacity(0.9))
                    .fixedSize(horizontal: false, vertical: true)
                Button { selectedTab = 1 } label: {
                    Text("Đặt lịch ngay")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(PatientTheme.primary)
                        .padding(.horizontal, 15)
                        .padding(.vertical, 8)
                        .background(.white, in: Capsule())
                }
                .buttonStyle(.plain)
            }
            Spacer(minLength: 0)
            Image(systemName: "calendar.badge.clock")
                .font(.system(size: 43, weight: .light))
                .foregroundStyle(.white.opacity(0.88))
        }
        .padding(18)
        .background(LinearGradient(colors: [PatientTheme.primary, PatientTheme.primaryDark], startPoint: .topLeading, endPoint: .bottomTrailing), in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .shadow(color: PatientTheme.primary.opacity(0.2), radius: 8, x: 0, y: 4)
        .padding(.horizontal, 20)
    }

    private var quickActions: some View {
        VStack(alignment: .leading, spacing: 12) {
            PatientSectionTitle(title: "Dịch vụ y tế")
            HStack(spacing: 10) {
                QuickActionTile(title: "Đặt lịch", icon: "calendar.badge.plus", color: PatientTheme.primary) { selectedTab = 1 }
                QuickActionTile(title: "Lịch hẹn", icon: "clock.badge.checkmark", color: PatientTheme.green) { selectedTab = 2 }
                QuickActionTile(title: "Sổ y bạ", icon: "doc.text.image.fill", color: Color(red: 0.55, green: 0.36, blue: 0.86)) { selectedTab = 3 }
                QuickActionTile(title: "Hồ sơ", icon: "person.text.rectangle.fill", color: PatientTheme.amber) { selectedTab = 4 }
            }
        }
        .padding(.horizontal, 20)
    }

    private var specialtiesSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            PatientSectionTitle(title: "Chuyên khoa khám", actionTitle: "Đặt khám") { selectedTab = 1 }
                .padding(.horizontal, 20)
            if departments.isEmpty && isLoading {
                ProgressView().frame(maxWidth: .infinity).padding(.vertical, 18)
            } else if departments.isEmpty {
                Text("Danh mục chuyên khoa chưa tải được.")
                    .font(.caption).foregroundStyle(PatientTheme.secondaryText).padding(.horizontal, 20)
            } else {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 12) {
                        ForEach(departments) { department in
                            Button { selectedTab = 1 } label: {
                                VStack(spacing: 9) {
                                    Image(systemName: "cross.case.fill")
                                        .font(.system(size: 21))
                                        .foregroundStyle(PatientTheme.primary)
                                        .frame(width: 50, height: 50)
                                        .background(PatientTheme.primarySoft, in: Circle())
                                    Text(department.name)
                                        .font(.caption.weight(.semibold))
                                        .foregroundStyle(PatientTheme.text)
                                        .multilineTextAlignment(.center)
                                        .lineLimit(2)
                                        .frame(width: 92, height: 32)
                                }
                                .padding(12)
                                .background(.white, in: RoundedRectangle(cornerRadius: 15))
                                .shadow(color: .black.opacity(0.04), radius: 5, x: 0, y: 2)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.vertical, 2)
                }
            }
        }
    }

    private var doctorsSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            PatientSectionTitle(title: "Đội ngũ bác sĩ", actionTitle: "Đặt khám") { selectedTab = 1 }
                .padding(.horizontal, 20)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(doctors.prefix(8)) { doctor in
                        VStack(spacing: 8) {
                            Image(systemName: "person.fill")
                                .font(.system(size: 25))
                                .foregroundStyle(.white)
                                .frame(width: 52, height: 52)
                                .background(LinearGradient(colors: [PatientTheme.green.opacity(0.75), PatientTheme.green], startPoint: .topLeading, endPoint: .bottomTrailing), in: Circle())
                            Text("\(doctor.title ?? "BS.") \(doctor.name)")
                                .font(.caption.weight(.bold))
                                .foregroundStyle(PatientTheme.text)
                                .lineLimit(1)
                            Text(doctor.focus ?? departments.first(where: { $0.id == doctor.departmentId })?.name ?? "Bác sĩ")
                                .font(.system(size: 10))
                                .foregroundStyle(PatientTheme.secondaryText)
                                .lineLimit(1)
                        }
                        .frame(width: 125)
                        .padding(12)
                        .background(.white, in: RoundedRectangle(cornerRadius: 15))
                    }
                }
                .padding(.horizontal, 20)
            }
        }
    }

    private var clinicNote: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: "info.circle.fill")
                .font(.title3)
                .foregroundStyle(PatientTheme.green)
            VStack(alignment: .leading, spacing: 4) {
                Text("Trước khi đến khám")
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(PatientTheme.text)
                Text("Vui lòng đến quầy tiếp đón và cung cấp mã lịch hẹn để nhân viên hỗ trợ.")
                    .font(.caption)
                    .foregroundStyle(PatientTheme.secondaryText)
                    .lineSpacing(2)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .patientCard(padding: 15, radius: 16)
        .padding(.horizontal, 20)
    }

    private func loadDashboard() async {
        isLoading = true
        errorMessage = nil
        do {
            async let loadedDepartments = session.api.departments()
            async let loadedDoctors = session.api.doctors()
            departments = try await loadedDepartments
            doctors = try await loadedDoctors
            if let token = session.token {
                appointments = try await session.api.appointments(token: token)
            }
        } catch { errorMessage = error.localizedDescription }
        isLoading = false
    }
}

private struct QuickActionTile: View {
    let title: String
    let icon: String
    let color: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 7) {
                Image(systemName: icon)
                    .font(.system(size: 20, weight: .medium))
                    .foregroundStyle(color)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(color.opacity(0.11), in: RoundedRectangle(cornerRadius: 13))
                Text(title)
                    .font(.system(size: 10, weight: .medium))
                    .foregroundStyle(PatientTheme.text)
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
    }
}
