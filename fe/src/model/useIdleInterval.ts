import { DEFAULT_IDLE_INTERVAL } from './UserSetting.ts'
import { userSetting } from './userApi.ts'
import { useRemote } from './useRemote.ts'

/** The minutes without typing after which the editor counts as idle: the user's setting, the default while it loads or cannot be read. */
export function useIdleInterval(): number {
  const setting = useRemote('idle-interval', (signal) => userSetting(signal))
  return setting.state === 'loaded' ? setting.value.idleInterval : DEFAULT_IDLE_INTERVAL
}
