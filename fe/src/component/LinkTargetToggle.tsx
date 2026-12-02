import { Button } from 'design-system'
import { LinkTarget } from '../model/postLink.ts'
import './LinkTargetToggle.css'

interface LinkTargetToggleProps {
  target: LinkTarget
  onChoose: (target: LinkTarget) => void
}

const TARGET_LABELS: Record<LinkTarget, string> = {
  [LinkTarget.INTERNAL]: '블로그 글',
  [LinkTarget.HEADING]: '문서 내 제목',
  [LinkTarget.EXTERNAL]: '외부 링크',
}

/** Three buttons choosing what the link points to; the chosen one is highlighted. */
export function LinkTargetToggle({ target, onChoose }: LinkTargetToggleProps) {
  return (
    <div className="link-target-toggle" role="group" aria-label="링크 대상">
      {Object.values(LinkTarget).map((each) => (
        <Button key={each} size="sm" variant={each === target ? 'primary' : 'ghost'} aria-pressed={each === target}
          onClick={() => onChoose(each)}>{TARGET_LABELS[each]}</Button>
      ))}
    </div>
  )
}
