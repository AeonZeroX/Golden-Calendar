import CoreLocation
import MapKit
import SwiftUI
import UIKit

/// Inline MapKit mini-map shown automatically inside Event Details / Side Pane whenever a
/// calendar event contains a physical address, location, or maps URL.
/// Tapping the map auto-opens Google Maps if installed, Waze if installed, or Apple Maps.
struct EventMiniMapView: View {
    let event: GoldenEvent

    @State private var resolvedCoordinate: CLLocationCoordinate2D?
    @State private var cameraPosition: MapCameraPosition = .automatic
    @State private var isGeocoding = false

    private var label: String {
        let trimmed = event.location.trimmingCharacters(in: .whitespacesAndNewlines)
        if !trimmed.isEmpty && !event.isVirtualLocation {
            return trimmed
        }
        return event.mapSearchQuery ?? "Event Location"
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ZStack(alignment: .topLeading) {
                if let coord = resolvedCoordinate {
                    Map(position: $cameraPosition, interactionModes: []) {
                        Marker(label, coordinate: coord)
                            .tint(.orange)
                    }
                    .frame(height: 156)
                    .allowsHitTesting(false)
                } else {
                    ZStack {
                        LinearGradient(
                            colors: [Color.green.opacity(0.16), Color.blue.opacity(0.14)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                        VStack(spacing: 6) {
                            Image(systemName: "mappin.circle.fill")
                                .font(.title)
                                .foregroundStyle(.orange)
                            Text(isGeocoding ? "Locating on map…" : label)
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(.primary)
                                .lineLimit(2)
                                .multilineTextAlignment(.center)
                                .padding(.horizontal, 12)
                        }
                    }
                    .frame(height: 156)
                }

                HStack {
                    Label(isGeocoding ? "RESOLVING…" : "MINI MAP", systemImage: "map.fill")
                        .font(.caption2.weight(.heavy))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(Color.black.opacity(0.68))
                        .clipShape(RoundedRectangle(cornerRadius: 7))

                    Spacer()

                    if let coord = resolvedCoordinate {
                        Text(String(format: "%.4f, %.4f", coord.latitude, coord.longitude))
                            .font(.caption2.weight(.bold))
                            .padding(.horizontal, 7)
                            .padding(.vertical, 4)
                            .background(.ultraThinMaterial)
                            .clipShape(RoundedRectangle(cornerRadius: 7))
                    }
                }
                .padding(8)
            }
            .contentShape(Rectangle())
            .onTapGesture {
                openInPreferredMapsApp(for: event)
            }

            Divider()

            HStack(spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(label)
                        .font(.caption.weight(.bold))
                        .lineLimit(1)
                    Text("Tap to open in Google Maps or Maps")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                Spacer()
                Button {
                    openInPreferredMapsApp(for: event)
                } label: {
                    Label("Open Map", systemImage: "arrow.up.right.square.fill")
                        .font(.caption2.weight(.bold))
                }
                .buttonStyle(.borderedProminent)
                .tint(.blue)
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 8)
            .background(Color(.secondarySystemGroupedBackground))
        }
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(Color.secondary.opacity(0.22), lineWidth: 1)
        )
        .task(id: event.id + "|" + (event.mapSearchQuery ?? "")) {
            await resolveCoordinate()
        }
    }

    private func resolveCoordinate() async {
        if let embedded = event.embeddedMapCoordinates {
            setCoordinate(CLLocationCoordinate2D(latitude: embedded.latitude, longitude: embedded.longitude))
            return
        }
        guard let query = event.mapSearchQuery, !query.isEmpty else { return }
        isGeocoding = true
        defer { isGeocoding = false }

        let geocoder = CLGeocoder()
        if let placemark = try? await geocoder.geocodeAddressString(query).first,
           let loc = placemark.location {
            setCoordinate(loc.coordinate)
        }
    }

    private func setCoordinate(_ coord: CLLocationCoordinate2D) {
        resolvedCoordinate = coord
        cameraPosition = .region(
            MKCoordinateRegion(
                center: coord,
                span: MKCoordinateSpan(latitudeDelta: 0.015, longitudeDelta: 0.015)
            )
        )
    }
}

/// Opens Google Maps if installed, then Waze if installed, otherwise Apple Maps (or the browser fallback).
@MainActor
func openInPreferredMapsApp(for event: GoldenEvent) {
    let candidates = [
        event.googleMapsAppURL,
        event.wazeAppURL,
        event.appleMapsURL,
        event.googleMapsWebURL
    ].compactMap { $0 }

    for url in candidates {
        if url.scheme == "https" || url.scheme == "http" || UIApplication.shared.canOpenURL(url) {
            UIApplication.shared.open(url)
            return
        }
    }
}
