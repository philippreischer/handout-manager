import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import router from '@/router'

describe('router', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('remembers the requested page when login is required', async () => {
    await router.push('/join/abc')

    expect(router.currentRoute.value.name).toBe('login')
    expect(router.currentRoute.value.query.redirect).toBe('/join/abc')
  })
})
