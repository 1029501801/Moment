import { describe, expect, it } from 'vitest'
import { instantToLocalInput, localInputToInstant } from './date'

describe('time-zone conversion', () => {
  it('shows a server instant in the owner time zone', () => {
    expect(instantToLocalInput('2026-12-02T11:00:00Z', 'Asia/Shanghai'))
      .toBe('2026-12-02T19:00')
  })

  it('converts an owner-local schedule value back to an instant', () => {
    expect(localInputToInstant('2026-12-02T19:00', 'Asia/Shanghai'))
      .toBe('2026-12-02T11:00:00.000Z')
  })

  it('handles a time zone with daylight saving without using the device zone', () => {
    expect(localInputToInstant('2026-07-01T09:00', 'America/New_York'))
      .toBe('2026-07-01T13:00:00.000Z')
  })
})
