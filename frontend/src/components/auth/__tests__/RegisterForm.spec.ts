import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import RegisterForm from '@/components/auth/RegisterForm.vue'

const pushMock = vi.hoisted(() => vi.fn())
const authStoreMock = vi.hoisted(() => ({
  register: vi.fn<(email: string, password: string, userName: string) => Promise<void>>(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: { redirect: '/join/abc' } }),
  useRouter: () => ({ push: pushMock }),
}))
vi.mock('@/stores/authStore', () => ({ useAuthStore: () => authStoreMock }))

const LOGIN_WITH_REDIRECT = { name: 'login', query: { redirect: '/join/abc' } }

function mountForm() {
  return mount(RegisterForm, { global: { stubs: { RouterLink: RouterLinkStub } } })
}

describe('RegisterForm', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    authStoreMock.register.mockResolvedValue()
  })

  it('hands the requested page on to the login after registering', async () => {
    await mountForm().get('form').trigger('submit')
    await flushPromises()

    expect(pushMock).toHaveBeenCalledWith(LOGIN_WITH_REDIRECT)
  })

  it('hands the requested page on when switching to the login', () => {
    expect(mountForm().getComponent(RouterLinkStub).props('to')).toEqual(LOGIN_WITH_REDIRECT)
  })
})
