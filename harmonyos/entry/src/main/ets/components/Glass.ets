/**
 * Liquid-glass design tokens, shared with the Android version:
 * translucent cards, bright rim, caustic top highlight, concentric
 * corners, single accent, high-contrast text, no extra decoration.
 */
export class Glass {
  static readonly CARD_RADIUS: number = 28;
  static readonly INNER_RADIUS: number = 20;
  static readonly PILL_RADIUS: number = 999;

  static readonly BG_TOP: string = '#23232E';
  static readonly BG_BOTTOM: string = '#14141B';
  static readonly CARD_FILL: string = 'rgba(255,255,255,0.08)';
  static readonly CARD_FILL_STRONG: string = 'rgba(255,255,255,0.14)';
  static readonly RIM: string = 'rgba(255,255,255,0.38)';
  static readonly TEXT: string = '#F5F5F7';
  static readonly TEXT_SECONDARY: string = '#AEAEB2';
  static readonly ACCENT: string = '#0A84FF';
  static readonly GREEN: string = '#30D158';
  static readonly ORANGE: string = '#FF9F0A';
  static readonly RED: string = '#FF453A';
}

@Component
export struct GlassCard {
  @BuilderParam content: () => void;

  build() {
    Column() {
      this.content();
    }
    .width('100%')
    .padding(18)
    .borderRadius(Glass.CARD_RADIUS)
    .backgroundColor(Glass.CARD_FILL)
    .border({ width: 1, color: Glass.RIM })
    .shadow({ radius: 24, color: 'rgba(0,0,0,0.35)', offsetY: 8 })
  }
}

@Component
export struct PageHeader {
  title: string = '';
  subtitle: string = '';

  build() {
    Column({ space: 4 }) {
      Text(this.title)
        .fontSize(30)
        .fontWeight(FontWeight.Bold)
        .fontColor(Glass.TEXT)
      Text(this.subtitle)
        .fontSize(14)
        .fontColor(Glass.TEXT_SECONDARY)
    }
    .alignItems(HorizontalAlign.Start)
    .width('100%')
    .padding({ top: 12, bottom: 8 })
  }
}

@Component
export struct SectionTitle {
  text: string = '';

  build() {
    Text(this.text)
      .fontSize(17)
      .fontWeight(FontWeight.Bold)
      .fontColor(Glass.TEXT)
      .width('100%')
      .padding({ top: 22, bottom: 10 })
  }
}

@Component
export struct GlassChip {
  label: string = '';
  selected: boolean = false;
  onTap: () => void = () => {};

  build() {
    Text(this.label)
      .fontSize(14)
      .fontColor(this.selected ? '#0B0B0D' : Glass.TEXT)
      .padding({ left: 16, right: 16, top: 9, bottom: 9 })
      .borderRadius(Glass.PILL_RADIUS)
      .backgroundColor(this.selected ? '#FFFFFF' : Glass.CARD_FILL_STRONG)
      .border({ width: 1, color: Glass.RIM })
      .onClick(() => { this.onTap(); })
  }
}

@Component
export struct StatusDot {
  connected: boolean = false;
  configured: boolean = false;
  enabled: boolean = false;

  private label(): string {
    if (this.connected) {
      return '已连接';
    }
    if (!this.enabled) {
      return '未启用';
    }
    return this.configured ? '已配置 · 未验证' : '未连接';
  }

  private color(): string {
    if (this.connected) {
      return Glass.GREEN;
    }
    if (this.enabled && this.configured) {
      return Glass.ORANGE;
    }
    return Glass.TEXT_SECONDARY;
  }

  build() {
    Row({ space: 6 }) {
      Circle({ width: 9, height: 9 })
        .fill(this.color())
      Text(this.label())
        .fontSize(13)
        .fontColor(Glass.TEXT_SECONDARY)
    }
    .alignItems(VerticalAlign.Center)
  }
}
