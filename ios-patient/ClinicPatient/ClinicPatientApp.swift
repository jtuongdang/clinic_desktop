import SwiftUI

@main
struct ClinicPatientApp: App {
    @StateObject private var session = SessionStore()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(session)
                .tint(PatientTheme.primary)
        }
    }
}

@MainActor
final class SessionStore: ObservableObject {
    @Published private(set) var token: String?
    @Published private(set) var patient: Patient?
    @Published private(set) var isRestoring = false
    let api = ClinicAPI()

    init() {
        token = TokenStore.read()
        if let token {
            isRestoring = true
            Task {
                do { patient = try await api.profile(token: token) }
                catch { signOut() }
                isRestoring = false
            }
        }
    }

    var isSignedIn: Bool { token != nil && patient != nil }

    func signIn(phone: String, password: String) async throws {
        let response = try await api.login(phone: phone, password: password)
        TokenStore.save(response.token)
        token = response.token
        patient = response.patient
    }

    func register(_ request: RegisterRequest) async throws {
        let response = try await api.register(request)
        TokenStore.save(response.token)
        token = response.token
        patient = response.patient
    }

    func saveProfile(_ request: ProfileUpdateRequest) async throws {
        guard let token else { throw ClinicAPIError.unauthorized }
        patient = try await api.updateProfile(request, token: token)
    }

    func signOut() {
        TokenStore.clear()
        token = nil
        patient = nil
    }
}

struct RootView: View {
    @EnvironmentObject private var session: SessionStore

    var body: some View {
        Group {
            if session.isRestoring {
                ZStack {
                    PatientTheme.background.ignoresSafeArea()
                    VStack(spacing: 14) {
                        ProgressView().tint(PatientTheme.primary)
                        Text("Đang tải hồ sơ của bạn…")
                            .font(.subheadline.weight(.medium))
                            .foregroundStyle(PatientTheme.secondaryText)
                    }
                }
            } else if session.isSignedIn {
                PatientTabs()
            } else {
                AuthView()
            }
        }
        .animation(.easeInOut(duration: 0.22), value: session.isSignedIn)
    }
}

struct PatientTabs: View {
    @State private var selectedTab = 0

    var body: some View {
        TabView(selection: $selectedTab) {
            NavigationStack { DashboardView(selectedTab: $selectedTab) }
                .tabItem { Label("Trang chủ", systemImage: selectedTab == 0 ? "house.fill" : "house") }
                .tag(0)
            NavigationStack { BookingView() }
                .tabItem { Label("Đặt khám", systemImage: selectedTab == 1 ? "calendar.badge.plus" : "calendar") }
                .tag(1)
            NavigationStack { AppointmentsView() }
                .tabItem { Label("Lịch hẹn", systemImage: selectedTab == 2 ? "clock.badge.checkmark.fill" : "clock") }
                .tag(2)
            NavigationStack { VisitsView() }
                .tabItem { Label("Sổ y bạ", systemImage: selectedTab == 3 ? "doc.text.image.fill" : "doc.text.image") }
                .tag(3)
            NavigationStack { ProfileView() }
                .tabItem { Label("Cá nhân", systemImage: selectedTab == 4 ? "person.crop.circle.fill" : "person.crop.circle") }
                .tag(4)
        }
        .toolbarBackground(.white, for: .tabBar)
        .toolbarBackground(.visible, for: .tabBar)
    }
}

enum PatientTheme {
    static let primary = Color(red: 2.0 / 255.0, green: 132.0 / 255.0, blue: 199.0 / 255.0)
    static let primaryDark = Color(red: 3.0 / 255.0, green: 105.0 / 255.0, blue: 161.0 / 255.0)
    static let primarySoft = Color(red: 224.0 / 255.0, green: 242.0 / 255.0, blue: 254.0 / 255.0)
    static let green = Color(red: 5.0 / 255.0, green: 150.0 / 255.0, blue: 105.0 / 255.0)
    static let greenSoft = Color(red: 209.0 / 255.0, green: 250.0 / 255.0, blue: 229.0 / 255.0)
    static let amber = Color(red: 217.0 / 255.0, green: 119.0 / 255.0, blue: 6.0 / 255.0)
    static let amberSoft = Color(red: 254.0 / 255.0, green: 243.0 / 255.0, blue: 199.0 / 255.0)
    static let red = Color(red: 225.0 / 255.0, green: 29.0 / 255.0, blue: 72.0 / 255.0)
    static let redSoft = Color(red: 255.0 / 255.0, green: 228.0 / 255.0, blue: 230.0 / 255.0)
    static let background = Color(red: 248.0 / 255.0, green: 250.0 / 255.0, blue: 252.0 / 255.0)
    static let text = Color(red: 15.0 / 255.0, green: 23.0 / 255.0, blue: 42.0 / 255.0)
    static let secondaryText = Color(red: 100.0 / 255.0, green: 116.0 / 255.0, blue: 139.0 / 255.0)
    static let border = Color(red: 226.0 / 255.0, green: 232.0 / 255.0, blue: 240.0 / 255.0)
}

extension View {
    func patientCard(padding: CGFloat = 16, radius: CGFloat = 18) -> some View {
        self
            .padding(padding)
            .background(.white, in: RoundedRectangle(cornerRadius: radius, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: radius, style: .continuous).stroke(PatientTheme.border, lineWidth: 0.8))
            .shadow(color: .black.opacity(0.035), radius: 8, x: 0, y: 3)
    }
}

