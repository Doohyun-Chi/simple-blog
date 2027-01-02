import { act } from '@testing-library/react'
import { alert } from 'design-system'
import { afterEach, describe, expect, it } from 'vitest'

/** The OK buttons of the alerts on the page right now. */
const openAlerts = () => [...document.body.querySelectorAll('button')].filter((button) => button.textContent === '확인')

afterEach(() => {
  document.body.innerHTML = ''
})

// Pins what the design system does today, which the ADR screen relies on: the alerts that are open stack up, so two can show.
describe('design-system alert', () => {
  it('a second alert stacks above an open one, so two can show at once', async () => {
    void alert('first')
    void alert('second')
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 0))
    })
    expect(openAlerts()).toHaveLength(2)
  })
})
