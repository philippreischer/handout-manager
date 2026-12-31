import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import LoginForm from '@/components/auth/LoginForm.vue'

const routerMock = vi.hoisted(() => ({
  query: {} as Record<string, string>,
  push: vi.fn(),
}))
const authStoreMock = vi.hoisted(() => ({
  login: vi.fn<(email: string, password: string) => Promise<void>>(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: routerMock.query }),
  useRouter: () => ({ push: routerMock.push }),
}))
vi.mock('@/stores/authStore', () => ({ useAuthStore: () => authStoreMock }))

function mountForm() {
  return mount(LoginForm, { global: { stubs: { RouterLink: RouterLinkStub } } })
}

async function submitForm() {
  await mountForm().get('form').trigger('submit')
  await flushPromises()
}

describe('LoginForm', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routerMock.query = {}
    authStoreMock.login.mockResolvedValue()
  })

  it('returns to the requested page after signing in', async () => {
    routerMock.query = { redirect: '/join/abc' }

    await submitForm()

    expect(routerMock.push).toHaveBeenCalledWith('/join/abc')
  })

  it('goes home without a requested page', async () => {
    await submitForm()

    expect(routerMock.push).toHaveBeenCalledWith({ name: 'home' })
  })

  it('goes home instead of to a foreign site', async () => {
    routerMock.query = { redirect: '//example.com' }

    await submitForm()

    expect(routerMock.push).toHaveBeenCalledWith({ name: 'home' })
  })

  it('hands the requested page on to the registration', () => {
    routerMock.query = { redirect: '/join/abc' }

    const targets = mountForm()
      .findAllComponents(RouterLinkStub)
      .map((link) => link.props('to'))

    expect(targets).toContainEqual({ name: 'register', query: { redirect: '/join/abc' } })
  })
})
