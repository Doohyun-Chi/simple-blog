import type { WorklogUsage } from './worklog.ts'

/** The calls and tokens of one or more models added up. */
export interface UsageTotals {
  callCount: number
  outputTokens: number
  cacheReadTokens: number
  cacheWriteTokens: number
  uncachedInputTokens: number
}

const EMPTY: UsageTotals = { callCount: 0, outputTokens: 0, cacheReadTokens: 0, cacheWriteTokens: 0, uncachedInputTokens: 0 }

/** The sum of two totals. */
function addedOf(sum: UsageTotals, item: UsageTotals): UsageTotals {
  return {
    callCount: sum.callCount + item.callCount,
    outputTokens: sum.outputTokens + item.outputTokens,
    cacheReadTokens: sum.cacheReadTokens + item.cacheReadTokens,
    cacheWriteTokens: sum.cacheWriteTokens + item.cacheWriteTokens,
    uncachedInputTokens: sum.uncachedInputTokens + item.uncachedInputTokens,
  }
}

/** The sum of the usage of each model: the row an agent shows for all its models. */
export function usageTotalsOf(usage: readonly WorklogUsage[]): UsageTotals {
  return usage.reduce<UsageTotals>((sum, item) => addedOf(sum, item), EMPTY)
}

/** The sum of several totals, such as the agents' rows for the row that adds them all up. */
export function sumOf(rows: readonly UsageTotals[]): UsageTotals {
  return rows.reduce<UsageTotals>((sum, item) => addedOf(sum, item), EMPTY)
}
