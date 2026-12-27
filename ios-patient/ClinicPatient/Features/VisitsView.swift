import SwiftUI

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
