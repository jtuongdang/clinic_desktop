import SwiftUI

struct BookingView: View {
    @EnvironmentObject private var session: SessionStore
    @State private var step = 0
    @State private var departments: [Department] = []
    @State private var doctors: [Doctor] = []
    @State private var selectedDepartmentID = ""
    @State private var selectedDoctorID = ""
    @State private var selectedDate = Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date()
    @State private var slots: [Slot] = []
    @State private var selectedTime = ""
    @State private var reason = ""
    @State private var useInsurance = false
    @State private var insuranceNumber = ""
    @State private var isLoading = false
    @State private var isLoadingSlots = false
    @State private var isSubmitting = false
    @State private var errorMessage: String?
    @State private var bookingResult: Appointment?

    private let steps = ["Chuyên khoa", "Bác sĩ", "Thời gian", "Xác nhận"]
    private var selectedDepartment: Department? { departments.first { $0.id == selectedDepartmentID } }
    private var selectedDoctor: Doctor? { doctors.first { $0.id == selectedDoctorID } }
    private var filteredDoctors: [Doctor] { doctors.filter { $0.departmentId == selectedDepartmentID } }

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            if let bookingResult {
                successView(bookingResult)
            } else {
                VStack(spacing: 0) {
                    stepIndicator
                    Rectangle().fill(PatientTheme.border).frame(height: 1)
                    ScrollView(showsIndicators: false) {
                        VStack(alignment: .leading, spacing: 18) {
                            switch step {
                            case 0: departmentStep
                            case 1: doctorStep
                            case 2: timeStep
                            default: confirmStep
                            }
                            if let errorMessage {
                                Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                                    .font(.caption)
                                    .foregroundStyle(PatientTheme.red)
                                    .padding(12)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .background(PatientTheme.redSoft, in: RoundedRectangle(cornerRadius: 12))
                            }
                        }
                        .padding(20)
                        .frame(maxWidth: 620)
                        .frame(maxWidth: .infinity)
                    }
                    bottomBar
                }
            }
        }
        .navigationTitle("Đặt lịch khám")
        .navigationBarTitleDisplayMode(.inline)
        .task { await loadInitialData() }
        .onChange(of: selectedDepartmentID) { _, _ in
            selectedDoctorID = ""
            slots = []
            selectedTime = ""
            errorMessage = nil
        }
        .onChange(of: selectedDoctorID) { _, _ in
            slots = []
            selectedTime = ""
        }
        .onChange(of: selectedDate) { _, _ in
            selectedTime = ""
            if step == 2 { Task { await loadSlots() } }
        }
        .onChange(of: step) { _, newStep in
            errorMessage = nil
            if newStep == 2 { Task { await loadSlots() } }
        }
    }

    private var stepIndicator: some View {
        HStack(spacing: 0) {
            ForEach(steps.indices, id: \.self) { index in
                VStack(spacing: 5) {
                    ZStack {
                        Circle()
                            .fill(index <= step ? PatientTheme.primary : PatientTheme.border)
                            .frame(width: 29, height: 29)
                        if index < step {
                            Image(systemName: "checkmark").font(.system(size: 11, weight: .bold)).foregroundStyle(.white)
                        } else {
                            Text("\(index + 1)").font(.system(size: 12, weight: .bold)).foregroundStyle(index == step ? .white : PatientTheme.secondaryText)
                        }
                    }
                    Text(steps[index])
                        .font(.system(size: 9, weight: index == step ? .bold : .medium))
                        .foregroundStyle(index <= step ? PatientTheme.primary : PatientTheme.secondaryText)
                        .lineLimit(1)
                }
                .frame(maxWidth: .infinity)
                if index < steps.count - 1 {
                    Rectangle()
                        .fill(index < step ? PatientTheme.primary : PatientTheme.border)
                        .frame(height: 2)
                        .padding(.horizontal, -8)
                        .padding(.bottom, 15)
                }
            }
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 12)
        .background(.white)
    }

    private var departmentStep: some View {
        VStack(alignment: .leading, spacing: 15) {
            stepHeading("Chọn chuyên khoa", detail: "Chọn khoa phù hợp với nhu cầu khám của bạn.")
            if isLoading {
                ProgressView("Đang tải chuyên khoa…").frame(maxWidth: .infinity).padding(.vertical, 28)
            } else if departments.isEmpty {
                PatientEmptyState(icon: "cross.case", title: "Chưa tải được chuyên khoa", message: "Kéo xuống để thử tải lại.")
                    .patientCard()
            } else {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 11) {
                    ForEach(departments) { department in
                        let isSelected = selectedDepartmentID == department.id
                        Button { selectedDepartmentID = department.id } label: {
                            VStack(spacing: 10) {
                                Image(systemName: "cross.case.fill")
                                    .font(.title3)
                                    .foregroundStyle(isSelected ? .white : PatientTheme.primary)
                                Text(department.name)
                                    .font(.system(size: 13, weight: .semibold))
                                    .foregroundStyle(isSelected ? .white : PatientTheme.text)
                                    .multilineTextAlignment(.center)
                                    .lineLimit(2)
                                    .frame(maxWidth: .infinity, minHeight: 34)
                            }
                            .padding(12)
                            .background(isSelected ? PatientTheme.primary : .white, in: RoundedRectangle(cornerRadius: 15))
                            .overlay(RoundedRectangle(cornerRadius: 15).stroke(isSelected ? PatientTheme.primary : PatientTheme.border, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            Label("Cơ sở khám được xác định theo cấu hình của phòng khám.", systemImage: "building.2.fill")
                .font(.caption)
                .foregroundStyle(PatientTheme.secondaryText)
                .padding(12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(PatientTheme.primarySoft.opacity(0.6), in: RoundedRectangle(cornerRadius: 12))
        }
    }

    private var doctorStep: some View {
        VStack(alignment: .leading, spacing: 13) {
            stepHeading("Chọn bác sĩ", detail: selectedDepartment?.name ?? "Chuyên khoa")
            doctorOption(id: "", name: "Bác sĩ phù hợp", subtitle: "Phòng khám sẽ sắp xếp bác sĩ có lịch trống", icon: "person.2.fill")
            if filteredDoctors.isEmpty {
                if isLoading {
                    ProgressView("Đang tải danh sách bác sĩ…").frame(maxWidth: .infinity).padding(.vertical, 22)
                } else {
                    PatientEmptyState(icon: "person.crop.circle.badge.questionmark", title: "Chưa có thông tin bác sĩ", message: "Bạn vẫn có thể chọn bác sĩ phù hợp để hệ thống phân lịch.")
                        .patientCard()
                }
            } else {
                ForEach(filteredDoctors) { doctor in
                    doctorOption(id: doctor.id,
                                 name: "\(doctor.title ?? "BS.") \(doctor.name)",
                                 subtitle: doctor.focus ?? selectedDepartment?.name ?? "Bác sĩ chuyên khoa",
                                 icon: "person.fill")
                }
            }
        }
    }

    private func doctorOption(id: String, name: String, subtitle: String, icon: String) -> some View {
        let isSelected = selectedDoctorID == id
        return Button { selectedDoctorID = id } label: {
            HStack(spacing: 12) {
                Image(systemName: icon)
                    .font(.system(size: 19, weight: .medium))
                    .foregroundStyle(isSelected ? .white : PatientTheme.green)
                    .frame(width: 48, height: 48)
                    .background(isSelected ? PatientTheme.green : PatientTheme.greenSoft, in: Circle())
                VStack(alignment: .leading, spacing: 4) {
                    Text(name).font(.subheadline.weight(.bold)).foregroundStyle(PatientTheme.text)
                    Text(subtitle).font(.caption).foregroundStyle(PatientTheme.secondaryText).fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 6)
                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .font(.title3)
                    .foregroundStyle(isSelected ? PatientTheme.primary : PatientTheme.border)
            }
            .padding(13)
            .background(.white, in: RoundedRectangle(cornerRadius: 15))
            .overlay(RoundedRectangle(cornerRadius: 15).stroke(isSelected ? PatientTheme.primary : PatientTheme.border, lineWidth: isSelected ? 1.5 : 1))
        }
        .buttonStyle(.plain)
    }

    private var timeStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepHeading("Chọn ngày và giờ", detail: "Lịch trống được kiểm tra theo chuyên khoa và bác sĩ đã chọn.")
            DatePicker("Ngày khám", selection: $selectedDate, in: Date()..., displayedComponents: .date)
                .datePickerStyle(.graphical)
                .environment(\.locale, Locale(identifier: "vi_VN"))
                .tint(PatientTheme.primary)
                .patientCard(padding: 12, radius: 16)

            HStack {
                Text("Khung giờ còn trống").font(.subheadline.weight(.bold)).foregroundStyle(PatientTheme.text)
                Spacer()
                Button { Task { await loadSlots() } } label: {
                    Label("Tải lại", systemImage: "arrow.clockwise").font(.caption.weight(.semibold))
                }
                .foregroundStyle(PatientTheme.primary)
            }
            if isLoadingSlots {
                ProgressView("Đang kiểm tra lịch trống…").frame(maxWidth: .infinity).padding(.vertical, 20)
            } else if slots.isEmpty {
                PatientEmptyState(icon: "calendar.badge.exclamationmark", title: "Chưa có khung giờ", message: "Thử ngày khác hoặc chọn bác sĩ phù hợp.")
                    .patientCard(padding: 12, radius: 15)
            } else {
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())], spacing: 9) {
                    ForEach(slots) { slot in
                        let selected = selectedTime == slot.time
                        Button { if slot.available { selectedTime = slot.time } } label: {
                            VStack(spacing: 4) {
                                Text(PatientFormat.displayTime(slot.time)).font(.system(size: 13, weight: .bold))
                                Text(slot.available ? "Còn chỗ" : "Hết chỗ").font(.system(size: 9, weight: .medium))
                            }
                            .foregroundStyle(selected ? .white : (slot.available ? PatientTheme.text : PatientTheme.secondaryText))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(selected ? PatientTheme.primary : (slot.available ? .white : PatientTheme.background), in: RoundedRectangle(cornerRadius: 11))
                            .overlay(RoundedRectangle(cornerRadius: 11).stroke(selected ? PatientTheme.primary : PatientTheme.border, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                        .disabled(!slot.available)
                    }
                }
            }
        }
    }

    private var confirmStep: some View {
        VStack(alignment: .leading, spacing: 15) {
            stepHeading("Xác nhận lịch khám", detail: "Kiểm tra thông tin trước khi gửi yêu cầu.")
            VStack(spacing: 11) {
                summaryRow("Chuyên khoa", selectedDepartment?.name ?? "—")
                Divider()
                summaryRow("Bác sĩ", selectedDoctor.map { "\($0.title ?? "BS.") \($0.name)" } ?? "Bác sĩ phù hợp")
                Divider()
                summaryRow("Ngày khám", PatientFormat.displayDate(PatientFormat.isoDate(selectedDate)))
                Divider()
                summaryRow("Khung giờ", PatientFormat.displayTime(selectedTime))
                Divider()
                summaryRow("Thanh toán", useInsurance ? "BHYT tại phòng khám" : "Viện phí tại quầy")
            }
            .patientCard(padding: 15, radius: 15)

            VStack(spacing: 10) {
                summaryRow("Người khám", session.patient?.fullName ?? "—")
                Divider()
                summaryRow("Số điện thoại", session.patient?.phone ?? "—")
                if let email = session.patient?.email, !email.isEmpty {
                    Divider()
                    summaryRow("Email", email)
                }
            }
            .patientCard(padding: 14, radius: 14)
            PatientInputField(label: "Lý do khám", icon: "text.bubble.fill") {
                TextField("Mô tả ngắn lý do khám", text: $reason)
            }

            Toggle(isOn: $useInsurance) {
                Label("Sử dụng BHYT", systemImage: "cross.case.fill")
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(PatientTheme.text)
            }
            .tint(PatientTheme.green)
            .padding(13)
            .background(.white, in: RoundedRectangle(cornerRadius: 13))
            .overlay(RoundedRectangle(cornerRadius: 13).stroke(PatientTheme.border, lineWidth: 1))
            if useInsurance {
                PatientInputField(label: "Mã thẻ BHYT", icon: "creditcard.fill") {
                    TextField("Nhập mã thẻ", text: $insuranceNumber).textInputAutocapitalization(.characters)
                }
            }
            Label("Phí khám và quyền lợi BHYT sẽ được nhân viên xác nhận tại quầy.", systemImage: "info.circle.fill")
                .font(.caption)
                .foregroundStyle(PatientTheme.secondaryText)
                .padding(12)
                .background(PatientTheme.primarySoft.opacity(0.65), in: RoundedRectangle(cornerRadius: 12))
        }
    }

    private var bottomBar: some View {
        HStack(spacing: 10) {
            if step > 0 {
                Button { step -= 1 } label: {
                    Text("Quay lại").font(.subheadline.weight(.semibold))
                        .foregroundStyle(PatientTheme.text)
                        .frame(width: 100, height: 48)
                        .background(PatientTheme.background, in: RoundedRectangle(cornerRadius: 13))
                }
            }
            if step < 3 {
                PatientActionButton(title: "Tiếp tục", icon: "arrow.right", disabled: !canContinue) {
                    if step == 0 { Task { await loadDoctors() } }
                    step += 1
                }
            } else {
                PatientActionButton(title: "Xác nhận đặt lịch", icon: "calendar.badge.checkmark", isLoading: isSubmitting) {
                    Task { await submitBooking() }
                }
            }
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 11)
        .background(.white)
        .overlay(alignment: .top) { Rectangle().fill(PatientTheme.border).frame(height: 1) }
    }

    private var canContinue: Bool {
        switch step {
        case 0: return !selectedDepartmentID.isEmpty
        case 1: return true
        case 2: return !selectedTime.isEmpty
        default: return true
        }
    }

    private func stepHeading(_ title: String, detail: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.system(size: 18, weight: .bold, design: .rounded)).foregroundStyle(PatientTheme.text)
            Text(detail).font(.caption).foregroundStyle(PatientTheme.secondaryText)
        }
    }

    private func summaryRow(_ title: String, _ value: String) -> some View {
        HStack(alignment: .top) {
            Text(title).font(.caption).foregroundStyle(PatientTheme.secondaryText)
            Spacer(minLength: 12)
            Text(value).font(.caption.weight(.semibold)).foregroundStyle(PatientTheme.text).multilineTextAlignment(.trailing)
        }
    }

    private func loadInitialData() async {
        guard departments.isEmpty else { return }
        isLoading = true
        do {
            async let departmentResult = session.api.departments()
            async let doctorResult = session.api.doctors()
            departments = try await departmentResult
            doctors = try await doctorResult
            if selectedDepartmentID.isEmpty { selectedDepartmentID = departments.first?.id ?? "" }
        } catch { errorMessage = error.localizedDescription }
        isLoading = false
    }

    private func loadDoctors() async {
        if doctors.isEmpty {
            isLoading = true
            do { doctors = try await session.api.doctors() }
            catch { errorMessage = error.localizedDescription }
            isLoading = false
        }
    }

    private func loadSlots() async {
        guard !selectedDepartmentID.isEmpty else { return }
        isLoadingSlots = true
        errorMessage = nil
        selectedTime = ""
        do {
            slots = try await session.api.slots(departmentId: selectedDepartmentID,
                                                doctorId: selectedDoctorID.isEmpty ? nil : selectedDoctorID,
                                                date: PatientFormat.isoDate(selectedDate))
        } catch {
            slots = []
            errorMessage = error.localizedDescription
        }
        isLoadingSlots = false
    }

    private func submitBooking() async {
        guard let token = session.token, let patient = session.patient else { return }
        guard PatientFormat.parseDate(patient.birthDate) != nil else {
            errorMessage = "Hãy cập nhật ngày sinh trong hồ sơ trước khi đặt lịch."
            return
        }
        let cleanInsuranceNumber = insuranceNumber.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !useInsurance || !cleanInsuranceNumber.isEmpty else {
            errorMessage = "Vui lòng nhập mã thẻ BHYT để gửi đúng thông tin cho phòng khám."
            return
        }
        isSubmitting = true
        errorMessage = nil
        let request = AppointmentRequest(
            departmentId: selectedDepartmentID,
            doctorId: selectedDoctorID.isEmpty ? nil : selectedDoctorID,
            date: PatientFormat.isoDate(selectedDate),
            packageId: nil,
            time: selectedTime,
            payment: useInsurance ? "BHYT" : "Viện phí",
            email: patient.email,
            international: false,
            fullName: patient.fullName,
            phone: patient.phone,
            birthDate: patient.birthDate,
            gender: patient.gender,
            insuranceNumber: useInsurance ? cleanInsuranceNumber : nil,
            reason: reason.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Khám bệnh" : reason.trimmingCharacters(in: .whitespacesAndNewlines)
        )
        do { bookingResult = try await session.api.book(request, token: token) }
        catch { errorMessage = error.localizedDescription }
        isSubmitting = false
    }

    private func successView(_ appointment: Appointment) -> some View {
        VStack(spacing: 18) {
            Spacer()
            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 66))
                .foregroundStyle(PatientTheme.green)
            Text("Đã gửi yêu cầu đặt lịch")
                .font(.system(size: 23, weight: .bold, design: .rounded))
                .foregroundStyle(PatientTheme.text)
                .multilineTextAlignment(.center)
            Text("Phòng khám sẽ xác nhận lịch hẹn của bạn.")
                .font(.subheadline)
                .foregroundStyle(PatientTheme.secondaryText)
                .multilineTextAlignment(.center)
            VStack(spacing: 10) {
                summaryRow("Mã lịch", appointment.code)
                Divider()
                summaryRow("Chuyên khoa", appointment.departmentName ?? selectedDepartment?.name ?? "—")
                Divider()
                summaryRow("Ngày khám", PatientFormat.displayDate(appointment.date))
                Divider()
                summaryRow("Khung giờ", PatientFormat.displayTime(appointment.time))
            }
            .patientCard(padding: 17, radius: 17)
            PatientStatusBadge(status: appointment.status)
            PatientActionButton(title: "Đặt lịch khác", icon: "calendar.badge.plus") {
                bookingResult = nil
                step = 0
                selectedTime = ""
                slots = []
                reason = ""
            }
            Spacer()
        }
        .padding(22)
        .frame(maxWidth: 560)
        .frame(maxWidth: .infinity)
    }
}