struct PatientSectionTitle: View {
    let title: String
    var actionTitle: String? = nil
    var action: (() -> Void)? = nil

    var body: some View {
        HStack {
            Text(title)
                .font(.system(size: 18, weight: .bold, design: .rounded))
                .foregroundStyle(PatientTheme.text)
            Spacer()
            if let actionTitle, let action {
                Button(actionTitle, action: action)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(PatientTheme.primary)
            }
        }
    }
}

struct PatientActionButton: View {
    let title: String
    var icon: String? = nil
    var isLoading = false
    var disabled = false
    var color: Color = PatientTheme.primary
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 9) {
                if isLoading { ProgressView().tint(.white) }
                else if let icon { Image(systemName: icon).fontWeight(.semibold) }
                Text(title).font(.system(size: 15, weight: .semibold))
            }
            .frame(maxWidth: .infinity)
            .frame(height: 50)
            .foregroundStyle(.white)
            .background(disabled ? PatientTheme.secondaryText.opacity(0.35) : color,
                        in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .shadow(color: color.opacity(disabled ? 0 : 0.22), radius: 7, x: 0, y: 3)
        }
        .buttonStyle(.plain)
        .disabled(disabled || isLoading)
    }
}

struct PatientStatusBadge: View {
    let status: String

    private var title: String { PatientFormat.appointmentStatus(status) }
    private var foreground: Color {
        switch status.uppercased() {
        case "CANCELLED", "DA_HUY": return PatientTheme.red
        case "PENDING", "CHO_XAC_NHAN": return PatientTheme.amber
        default: return PatientTheme.green
        }
    }
    private var background: Color {
        switch status.uppercased() {
        case "CANCELLED", "DA_HUY": return PatientTheme.redSoft
        case "PENDING", "CHO_XAC_NHAN": return PatientTheme.amberSoft
        default: return PatientTheme.greenSoft
        }
    }

    var body: some View {
        Text(title)
            .font(.system(size: 11, weight: .semibold))
            .foregroundStyle(foreground)
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(background, in: Capsule())
    }
}

struct PatientInputField<Content: View>: View {
    let label: String
    let icon: String
    @ViewBuilder var content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 7) {
            Text(label)
                .font(.caption.weight(.medium))
                .foregroundStyle(PatientTheme.secondaryText)
            HStack(spacing: 11) {
                Image(systemName: icon)
                    .font(.system(size: 15, weight: .medium))
                    .foregroundStyle(PatientTheme.primary)
                    .frame(width: 20)
                content()
                    .font(.system(size: 15))
                    .foregroundStyle(PatientTheme.text)
            }
            .padding(.horizontal, 13)
            .frame(minHeight: 48)
            .background(.white, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(PatientTheme.border, lineWidth: 1))
        }
    }
}

struct PatientEmptyState: View {
    let icon: String
    let title: String
    let message: String
    var actionTitle: String? = nil
    var action: (() -> Void)? = nil

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: icon)
                .font(.system(size: 34, weight: .light))
                .foregroundStyle(PatientTheme.primary.opacity(0.72))
                .padding(17)
                .background(PatientTheme.primarySoft, in: Circle())
            Text(title).font(.headline).foregroundStyle(PatientTheme.text)
            Text(message)
                .font(.subheadline)
                .foregroundStyle(PatientTheme.secondaryText)
                .multilineTextAlignment(.center)
            if let actionTitle, let action {
                Button(actionTitle, action: action)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(PatientTheme.primary)
                    .padding(.top, 2)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 28)
        .padding(.horizontal, 18)
    }
}

enum PatientFormat {
    private static func formatter(_ pattern: String) -> DateFormatter {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "vi_VN")
        formatter.timeZone = TimeZone(identifier: "Asia/Ho_Chi_Minh")
        formatter.dateFormat = pattern
        return formatter
    }

    static func isoDate(_ value: Date) -> String { formatter("yyyy-MM-dd").string(from: value) }
    static func parseDate(_ value: String) -> Date? {
        let raw = String(value.prefix(10))
        return formatter("yyyy-MM-dd").date(from: raw)
    }
    static func displayDate(_ value: String) -> String {
        guard let date = parseDate(value) else { return value.isEmpty ? "--" : value }
        return formatter("dd/MM/yyyy").string(from: date)
    }
    static func displayTime(_ value: String) -> String {
        guard value.count >= 5 else { return value }
        return String(value.prefix(5))
    }
    static func isAppointmentInFuture(date: String, time: String) -> Bool {
        let value = "\(String(date.prefix(10))) \(displayTime(time))"
        return formatter("yyyy-MM-dd HH:mm").date(from: value).map { $0 > Date() } ?? false
    }
    static func appointmentStatus(_ value: String) -> String {
        switch value.uppercased() {
        case "PENDING", "CHO_XAC_NHAN": return "Chờ xác nhận"
        case "CONFIRMED", "DA_XAC_NHAN": return "Đã xác nhận"
        case "CANCELLED", "DA_HUY": return "Đã hủy"
        default: return value.replacingOccurrences(of: "_", with: " ")
        }
    }
    static func visitStatus(_ value: String) -> String {
        switch value.uppercased() {
        case "CHO_KHAM": return "Chờ khám"
        case "DANG_KHAM": return "Đang khám"
        case "HOAN_THANH", "DA_KHAM": return "Đã khám"
        default: return value.isEmpty ? "Đang cập nhật" : value.replacingOccurrences(of: "_", with: " ")
        }
    }
}
