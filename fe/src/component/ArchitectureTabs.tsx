import { ArchitectureTab } from '../model/Decision.ts'
import './ArchitectureTabs.css'

const TABS: { tab: ArchitectureTab; label: string; query: string }[] = [
  { tab: ArchitectureTab.ADR, label: 'ADR', query: '' },
  { tab: ArchitectureTab.WORKLOG, label: 'Worklog', query: '?tab=worklog' },
]

interface ArchitectureTabsProps {
  slug: string
  tab: ArchitectureTab
}

/** The ADR and Worklog tabs of the screen: plain text tabs like the circle's, the chosen one underlined. */
export function ArchitectureTabs({ slug, tab }: ArchitectureTabsProps) {
  const base = `/post/${encodeURIComponent(slug)}/architecture`
  return (
    <nav className="architecture-tabs" aria-label="결정 기록 탭">
      {TABS.map((item) => (
        <a key={item.tab} className="architecture-tab" href={`${base}${item.query}`}
          aria-current={tab === item.tab ? 'page' : undefined}>
          {item.label}
        </a>
      ))}
    </nav>
  )
}
