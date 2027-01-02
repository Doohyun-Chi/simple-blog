import { describe, expect, it } from 'vitest'
import { ApiError } from './apiClient.ts'
import { readFailureOf } from './useMessageRead.ts'

describe('readFailureOf', () => {
  it('a refusal with 401 means the login expired', () => {
    expect(readFailureOf(new ApiError('unauthorized', 401))).toBe('signedOut')
  })

  it('any other refusal or error is a plain failure', () => {
    expect(readFailureOf(new ApiError('server', 500))).toBe('failed')
    expect(readFailureOf(new Error('network'))).toBe('failed')
  })
})
