import SwiftUI
import CoreImage.CIFilterBuiltins

struct VisitsView: View {
    @EnvironmentObject private var session: SessionStore
    @State private var visits: [Visit] = []
    @State private var isLoading = true
    @State private var errorMessage: String?

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 14) {
                    HStack(spacing: 13) {
                        Image(systemName: "cross.case.fill")
                            .font(.system(size: 22, weight: .semibold))
                            .foregroundStyle(PatientTheme.primary)
                            .frame(width: 48, height: 48)
                            .background(PatientTheme.primarySoft, in: RoundedRectangle(cornerRadius: 14))
                        VStack(alignment: .leading, spacing: 3) {
                            Text("Sổ y bạ của bạn")
                                .font(.system(size: 18, weight: .bold, design: .rounded))
                                .foregroundStyle(PatientTheme.text)
                            Text("Thông tin lâm sàng được hiển thị sau khi hồ sơ được phát hành.")
                                .font(.caption)
                                .foregroundStyle(PatientTheme.secondaryText)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        Spacer(minLength: 0)
                    }

                    if let errorMessage {
                        Label(errorMessage, systemImage: "exclamationmark.triangle.fill")
                            .font(.caption).foregroundStyle(PatientTheme.red)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(12)
                            .background(PatientTheme.redSoft, in: RoundedRectangle(cornerRadius: 12))
                    }
                    if isLoading {
                        ProgressView("Đang tải lượt khám…").frame(maxWidth: .infinity).padding(.vertical, 34)
                    } else if visits.isEmpty {
                        PatientEmptyState(icon: "cross.case", title: "Chưa có lượt khám", message: "Các lượt khám của bạn sẽ xuất hiện tại đây sau khi phòng khám tiếp nhận.")
                            .patientCard(padding: 10, radius: 18)
                    } else {
                        ForEach(visits) { visit in
                            NavigationLink(value: visit.id) {
                                VisitCard(visit: visit)
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("patient-visit-\(visit.id)")
                        }
                    }
                }
                .padding(18)
                .frame(maxWidth: 640)
                .frame(maxWidth: .infinity)
            }
            .refreshable { await load() }
        }
        .navigationTitle("Sổ y bạ")
        .navigationBarTitleDisplayMode(.inline)
        .navigationDestination(for: Int.self) { visitId in
            VisitDetailView(visitId: visitId)
        }
        .task { await load() }
    }

    private func load() async {
        guard let token = session.token else { return }
        isLoading = true
        do { visits = try await session.api.visits(token: token); errorMessage = nil }
        catch { errorMessage = error.localizedDescription }
        isLoading = false
    }
}

private struct VisitCard: View {
    let visit: Visit

    var body: some View {
        HStack(spacing: 12) {
            VStack(spacing: 4) {
                Image(systemName: "calendar")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(PatientTheme.primary)
                Text(PatientFormat.displayDate(visit.date))
                    .font(.system(size: 10, weight: .semibold))
                    .foregroundStyle(PatientTheme.text)
                    .multilineTextAlignment(.center)
            }
            .frame(width: 66, height: 68)
            .background(PatientTheme.primarySoft.opacity(0.7), in: RoundedRectangle(cornerRadius: 13))
            VStack(alignment: .leading, spacing: 5) {
                HStack(alignment: .top) {
                    Text(visit.department)
                        .font(.subheadline.weight(.bold))
                        .foregroundStyle(PatientTheme.text)
                        .lineLimit(2)
                    Spacer(minLength: 4)
                    Image(systemName: "chevron.right")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(PatientTheme.secondaryText)
                }
                if !visit.doctor.isEmpty {
                    Text(visit.doctor).font(.caption).foregroundStyle(PatientTheme.secondaryText).lineLimit(1)
                }
                if !visit.diagnosis.isEmpty {
                    Text("Chẩn đoán: \(visit.diagnosis)")
                        .font(.caption2)
                        .foregroundStyle(PatientTheme.secondaryText)
                        .lineLimit(2)
                }
            }
            Spacer(minLength: 0)
        }
        .patientCard(padding: 12, radius: 15)
    }
}

