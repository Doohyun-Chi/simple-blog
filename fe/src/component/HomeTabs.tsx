import { Button } from 'design-system'
import { HomeTab } from '../model/HomeTab.ts'
import './HomeTabs.css'

const TAB_LABELS: Record<HomeTab, string> = { [HomeTab.HIGHLIGHTS]: '주목할 글', [HomeTab.RECENT]: '최근 글' }

interface HomeTabsProps {
  tab: HomeTab
  onChoose: (tab: HomeTab) => void
}

/** The two lists of the front page as a group of text buttons, like the view toggle of the post list; the chosen one is highlighted. */
export function HomeTabs({ tab, onChoose }: HomeTabsProps) {
  return (
    <div className="home-tabs" role="group" aria-label="첫 화면">
      {Object.values(HomeTab).map((value) => (
        <Button key={value} variant={tab === value ? 'primary' : 'ghost'} aria-pressed={tab === value} onClick={() => onChoose(value)}>
          {TAB_LABELS[value]}
        </Button>
      ))}
    </div>
  )
}
