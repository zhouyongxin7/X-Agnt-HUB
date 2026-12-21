import SwiftUI

/// Apple liquid-glass style: translucent material cards, hairline rim,
/// caustic top highlight, concentric corners. No shadow through glass.
struct GlassCard<Content: View>: View {
    var padding: CGFloat = 18
    @ViewBuilder var content: Content
    var body: some View {
        content
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .strokeBorder(LinearGradient(colors: [.white.opacity(0.55), .white.opacity(0.08)],
                                                 startPoint: .top, endPoint: .bottom), lineWidth: 1)
            )
    }
}

struct ProviderLogo: View {
    let model: ModelConfig
    var size: CGFloat = 46
    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                .fill(Color.white)
            if model.provider != "custom", UIImage(named: "logo_\(model.provider)") != nil {
                Image("logo_\(model.provider)").resizable().scaledToFit().padding(size * 0.14)
            } else {
                Text(model.preset?.mark ?? "AI")
                    .font(.system(size: size * 0.36, weight: .bold))
                    .foregroundStyle(model.preset?.brandColor ?? .gray)
            }
        }
        .frame(width: size, height: size)
        .overlay(RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
            .strokeBorder(Color.primary.opacity(0.08), lineWidth: 1))
    }
}

struct StatusDot: View {
    let connected: Bool
    let configured: Bool
    let isOn: Bool
    var body: some View {
        Circle()
            .fill(connected ? Color.green : (configured && isOn ? Color.orange : Color.gray.opacity(0.5)))
            .frame(width: 9, height: 9)
    }
}

struct TierBadge: View {
    let tier: String
    var body: some View {
        let (text, color): (String, Color) = tier == "free" ? ("免费", .green)
            : tier == "freemium" ? ("有免费额度", .orange) : ("付费", .gray)
        Text(text)
            .font(.caption2.weight(.semibold))
            .padding(.horizontal, 8).padding(.vertical, 3)
            .background(color.opacity(0.16), in: Capsule())
            .foregroundStyle(color)
    }
}

struct PageHeader: View {
    let title: String
    var subtitle: String = ""
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.largeTitle.weight(.bold))
            if !subtitle.isEmpty {
                Text(subtitle).font(.subheadline).foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct EmptyHint: View {
    let text: String
    var body: some View {
        GlassCard { Text(text).font(.subheadline).foregroundStyle(.secondary) }
    }
}