private struct VisitDetailView: View {
    @EnvironmentObject private var session: SessionStore
    let visitId: Int
    @State private var detail: VisitDetail?
    @State private var errorMessage: String?
    @State private var isLoading = true

    var body: some View {
        ZStack {
            PatientTheme.background.ignoresSafeArea()
            ScrollView(showsIndicators: false) {
                if let detail {
                    VStack(alignment: .leading, spacing: 14) {
                        visitSummary(detail)
                        VisitInvoicesView(visitId: visitId)
                        if !detail.clinicalReleased {
                            Label("Bác sĩ đang hoàn thiện hồ sơ. Chẩn đoán, hướng dẫn, đơn thuốc và kết quả sẽ xuất hiện sau khi hồ sơ được phát hành.", systemImage: "lock.shield.fill")
                                .font(.subheadline)
                                .foregroundStyle(PatientTheme.secondaryText)
                                .lineSpacing(3)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .patientCard(padding: 16, radius: 16)
                        } else {
                            if !detail.diagnoses.isEmpty { diagnosisCard(detail.diagnoses) }
                            if let summary = detail.clinicalSummary, !summary.isEmpty { textCard("Tóm tắt bệnh án", icon: "doc.text.fill", text: summary) }
                            if let advice = detail.treatmentAdvice, !advice.isEmpty { textCard("Hướng điều trị", icon: "cross.vial.fill", text: advice) }
                            if let instructions = detail.doctorInstructions, !instructions.isEmpty { textCard("Lời dặn của bác sĩ", icon: "text.bubble.fill", text: instructions) }
                            if !detail.prescriptions.isEmpty { prescriptionsCard(detail.prescriptions) }
                            if !detail.serviceResults.isEmpty { resultsCard(detail.serviceResults) }
                            if detail.diagnoses.isEmpty && detail.prescriptions.isEmpty && detail.serviceResults.isEmpty && (detail.clinicalSummary ?? "").isEmpty {
                                PatientEmptyState(icon: "doc.text", title: "Chưa có nội dung được phát hành", message: "Thông tin sẽ hiển thị tại đây khi phòng khám cập nhật hồ sơ.")
                                    .patientCard(padding: 10)
                            }
                        }
                    }
                    .padding(18)
                } else if let errorMessage {
                    PatientEmptyState(icon: "exclamationmark.triangle", title: "Không tải được lượt khám", message: errorMessage)
                        .padding(18)
                } else if isLoading {
                    ProgressView("Đang tải chi tiết…").frame(maxWidth: .infinity).padding(.top, 60)
                }
            }
        }
        .navigationTitle("Chi tiết lượt khám")
        .navigationBarTitleDisplayMode(.inline)
        .task { await load() }
    }

