import { MyTemplates } from '../component/MyTemplates.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { UserSettingForm } from '../component/UserSettingForm.tsx'
import { returnToOf } from '../model/returnTo.ts'
import { returnPathOf } from '../model/route.ts'
import { homePathOf, storedSelectedCircle } from '../model/selectedCircle.ts'
import { userSetting } from '../model/userApi.ts'
import { useRemote } from '../model/useRemote.ts'

/**
 * Goes back to the page the visitor came from, loading it afresh so the header shows the saved titles; with no page of this site
 * to return to, the selected circle's main page or home (#149).
 */
function leave() {
  const target = returnPathOf(document.referrer, window.location.origin)
  window.location.assign(target === '/' ? homePathOf(storedSelectedCircle()) : target)
}

/** After a save, the page the sign-in started from (`returnTo`) when there is a valid one, else back as before (fe/DESIGN.md, D-3). */
function leaveAfterSave() {
  const target = returnToOf(window.location.search)
  if (target === null) {
    leave()
  } else {
    window.location.assign(target)
  }
}

/** After signing out the visitor starts over at home. */
function leaveSignedOut() {
  window.location.assign('/')
}

/** The personalization page: loads what the server holds for the signed-in user and shows it in the form, then 내 템플릿. */
export function UserSettingPage() {
  const setting = useRemote('user-setting', (signal) => userSetting(signal))
  switch (setting.state) {
    case 'loading':
      return <StatusMessage>불러오는 중…</StatusMessage>
    case 'failed':
      return <StatusMessage>사용자 정보를 불러오지 못했습니다.</StatusMessage>
    case 'loaded':
      return (
        <>
          <UserSettingForm setting={setting.value} onSaved={leaveAfterSave} onBack={leave} onSignedOut={leaveSignedOut} />
          <MyTemplates />
        </>
      )
  }
}
