import { IconLayoutSidebarRightCollapse, IconLayoutSidebarRightExpand } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { type ReactNode, useEffect, useRef } from 'react'
import { AsideShown } from '../model/asideShown.ts'
import { useAsideShown } from '../model/useAsideShown.ts'
import './AsideArea.css'

/**
 * The info area on the right, which the reader can hide to give the reading area the full width. Hiding keeps it mounted; the
 * handle at the right edge brings it back. Narrow screens always show it, with no buttons.
 */
export function AsideArea({ children }: { children: ReactNode }) {
  const { shown, mounted, narrow, hide, show } = useAsideShown()
  const hideButton = useRef<HTMLButtonElement>(null)
  const showButton = useRef<HTMLButtonElement>(null)
  const moveFocus = useRef(false)
  useEffect(() => {
    // The focus goes to the button that just appeared, the reader's next step; a change from elsewhere (a resize) moves nothing.
    if (moveFocus.current) {
      moveFocus.current = false
      const next = shown ? hideButton : showButton
      next.current?.focus()
    }
  }, [shown])
  const withButtons = !narrow
  return (
    <>
      <aside className="contents-aside" aria-label="최근 글" hidden={!shown}>
        <div className="contents-aside-content">
          <AsideShown value={shown}>{mounted && children}</AsideShown>
        </div>
        {withButtons && (
          <div className="contents-aside-toggle">
            <IconButton ref={hideButton} className="aside-hide" icon={IconLayoutSidebarRightCollapse} label="정보 영역 숨기기"
              onClick={() => {
                moveFocus.current = true
                hide()
              }} />
          </div>
        )}
      </aside>
      {withButtons && !shown && (
        <IconButton ref={showButton} className="aside-show" icon={IconLayoutSidebarRightExpand} label="정보 영역 보기"
          onClick={() => {
            moveFocus.current = true
            show()
          }} />
      )}
    </>
  )
}