    private func visitSummary(_ detail: VisitDetail) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Image(systemName: "cross.case.fill")
                    .font(.title3)
                    .foregroundStyle(PatientTheme.primary)
                    .frame(width: 42, height: 42)
                    .background(PatientTheme.primarySoft, in: RoundedRectangle(cornerRadius: 12))
                VStack(alignment: .leading, spacing: 3) {
                    Text(detail.visit.department).font(.headline).foregroundStyle(PatientTheme.text)
                    Text("Mã lượt khám: \(detail.visit.code)").font(.caption).foregroundStyle(PatientTheme.secondaryText)
                }
                Spacer(minLength: 0)
            }
            Divider()
            summaryLine("Ngày khám", PatientFormat.displayDate(detail.visit.date))
            summaryLine("Bác sĩ", detail.visit.doctor.isEmpty ? "Đang cập nhật" : detail.visit.doctor)
            summaryLine("Trạng thái", PatientFormat.visitStatus(detail.visit.status))
            if let reason = detail.reason, !reason.isEmpty { summaryLine("Lý do khám", reason) }
            if let followUpDate = detail.followUpDate, !followUpDate.isEmpty { summaryLine("Hẹn tái khám", PatientFormat.displayDate(followUpDate)) }
        }
        .patientCard(padding: 15, radius: 17)
    }

    private func diagnosisCard(_ diagnoses: [Diagnosis]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("Chẩn đoán", systemImage: "stethoscope")
                .font(.subheadline.weight(.bold)).foregroundStyle(PatientTheme.text)
            ForEach(diagnoses) { diagnosis in
                Label(diagnosis.text, systemImage: diagnosis.primary ? "star.fill" : "circle.fill")
                    .font(.subheadline)
                    .foregroundStyle(diagnosis.primary ? PatientTheme.primary : PatientTheme.secondaryText)
            }
        }
        .patientCard(padding: 15, radius: 16)
    }

    private func textCard(_ title: String, icon: String, text: String) -> some View {
        VStack(alignment: .leading, spacing: 9) {
            Label(title, systemImage: icon).font(.subheadline.weight(.bold)).foregroundStyle(PatientTheme.text)
            Text(text).font(.subheadline).foregroundStyle(PatientTheme.secondaryText).fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .patientCard(padding: 15, radius: 16)
    }

    private func prescriptionsCard(_ prescriptions: [PrescriptionItem]) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Đơn thuốc", systemImage: "pills.fill").font(.subheadline.weight(.bold)).foregroundStyle(PatientTheme.text)
            ForEach(Array(prescriptions.enumerated()), id: \.offset) { index, item in
                if index > 0 { Divider() }
                VStack(alignment: .leading, spacing: 5) {
                    HStack(alignment: .top) {
                        Text(item.medicine).font(.subheadline.weight(.semibold)).foregroundStyle(PatientTheme.text)
                        Spacer()
                        Text(PatientFormat.displayDate(item.prescriptionDate)).font(.caption2).foregroundStyle(PatientTheme.secondaryText)
                    }
                    if let strength = item.strength, !strength.isEmpty { Text(strength).font(.caption).foregroundStyle(PatientTheme.secondaryText) }
                    if let dosage = item.dosage, !dosage.isEmpty { detailLine("Liều dùng", dosage) }
                    if let frequency = item.frequency, !frequency.isEmpty { detailLine("Tần suất", frequency) }
                    if let days = item.days { detailLine("Số ngày", "\(days)") }
                    if let route = item.route, !route.isEmpty { detailLine("Đường dùng", route) }
                    if let instruction = item.instruction, !instruction.isEmpty { Text(item.instruction ?? "").font(.caption).foregroundStyle(PatientTheme.secondaryText) }
                }
            }
        }
        .patientCard(padding: 15, radius: 16)
    }

    private func resultsCard(_ results: [ServiceResult]) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Kết quả cận lâm sàng", systemImage: "waveform.path.ecg")
                .font(.subheadline.weight(.bold)).foregroundStyle(PatientTheme.text)
            ForEach(Array(results.enumerated()), id: \.offset) { index, result in
                if index > 0 { Divider() }
                VStack(alignment: .leading, spacing: 7) {
                    Text(result.service).font(.subheadline.weight(.semibold)).foregroundStyle(PatientTheme.text)
                    if let conclusion = result.conclusion, !conclusion.isEmpty {
                        Text(conclusion).font(.caption).foregroundStyle(PatientTheme.secondaryText)
                    }
                    ForEach(Array(result.indicators.enumerated()), id: \.offset) { _, indicator in
                        HStack(alignment: .firstTextBaseline) {
                            Text(indicator.name).foregroundStyle(PatientTheme.secondaryText)
                            Spacer()
                            Text([indicator.value, indicator.unit].compactMap { $0 }.joined(separator: " "))
                                .fontWeight(.semibold).foregroundStyle(PatientTheme.text)
                        }
                        .font(.caption)
                        if let range = indicator.referenceRange, !range.isEmpty {
                            Text("Khoảng tham chiếu: \(range)").font(.system(size: 10)).foregroundStyle(PatientTheme.secondaryText)
                        }
                    }
                }
            }
        }
        .patientCard(padding: 15, radius: 16)
    }

    private func summaryLine(_ title: String, _ value: String) -> some View {
        HStack(alignment: .top) {
            Text(title).font(.caption).foregroundStyle(PatientTheme.secondaryText)
            Spacer(minLength: 12)
            Text(value).font(.caption.weight(.medium)).foregroundStyle(PatientTheme.text).multilineTextAlignment(.trailing)
        }
    }

    private func detailLine(_ title: String, _ value: String) -> some View {
        HStack(spacing: 4) {
            Text("\(title):").foregroundStyle(PatientTheme.secondaryText)
            Text(value).foregroundStyle(PatientTheme.text)
        }.font(.caption)
    }

    private func load() async {
        guard let token = session.token else { return }
        do { detail = try await session.api.visitDetail(id: visitId, token: token); errorMessage = nil }
        catch { errorMessage = error.localizedDescription }
        isLoading = false
    }
}

