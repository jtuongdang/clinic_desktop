import SwiftUI

struct ProfileView: View {
    @EnvironmentObject private var session: SessionStore
    @State private var fullName = ""
    @State private var email = ""
    @State private var birthDate = Date()
    @State private var gender = "Nam"
    @State private var isSaving = false
    @State private var showingSaved = false
    @State private var showingSignOut = false
    @State private var errorMessage: String?

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 15) {
                    profileHeader
                    personalDetails
                    securityNote
                    if let errorMessage {
                        Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                            .font(.caption)
                            .foregroundStyle(PatientTheme.red)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(12)
                            .background(PatientTheme.redSoft, in: RoundedRectangle(cornerRadius: 12))
                    }
                    PatientActionButton(title: "Lưu hồ sơ", icon: "checkmark.circle.fill", isLoading: isSaving, disabled: fullName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty) {
                        Task { await save() }
                    }
                    Button { showingSignOut = true } label: {
                        Label("Đăng xuất", systemImage: "rectangle.portrait.and.arrow.right")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(PatientTheme.red)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                    }
                }
                .padding(18)
                .frame(maxWidth: 560)
                .frame(maxWidth: .infinity)
            }
        }
        .navigationTitle("Cá nhân")
        .navigationBarTitleDisplayMode(.inline)
        .task { loadPatient() }
        .alert("Đã lưu hồ sơ", isPresented: $showingSaved) {
            Button("Đóng", role: .cancel) { }
        } message: {
            Text("Thông tin cá nhân của bạn đã được cập nhật.")
        }
        .confirmationDialog("Đăng xuất khỏi ứng dụng?", isPresented: $showingSignOut, titleVisibility: .visible) {
            Button("Đăng xuất", role: .destructive) { session.signOut() }
            Button("Ở lại", role: .cancel) { }
        }
    }

    private var profileHeader: some View {
        VStack(spacing: 12) {
            ZStack {
                Circle().fill(LinearGradient(colors: [PatientTheme.primary, PatientTheme.primaryDark], startPoint: .topLeading, endPoint: .bottomTrailing))
                Text(String(session.patient?.fullName.prefix(1) ?? "A").uppercased())
                    .font(.system(size: 30, weight: .bold, design: .rounded))
                    .foregroundStyle(.white)
            }
            .frame(width: 82, height: 82)
            .shadow(color: PatientTheme.primary.opacity(0.2), radius: 8, x: 0, y: 4)
            Text(session.patient?.fullName ?? "Hồ sơ bệnh nhân")
                .font(.system(size: 20, weight: .bold, design: .rounded))
                .foregroundStyle(PatientTheme.text)
            if let code = session.patient?.patientCode, !code.isEmpty {
                Text("Mã bệnh nhân  •  \(code)")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(PatientTheme.primary)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(PatientTheme.primarySoft, in: Capsule())
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 19)
        .patientCard(padding: 17, radius: 19)
    }

    private var personalDetails: some View {
        VStack(alignment: .leading, spacing: 14) {
            PatientSectionTitle(title: "Thông tin cá nhân")
            PatientInputField(label: "Họ và tên", icon: "person.fill") {
                TextField("Họ và tên", text: $fullName)
                    .textContentType(.name)
                    .textInputAutocapitalization(.words)
            }
            PatientInputField(label: "Email", icon: "envelope.fill") {
                TextField("Email (không bắt buộc)", text: $email)
                    .keyboardType(.emailAddress)
                    .textContentType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            }
            VStack(alignment: .leading, spacing: 7) {
                Text("Số điện thoại")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(PatientTheme.secondaryText)
                Label(session.patient?.phone ?? "", systemImage: "phone.fill")
                    .font(.system(size: 15))
                    .foregroundStyle(PatientTheme.secondaryText)
                    .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                    .padding(.horizontal, 13)
                    .background(PatientTheme.background, in: RoundedRectangle(cornerRadius: 12))
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(PatientTheme.border, lineWidth: 1))
            }
            VStack(alignment: .leading, spacing: 7) {
                Text("Ngày sinh")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(PatientTheme.secondaryText)
                DatePicker("", selection: $birthDate, in: ...Date(), displayedComponents: .date)
                    .labelsHidden()
                    .environment(\.locale, Locale(identifier: "vi_VN"))
                    .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                    .padding(.horizontal, 13)
                    .background(.white, in: RoundedRectangle(cornerRadius: 12))
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(PatientTheme.border, lineWidth: 1))
            }
            VStack(alignment: .leading, spacing: 7) {
                Text("Giới tính")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(PatientTheme.secondaryText)
                Picker("Giới tính", selection: $gender) {
                    Text("Nam").tag("Nam")
                    Text("Nữ").tag("Nữ")
                    Text("Khác").tag("Khác")
                }
                .pickerStyle(.segmented)
            }
        }
        .patientCard(padding: 16, radius: 18)
    }

    private var securityNote: some View {
        Label("Số điện thoại dùng để đăng nhập và chưa thể thay đổi trong ứng dụng.", systemImage: "lock.fill")
            .font(.caption)
            .foregroundStyle(PatientTheme.secondaryText)
            .lineSpacing(2)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(13)
            .background(.white, in: RoundedRectangle(cornerRadius: 13))
    }

    private func loadPatient() {
        guard let patient = session.patient else { return }
        fullName = patient.fullName
        email = patient.email ?? ""
        gender = patient.gender
        if let date = PatientFormat.parseDate(patient.birthDate) { birthDate = date }
    }

    private func save() async {
        isSaving = true
        errorMessage = nil
        let request = ProfileUpdateRequest(
            fullName: fullName.trimmingCharacters(in: .whitespacesAndNewlines),
            email: email.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : email.trimmingCharacters(in: .whitespacesAndNewlines),
            birthDate: PatientFormat.isoDate(birthDate),
            gender: gender
        )
        do {
            try await session.saveProfile(request)
            showingSaved = true
        } catch { errorMessage = error.localizedDescription }
        isSaving = false
    }
}
