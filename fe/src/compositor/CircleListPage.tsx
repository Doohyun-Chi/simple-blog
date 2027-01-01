import { CircleCreateForm } from '../component/CircleCreateForm.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { circleTabPathOf } from '../model/routePath.ts'
import { listOfCircles } from '../model/circleApi.ts'
import { useRemote } from '../model/useRemote.ts'
import { type Circle, CircleTab } from '../model/Circle.ts'
import { Text } from 'design-system'
import './CircleListPage.css'

/** Goes to the general screen of the circle that was just made, where its Captain starts. */
function openCreated(circle: Circle) {
  window.location.assign(circleTabPathOf(circle.slug, CircleTab.GENERAL))
}

/** The circles of the signed-in user, then the form for a new one. Each circle opens its main page. */
export function CircleListPage() {
  const circles = useRemote('circles', (signal) => listOfCircles(signal))
  return (
    <section className="circle-list-page" aria-label="써클">
      <Text variant="heading">써클</Text>
      {circles.state === 'loading' && <StatusMessage>불러오는 중…</StatusMessage>}
      {circles.state === 'failed' && <StatusMessage>써클 목록을 불러오지 못했습니다.</StatusMessage>}
      {circles.state === 'loaded' && circles.value.circles.length === 0 && <StatusMessage>아직 속한 써클이 없습니다.</StatusMessage>}
      {circles.state === 'loaded' && (
        <ul className="circle-list">
          {circles.value.circles.map((circle) => (
            <li key={circle.id}>
              <a href={circleTabPathOf(circle.slug, CircleTab.MAIN)}>{circle.name}</a>
            </li>
          ))}
        </ul>
      )}
      <CircleCreateForm onCreated={openCreated} />
    </section>
  )
}
