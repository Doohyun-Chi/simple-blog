import { IconLayoutSidebarRightExpand } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { type ReactNode, useEffect, useRef } from 'react'
import { AsideHide, AsideShown } from '../model/asideShown.ts'
import { useAsideShown } from '../model/useAsideShown.ts'
import './AsideArea.css'

/**
 * The info area on the right, which the reader can hide to give the reading area the full width. Hiding keeps it mounted; its
 * hide button is in its list, and the handle at the top right brings it back. Narrow screens always show it, with no buttons.
 */
export function AsideArea({ children }: { children: ReactNode }) {
  const { shown, mounted, narrow, hide, show } = useAsideShown()
  const aside = useRef<HTMLElement>(null)
  const showButton = useRef<HTMLButtonElement>(null)
  const moveFocus = useRef(false)
  useEffect(() => {
    // The focus goes to the button that just appeared, the reader's next step; a change from elsewhere (a resize) moves nothing.
    if (!moveFocus.current) {
      return
    }
    moveFocus.current = false
    const target = shown ? aside.current?.querySelector<HTMLElement>('.aside-hide') : showButton.current
    target?.focus({ preventScroll: true })
  }, [shown])
  const withButtons = !narrow
  const hideFromList = () => {
    moveFocus.current = true
    hide()
  }
  return (
    <>
      <aside ref={aside} className="contents-aside" aria-label="최근 글" hidden={!shown}>
        <div className="contents-aside-content">
          <AsideHide value={withButtons ? hideFromList : null}>
            <AsideShown value={shown}>{mounted && children}</AsideShown>
          </AsideHide>
        </div>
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