private let invoiceCurrency = Decimal.FormatStyle.Currency(code: "VND", locale: Locale(identifier: "vi_VN"))

private struct VisitInvoicesView: View {
    @EnvironmentObject private var session: SessionStore
    let visitId: Int
    @State private var invoices: [PatientInvoice]?
    @State private var selected: PatientInvoice?
    @State private var errorMessage: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("Viện phí", systemImage: "receipt")
                .font(.subheadline.weight(.bold))
                .foregroundStyle(PatientTheme.text)
            if let errorMessage {
                Text(errorMessage).font(.caption).foregroundStyle(.red)
                Button("Thử lại") { Task { await load() } }
            } else if let invoices {
                if invoices.isEmpty {
                    Text("Lượt khám chưa có hóa đơn.").font(.subheadline).foregroundStyle(PatientTheme.secondaryText)
                }
                ForEach(invoices) { invoice in
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(invoice.number).font(.subheadline.weight(.semibold))
                            Text(invoice.amountDue > 0 ? "Còn phải trả" : "Đã thanh toán")
                                .font(.caption).foregroundStyle(PatientTheme.secondaryText)
                        }
                        Spacer()
                        Text(invoice.amountDue > 0 ? invoice.amountDue : invoice.amountPaid, format: invoiceCurrency)
                            .font(.subheadline.weight(.semibold))
                    }
                    if invoice.amountDue > 0 {
                        Button { selected = invoice } label: {
                            Label("Thanh toán QR", systemImage: "qrcode").frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .accessibilityIdentifier("patient-pay-qr")
                    }
                }
            } else {
                ProgressView("Đang tải viện phí…").font(.caption)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .patientCard(padding: 15, radius: 16)
        .task { await load() }
        .sheet(item: $selected, onDismiss: { Task { await load() } }) { invoice in
            PatientQrSheet(invoice: invoice)
                .environmentObject(session)
        }
    }

    private func load() async {
        guard let token = session.token else { return }
        do {
            invoices = try await session.api.visitInvoices(id: visitId, token: token)
            errorMessage = nil
        } catch {
            errorMessage = error.localizedDescription
        }
    }
}

