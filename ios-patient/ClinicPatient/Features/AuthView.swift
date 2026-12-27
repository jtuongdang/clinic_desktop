import SwiftUI

struct AuthView: View {
    @EnvironmentObject private var session: SessionStore
    @State private var isRegistering = false
    @State private var fullName = ""
    @State private var phone = ""
    @State private var password = ""
    @State private var confirmPassword = ""
    @State private var email = ""
    @State private var birthDate = Calendar.current.date(byAdding: .year, value: -25, to: Date()) ?? Date()
    @State private var gender = "Nam"
    @State private var isLoading = false
    @State private var isPasswordVisible = false
    @State private var errorMessage: String?

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 22) {
                    header
                    formCard
                    footer
                }
                .padding(.horizontal, 20)
                .padding(.top, 24)
                .padding(.bottom, 30)
                .frame(maxWidth: 520)
                .frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
        }
    }

    private var header: some View {
        VStack(spacing: 11) {
            Image("AppLogo")
                .resizable()
                .scaledToFit()
                .frame(width: 82, height: 82)
                .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                .shadow(color: PatientTheme.primary.opacity(0.22), radius: 12, x: 0, y: 5)
            Text("AnCare")
                .font(.system(size: 28, weight: .bold, design: .rounded))
                .foregroundStyle(PatientTheme.primary)
            Text("Chăm sóc tận tâm • Trọn vẹn an tâm")
                .font(.subheadline.weight(.medium))
                .foregroundStyle(PatientTheme.secondaryText)
        }
        .padding(.bottom, 2)
    }

    private var formCard: some View {
        VStack(alignment: .leading, spacing: 17) {
            VStack(alignment: .leading, spacing: 4) {
                Text(isRegistering ? "Tạo tài khoản bệnh nhân" : "Đăng nhập tài khoản")
                    .font(.system(size: 20, weight: .bold, design: .rounded))
                    .foregroundStyle(PatientTheme.text)
                Text(isRegistering ? "Dùng số điện thoại để liên kết hồ sơ tại phòng khám." : "Đăng nhập để đặt lịch và xem hồ sơ khám của bạn.")
                    .font(.caption)
                    .foregroundStyle(PatientTheme.secondaryText)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if isRegistering {
                PatientInputField(label: "Họ và tên", icon: "person.fill") {
                    TextField("Nhập họ và tên", text: $fullName)
                        .textContentType(.name)
                        .textInputAutocapitalization(.words)
                }
            }

            PatientInputField(label: "Số điện thoại", icon: "phone.fill") {
                TextField("0912 345 678", text: $phone)
                    .keyboardType(.phonePad)
                    .textContentType(.telephoneNumber)
            }

            PatientInputField(label: "Mật khẩu", icon: "lock.fill") {
                HStack {
                    Group {
                        if isPasswordVisible {
                            TextField("Nhập mật khẩu", text: $password)
                        } else {
                            SecureField("Nhập mật khẩu", text: $password)
                        }
                    }
                    .textContentType(isRegistering ? .newPassword : .password)
                    Button { isPasswordVisible.toggle() } label: {
                        Image(systemName: isPasswordVisible ? "eye.slash" : "eye")
                            .foregroundStyle(PatientTheme.secondaryText)
                    }
                    .buttonStyle(.plain)
                }
            }

            if isRegistering {
                PatientInputField(label: "Xác nhận mật khẩu", icon: "lock.shield.fill") {
                    SecureField("Nhập lại mật khẩu", text: $confirmPassword)
                        .textContentType(.newPassword)
                }

                PatientInputField(label: "Email (không bắt buộc)", icon: "envelope.fill") {
                    TextField("email@example.com", text: $email)
                        .keyboardType(.emailAddress)
                        .textContentType(.emailAddress)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }

                VStack(alignment: .leading, spacing: 8) {
                    Text("Ngày sinh và giới tính")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(PatientTheme.secondaryText)
                    HStack(spacing: 12) {
                        DatePicker("", selection: $birthDate, in: ...Date(), displayedComponents: .date)
                            .labelsHidden()
                            .environment(\.locale, Locale(identifier: "vi_VN"))
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Picker("Giới tính", selection: $gender) {
                            Text("Nam").tag("Nam")
                            Text("Nữ").tag("Nữ")
                            Text("Khác").tag("Khác")
                        }
                        .pickerStyle(.menu)
                        .tint(PatientTheme.primary)
                    }
                    .padding(.horizontal, 12)
                    .frame(minHeight: 48)
                    .background(.white, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(PatientTheme.border, lineWidth: 1))
                }
            }

            if let errorMessage {
                Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                    .font(.caption)
                    .foregroundStyle(PatientTheme.red)
                    .padding(11)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(PatientTheme.redSoft.opacity(0.7), in: RoundedRectangle(cornerRadius: 10))
            }

            PatientActionButton(title: isRegistering ? "Tạo tài khoản" : "Đăng nhập",
                                icon: isRegistering ? "checkmark.circle.fill" : "arrow.right",
                                isLoading: isLoading) {
                Task { await submit() }
            }
            .padding(.top, 2)
        }
        .patientCard(padding: 20, radius: 20)
    }

    private var footer: some View {
        HStack(spacing: 5) {
            Text(isRegistering ? "Đã có tài khoản?" : "Chưa có tài khoản bệnh nhân?")
                .foregroundStyle(PatientTheme.secondaryText)
            Button(isRegistering ? "Đăng nhập" : "Đăng ký ngay") {
                withAnimation(.easeInOut(duration: 0.2)) {
                    isRegistering.toggle()
                    errorMessage = nil
                    password = ""
                    confirmPassword = ""
                }
            }
            .fontWeight(.bold)
            .foregroundStyle(PatientTheme.primary)
        }
        .font(.footnote)
        .padding(.bottom, 12)
    }

    private func submit() async {
        errorMessage = nil
        let cleanPhone = phone.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanPhone.isEmpty, !password.isEmpty else {
            errorMessage = "Vui lòng nhập số điện thoại và mật khẩu."
            return
        }
        if isRegistering {
            guard !fullName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                errorMessage = "Vui lòng nhập họ và tên."
                return
            }
            guard password.count >= 6 else {
                errorMessage = "Mật khẩu cần tối thiểu 6 ký tự."
                return
            }
            guard password == confirmPassword else {
                errorMessage = "Mật khẩu xác nhận chưa khớp."
                return
            }
        }

        isLoading = true
        defer { isLoading = false }
        do {
            if isRegistering {
                try await session.register(RegisterRequest(
                    fullName: fullName.trimmingCharacters(in: .whitespacesAndNewlines),
                    phone: cleanPhone,
                    password: password,
                    birthDate: PatientFormat.isoDate(birthDate),
                    gender: gender,
                    email: email.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : email.trimmingCharacters(in: .whitespacesAndNewlines)
                ))
            } else {
                try await session.signIn(phone: cleanPhone, password: password)
            }
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}
