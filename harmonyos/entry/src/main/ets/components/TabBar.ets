import { curves } from '@kit.ArkUI';
import { Glass } from './Glass';

export interface TabItem {
  label: string;
  symbol: string;
}

/**
 * Bottom liquid-glass capsule menu: the selection pill slides with a
 * spring (damping fraction 0.42, same as Android), and dragging a
 * finger along the bar moves the selection to the tab under it.
 */
@Component
export struct TabBar {
  tabs: TabItem[] = [];
  @Prop selected: number = 0;
  onSelect: (index: number) => void = (_index: number) => {};
  @State private barWidth: number = 0;

  private indexAt(x: number): number {
    if (this.barWidth <= 0 || this.tabs.length === 0) {
      return this.selected;
    }
    const itemWidth: number = this.barWidth / this.tabs.length;
    let index: number = Math.floor(x / itemWidth);
    if (index < 0) {
      index = 0;
    }
    if (index >= this.tabs.length) {
      index = this.tabs.length - 1;
    }
    return index;
  }

  build() {
    Row() {
      ForEach(this.tabs, (tab: TabItem, index: number) => {
        Column({ space: 2 }) {
          Text(tab.symbol)
            .fontSize(20)
            .fontColor(index === this.selected ? Glass.TEXT : Glass.TEXT_SECONDARY)
          Text(tab.label)
            .fontSize(11)
            .fontColor(index === this.selected ? Glass.TEXT : Glass.TEXT_SECONDARY)
        }
        .layoutWeight(1)
        .padding({ top: 9, bottom: 9 })
        .borderRadius(Glass.PILL_RADIUS)
        .backgroundColor(index === this.selected
          ? 'rgba(255,255,255,0.22)' : 'rgba(255,255,255,0)')
        .border({
          width: index === this.selected ? 1 : 0,
          color: Glass.RIM
        })
        .animation({ curve: curves.springMotion(0.35, 0.42) })
        .onClick(() => { this.onSelect(index); })
      }, (tab: TabItem) => tab.label)
    }
    .width('100%')
    .padding(6)
    .borderRadius(Glass.PILL_RADIUS)
    .backgroundColor('rgba(40,40,48,0.72)')
    .border({ width: 1, color: Glass.RIM })
    .shadow({ radius: 28, color: 'rgba(0,0,0,0.45)', offsetY: 10 })
    .onAreaChange((_oldArea: Area, newArea: Area) => {
      this.barWidth = newArea.width as number;
    })
    .gesture(
      PanGesture({ fingers: 1, direction: PanDirection.Horizontal, distance: 4 })
        .onActionUpdate((event: GestureEvent) => {
          const finger: FingerInfo = event.fingerList[0];
          const index: number = this.indexAt(finger.localX);
          if (index !== this.selected) {
            this.onSelect(index);
          }
        })
    )
  }
}