private struct PatientQrSheet: View {
    @EnvironmentObject private var session: SessionStore
    @Environment(\.dismiss) private var dismiss
    let invoice: PatientInvoice
    @State private var payment: PatientQrPayment?
    @State private var errorMessage: String?
    @State private var qrImage: UIImage?
    @State private var busy = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    Text("Giao dịch mô phỏng")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(PatientTheme.primary)
                        .padding(.horizontal, 10).padding(.vertical, 5)
                        .background(PatientTheme.primarySoft, in: Capsule())
                    Text("Hóa đơn \(invoice.number)").font(.subheadline)
                    Text(payment?.amount ?? invoice.amountDue, format: invoiceCurrency)
                        .font(.system(size: 32, weight: .bold))
                        .foregroundStyle(PatientTheme.text)
                    if let errorMessage {
                        Text(errorMessage).font(.callout).foregroundStyle(.red)
                    }
                    if payment?.status == .paid {
                        Label("Thanh toán mô phỏng thành công", systemImage: "checkmark.circle.fill")
                            .font(.headline).foregroundStyle(.green)
                            .accessibilityIdentifier("patient-qr-paid")
                        Text("Phiếu thu đã được ghi nhận vào hóa đơn.").foregroundStyle(PatientTheme.secondaryText)
                    } else if payment?.status == .expired {
                        Text("Mã QR đã hết hạn.")
                        Button("Tạo mã mới") { Task { await create() } }.buttonStyle(.borderedProminent)
                    } else if let payment, let qrImage {
                        Image(uiImage: qrImage).interpolation(.none).resizable()
                            .frame(width: 220, height: 220)
                            .padding(14)
                            .background(.white, in: RoundedRectangle(cornerRadius: 15))
                            .accessibilityLabel("Mã QR viện phí")
                            .accessibilityIdentifier("patient-qr-image")
                        Text("Quét bằng thiết bị cùng mạng hoặc xác nhận trực tiếp tại đây.")
                            .font(.callout).foregroundStyle(PatientTheme.secondaryText)
                        Button {
                            Task { await confirm(payment) }
                        } label: {
                            Text(busy ? "Đang ghi nhận…" : "Xác nhận thanh toán mô phỏng")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .accessibilityIdentifier("patient-qr-confirm")
                    } else if busy || errorMessage == nil {
                        ProgressView("Đang tạo mã QR…")
                    } else {
                        Button("Thử tạo lại mã") { Task { await create() } }.buttonStyle(.borderedProminent)
                    }
                }
                .multilineTextAlignment(.center)
                .padding(20)
                .frame(maxWidth: .infinity)
            }
            .background(PatientTheme.background)
            .navigationTitle("Thanh toán VNPay-QR")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Đóng") { dismiss() }.disabled(busy) } }
        }
        .interactiveDismissDisabled(busy)
        .task { await create() }
        .task(id: payment?.reference) { await poll() }
    }

    private func create() async {
        guard let token = session.token, !busy else { return }
        errorMessage = nil
        qrImage = nil
        payment = nil
        busy = true
        defer { busy = false }
        do {
            let result = try await session.api.createInvoiceQr(id: invoice.id, token: token)
            guard let url = result.payUrl, let image = makeQr(url) else {
                throw ClinicAPIError.server("Không thể hiển thị mã QR.")
            }
            qrImage = image
            payment = result
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func confirm(_ payment: PatientQrPayment) async {
        guard let token = session.token, !busy else { return }
        busy = true
        errorMessage = nil
        defer { busy = false }
        do {
            self.payment = try await session.api.confirmInvoiceQr(reference: payment.reference, token: token)
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func poll() async {
        guard let token = session.token, let reference = payment?.reference else { return }
        while !Task.isCancelled && payment?.status == .pending {
            do {
                try await Task.sleep(for: .seconds(1.5))
                let result = try await session.api.invoiceQrStatus(reference: reference, token: token)
                if !Task.isCancelled && payment?.reference == reference && result.status != .pending {
                    payment = result
                }
            } catch {
                if Task.isCancelled { return }
            }
        }
    }

    private func makeQr(_ url: String) -> UIImage? {
        let filter = CIFilter.qrCodeGenerator()
        filter.message = Data(url.utf8)
        filter.correctionLevel = "M"
        guard let output = filter.outputImage else { return nil }
        let integerScale = max(1, floor(220 / output.extent.width))
        let scaled = output.transformed(by: CGAffineTransform(scaleX: integerScale, y: integerScale))
        guard let image = CIContext().createCGImage(scaled, from: scaled.extent) else { return nil }
        return UIImage(cgImage: image)
    }
}
