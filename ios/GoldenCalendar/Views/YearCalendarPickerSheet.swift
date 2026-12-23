import SwiftUI

/// Mini Calendar embedded inside a full Year Calendar Picker for iOS (iPhone, Foldable & iPad).
/// Always begins each week on Sunday so every date aligns with its true weekday.
struct YearCalendarPickerSheet: View {
    @Environment(\.dismiss) private var dismiss

    let initialDate: Date
    let onSelectDate: (Date) -> Void

    @State private var displayedYear: Int
    @State private var focusedMonth: Int
    @State private var draftDate: Date

    private let calendar: Calendar = {
        var cal = Calendar(identifier: .gregorian)
        cal.firstWeekday = 1 // Sunday
        return cal
    }()

    private let sundayHeaders = ["S", "M", "T", "W", "T", "F", "S"]
    private let monthColumns = Array(repeating: GridItem(.flexible(), spacing: 8), count: 3)
    private let dayColumns = Array(repeating: GridItem(.flexible(), spacing: 2), count: 7)

    init(initialDate: Date, onSelectDate: @escaping (Date) -> Void) {
        self.initialDate = initialDate
        self.onSelectDate = onSelectDate
        let cal = Calendar(identifier: .gregorian)
        _displayedYear = State(initialValue: cal.component(.year, from: initialDate))
        _focusedMonth = State(initialValue: cal.component(.month, from: initialDate))
        _draftDate = State(initialValue: initialDate)
    }

    private var today: Date { calendar.startOfDay(for: Date()) }

    private func monthGridDates(year: Int, month: Int) -> [Date] {
        guard let firstOfMonth = calendar.date(from: DateComponents(year: year, month: month, day: 1)) else {
            return []
        }
        let weekday = calendar.component(.weekday, from: firstOfMonth) // 1=Sun..7=Sat
        let leadingOffset = weekday - 1
        guard let gridStart = calendar.date(byAdding: .day, value: -leadingOffset, to: firstOfMonth) else {
            return []
        }
        return (0..<42).compactMap { calendar.date(byAdding: .day, value: $0, to: gridStart) }
    }

    private func monthName(_ month: Int, style: DateFormatter.Style = .medium) -> String {
        let symbols = calendar.monthSymbols
        if style == .short {
            return calendar.shortMonthSymbols[max(0, min(11, month - 1))]
        }
        return symbols[max(0, min(11, month - 1))]
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    // Year Switcher
                    HStack {
                        Button {
                            displayedYear -= 1
                        } label: {
                            Image(systemName: "chevron.left.circle.fill")
                                .font(.title2)
                                .foregroundStyle(.orange)
                        }
                        Spacer()
                        Text(String(displayedYear))
                            .font(.title.weight(.heavy))
                        Spacer()
                        Button {
                            displayedYear += 1
                        } label: {
                            Image(systemName: "chevron.right.circle.fill")
                                .font(.title2)
                                .foregroundStyle(.orange)
                        }
                    }
                    .padding(.horizontal)

                    // Embedded Focused Mini Calendar (Sunday-first)
                    VStack(spacing: 8) {
                        HStack {
                            Text("\(monthName(focusedMonth)) \(String(displayedYear))")
                                .font(.headline.weight(.bold))
                            Spacer()
                            Text("Selected: \(draftDate.formatted(.dateTime.month(.abbreviated).day()))")
                                .font(.caption.weight(.bold))
                                .foregroundStyle(.orange)
                        }

                        LazyVGrid(columns: dayColumns, spacing: 4) {
                            ForEach(0..<7, id: \.self) { idx in
                                Text(sundayHeaders[idx])
                                    .font(.caption2.weight(.bold))
                                    .foregroundStyle(idx == 0 ? Color.orange : Color.secondary)
                            }
                        }

                        let focusedDates = monthGridDates(year: displayedYear, month: focusedMonth)
                        LazyVGrid(columns: dayColumns, spacing: 4) {
                            ForEach(focusedDates, id: \.self) { date in
                                let inMonth = calendar.component(.month, from: date) == focusedMonth
                                let isToday = calendar.isDate(date, inSameDayAs: today)
                                let isSelected = calendar.isDate(date, inSameDayAs: draftDate)
                                Button {
                                    draftDate = date
                                    displayedYear = calendar.component(.year, from: date)
                                    focusedMonth = calendar.component(.month, from: date)
                                } label: {
                                    Text("\(calendar.component(.day, from: date))")
                                        .font(.caption.weight((isSelected || isToday) ? .heavy : .medium))
                                        .frame(maxWidth: .infinity, minHeight: 32)
                                        .background(
                                            Circle().fill(
                                                isSelected ? Color.orange : (isToday ? Color.orange.opacity(0.18) : Color.clear)
                                            )
                                        )
                                        .foregroundStyle(
                                            isSelected ? Color.white : (isToday ? Color.orange : (inMonth ? Color.primary : Color.secondary.opacity(0.4)))
                                        )
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                    .padding(12)
                    .background(Color(.secondarySystemGroupedBackground))
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                    .padding(.horizontal)

                    // 12-Month Year Grid
                    VStack(alignment: .leading, spacing: 8) {
                        Text("ALL MONTHS IN \(String(displayedYear))")
                            .font(.caption2.weight(.heavy))
                            .foregroundStyle(.secondary)
                            .padding(.horizontal)

                        LazyVGrid(columns: monthColumns, spacing: 10) {
                            ForEach(1...12, id: \.self) { month in
                                let isFocused = month == focusedMonth
                                let isCurrentMonth = calendar.component(.year, from: today) == displayedYear &&
                                    calendar.component(.month, from: today) == month
                                let dates = monthGridDates(year: displayedYear, month: month)

                                Button {
                                    focusedMonth = month
                                } label: {
                                    VStack(alignment: .leading, spacing: 3) {
                                        Text(monthName(month, style: .short))
                                            .font(.caption2.weight(.heavy))
                                            .foregroundStyle((isFocused || isCurrentMonth) ? Color.orange : Color.primary)
                                        LazyVGrid(columns: dayColumns, spacing: 1) {
                                            ForEach(dates.prefix(42), id: \.self) { d in
                                                let inM = calendar.component(.month, from: d) == month
                                                let isT = calendar.isDate(d, inSameDayAs: today)
                                                let isS = calendar.isDate(d, inSameDayAs: draftDate)
                                                Text(inM ? "\(calendar.component(.day, from: d))" : "")
                                                    .font(.system(size: 7, weight: (isT || isS) ? .heavy : .regular))
                                                    .foregroundStyle(isS ? Color.orange : (isT ? Color.teal : Color.secondary))
                                                    .frame(maxWidth: .infinity)
                                            }
                                        }
                                    }
                                    .padding(6)
                                    .background(isFocused ? Color.orange.opacity(0.10) : Color(.secondarySystemGroupedBackground))
                                    .clipShape(RoundedRectangle(cornerRadius: 10))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(isFocused ? Color.orange : Color.secondary.opacity(0.2), lineWidth: isFocused ? 1.5 : 0.7)
                                    )
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.horizontal)
                    }
                }
                .padding(.vertical)
            }
            .background(Color(.systemGroupedBackground))
            .navigationTitle("Year & Mini Calendar")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button("Today") {
                        displayedYear = calendar.component(.year, from: today)
                        focusedMonth = calendar.component(.month, from: today)
                        draftDate = today
                    }
                    .fontWeight(.bold)
                }
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Use Date") {
                        onSelectDate(draftDate)
                        dismiss()
                    }
                    .fontWeight(.bold)
                }
            }
        }
    }
}
