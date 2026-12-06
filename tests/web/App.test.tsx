import { describe, expect, it } from 'vitest'
import { apiBase } from '../../web/src/api'

describe('CallGuard API configuration', () => {
  it('uses the same-origin API unless explicitly configured', () => {
    expect(apiBase).toBe('/api')
  })
})
