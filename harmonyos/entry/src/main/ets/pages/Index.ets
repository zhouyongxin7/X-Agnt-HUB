import { Glass } from '../components/Glass';
import { TabBar, TabItem } from '../components/TabBar';
import { HubStore } from '../data/HubStore';
import { AgentsPage } from './AgentsPage';
import { AutomationPage } from './AutomationPage';
import { ChatPage } from './ChatPage';
import { HomePage } from './HomePage';
import { ProfilePage } from './ProfilePage';

const TABS: TabItem[] = [
  { label: '首页', symbol: '⌂' },
  { label: 'AI 对话', symbol: '✦' },
  { label: 'Agent', symbol: '◎' },
  { label: '自动化', symbol: '⚡' },
  { label: '个人中心', symbol: '◉' }
];

/**
 * App shell: five tabs over a clean dark gradient, floating
 * liquid-glass capsule menu at the bottom (drag-follow selection).
 */
@Entry
@Component
struct Index {
  @State private selectedTab: number = 0;
  @State private refreshTick: number = 0;
  @State private ready: boolean = false;

  aboutToAppear(): void {
    const store: HubStore = HubStore.getInstance();
    if (store.isReady()) {
      this.ready = true;
      this.refreshTick++;
      return;
    }
    // EntryAbility kicks off init; poll briefly until data is loaded.
    const timer: number = setInterval(() => {
      if (store.isReady()) {
        clearInterval(timer);
        this.ready = true;
        this.refreshTick++;
      }
    }, 100);
  }

  private bump(): void {
    this.refreshTick++;
  }

  build() {
    Stack({ alignContent: Alignment.Bottom }) {
      Column() {
        if (!this.ready) {
          Column({ space: 14 }) {
            LoadingProgress()
              .width(44)
              .height(44)
              .color(Glass.TEXT)
            Text('正在加载本地数据…')
              .fontSize(14)
              .fontColor(Glass.TEXT_SECONDARY)
          }
          .width('100%')
          .height('100%')
          .justifyContent(FlexAlign.Center)
        } else if (this.selectedTab === 0) {
          HomePage({
            refreshTick: this.refreshTick,
            onGoChat: () => { this.selectedTab = 1; },
            onGoProfile: () => { this.selectedTab = 4; }
          })
        } else if (this.selectedTab === 1) {
          ChatPage({
            refreshTick: this.refreshTick,
            onChanged: () => { this.bump(); },
            onGoProfile: () => { this.selectedTab = 4; }
          })
        } else if (this.selectedTab === 2) {
          AgentsPage({
            refreshTick: this.refreshTick,
            onChanged: () => { this.bump(); }
          })
        } else if (this.selectedTab === 3) {
          AutomationPage({
            refreshTick: this.refreshTick,
            onChanged: () => { this.bump(); }
          })
        } else {
          ProfilePage({
            refreshTick: this.refreshTick,
            onChanged: () => { this.bump(); }
          })
        }
      }
      .width('100%')
      .height('100%')
      .padding({ bottom: 96 })

      Column() {
        TabBar({
          tabs: TABS,
          selected: this.selectedTab,
          onSelect: (index: number) => { this.selectedTab = index; }
        })
      }
      .width('100%')
      .padding({ left: 18, right: 18, bottom: 18 })
    }
    .width('100%')
    .height('100%')
    .linearGradient({
      angle: 180,
      colors: [[Glass.BG_TOP, 0.0], [Glass.BG_BOTTOM, 1.0]]
    })
  }
}
