import { Button } from 'design-system'
import { HomeTab } from '../model/HomeTab.ts'
import './HomeTabs.css'

const TAB_LABELS: Record<HomeTab, string> = { [HomeTab.HIGHLIGHTS]: '주목할 글', [HomeTab.RECENT]: '최근 글' }

interface HomeTabsProps {
  tab: HomeTab
  onChoose: (tab: HomeTab) => void
  /** The name of the group for screen readers: the front page's, or a circle's. */
  label?: string
}

/** The two lists of the front page as a group of text buttons, like the view toggle of the post list; the chosen one has a shadowed underline. */
export function HomeTabs({ tab, onChoose, label = '첫 화면' }: HomeTabsProps) {
  return (
    <div className="home-tabs" role="group" aria-label={label}>
      {Object.values(HomeTab).map((value) => (
        <Button key={value} variant="ghost" aria-pressed={tab === value} onClick={() => onChoose(value)}>
          {TAB_LABELS[value]}
        </Button>
      ))}
    </div>
  )
}
