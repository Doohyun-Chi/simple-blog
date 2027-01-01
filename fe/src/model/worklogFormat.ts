import { withoutTrailing } from './edgeCharacters.ts'

/** Korean, as the screen shows a duration: `1시간 10분`, `25분`, and `1분 미만` below a minute. */
export function durationTextOf(seconds: number): string {
  if (seconds === 0) {
    return '0분'
  }
  if (seconds < 60) {
    return '1분 미만'
  }
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  if (hours === 0) {
    return `${minutes}분`
  }
  return minutes === 0 ? `${hours}시간` : `${hours}시간 ${minutes}분`
}

/** A plain count with thousands separators, as the call counts and the full token values show it. */
export function countTextOf(value: number): string {
  return value.toLocaleString('en-US')
}

/** Drops the zeros after a decimal point and the point itself, so `1.0만` reads `1만`; a whole number is left as it is. */
function trimmedOf(value: string): string {
  if (!value.includes('.')) {
    return value
  }
  const trimmed = withoutTrailing(value, '0')
  return trimmed.endsWith('.') ? trimmed.slice(0, -1) : trimmed
}

/**
 * A token count shortened for reading: below 10,000 as it is; below 100,000 in 만 with one decimal (`1.2만`); below 100,000,000 in
 * whole 만 (`3,891만`); above that in 억 with two decimals (`2.78억`).
 */
export function tokenTextOf(value: number): string {
  if (value < 10000) {
    return countTextOf(value)
  }
  if (value < 100000) {
    return `${trimmedOf((Math.floor(value / 1000) / 10).toFixed(1))}만`
  }
  if (value < 100000000) {
    return `${countTextOf(Math.floor(value / 10000))}만`
  }
  return `${trimmedOf((value / 100000000).toFixed(2))}억`
}
