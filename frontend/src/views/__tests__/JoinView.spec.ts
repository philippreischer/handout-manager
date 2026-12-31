import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { AxiosError } from 'axios'
import JoinView from '@/views/JoinView.vue'
import type { InvitePreviewResponse } from '@/types/inviteLink'
import type { ProjectResponse } from '@/types/project'

const replaceMock = vi.hoisted(() => vi.fn())
const inviteLinkStoreMock = vi.hoisted(() => ({
  invitePreview: null as InvitePreviewResponse | null,
  loadInvitePreview: vi.fn<(token: string) => Promise<void>>(),
  joinProject: vi.fn<(token: string, nickName: string) => Promise<ProjectResponse>>(),
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ params: { token: 'active-token' } }),
  useRouter: () => ({ replace: replaceMock }),
}))
vi.mock('@/stores/inviteLinkStore', () => ({
  useInviteLinkStore: () => inviteLinkStoreMock,
}))

const PREVIEW: InvitePreviewResponse = {
  projectId: 7,
  projectName: 'Curse of Strahd',
  gameSystem: 'D&D 5e',
  isMember: false,
}
// A different id than in the preview, to show that the returned project is used.
const JOINED_PROJECT: ProjectResponse = {
  id: 12,
  name: 'Curse of Strahd',
  gameSystem: 'D&D 5e',
  description: null,
  membershipRole: 'PLAYER',
}

function httpError(status: number) {
  return new AxiosError('Request failed', undefined, undefined, undefined, { status } as never)
}

async function mountView() {
  const wrapper = mount(JoinView, { global: { stubs: { RouterLink: RouterLinkStub } } })
  await flushPromises()
  return wrapper
}

describe('JoinView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    inviteLinkStoreMock.invitePreview = PREVIEW
    inviteLinkStoreMock.loadInvitePreview.mockResolvedValue()
    inviteLinkStoreMock.joinProject.mockResolvedValue(JOINED_PROJECT)
  })

  it('shows the project without joining it', async () => {
    const wrapper = await mountView()

    expect(inviteLinkStoreMock.loadInvitePreview).toHaveBeenCalledWith('active-token')
    expect(wrapper.text()).toContain('Curse of Strahd')
    expect(wrapper.text()).toContain('D&D 5e')
    expect(inviteLinkStoreMock.joinProject).not.toHaveBeenCalled()
    expect(replaceMock).not.toHaveBeenCalled()
  })

  it('joins with the nickname and opens the project', async () => {
    const wrapper = await mountView()

    await wrapper.get('input').setValue('Van Richten')
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(inviteLinkStoreMock.joinProject).toHaveBeenCalledWith('active-token', 'Van Richten')
    expect(replaceMock).toHaveBeenCalledWith({ name: 'project', params: { projectId: 12 } })
  })

  it('sends members straight to the project', async () => {
    inviteLinkStoreMock.invitePreview = { ...PREVIEW, isMember: true }

    await mountView()

    expect(replaceMock).toHaveBeenCalledWith({ name: 'project', params: { projectId: 7 } })
  })

  it.each([
    [404, 'This invite link is not valid.'],
    [410, 'This invite link has expired. Ask your game master for a new one.'],
  ])('explains status %i and shows no form', async (status, message) => {
    inviteLinkStoreMock.loadInvitePreview.mockRejectedValue(httpError(status))

    const wrapper = await mountView()

    expect(wrapper.get('[role="alert"]').text()).toBe(message)
    expect(wrapper.find('form').exists()).toBe(false)
  })

  it('keeps the form when the link expires before joining', async () => {
    inviteLinkStoreMock.joinProject.mockRejectedValue(httpError(410))
    const wrapper = await mountView()

    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toContain('has expired')
    expect(wrapper.find('form').exists()).toBe(true)
    expect(replaceMock).not.toHaveBeenCalled()
  })

  it('locks the button while joining', async () => {
    // Never resolves, so the request stays in flight.
    inviteLinkStoreMock.joinProject.mockReturnValue(new Promise(() => {}))
    const wrapper = await mountView()

    await wrapper.get('form').trigger('submit')

    expect(wrapper.get('button[type="submit"]').attributes('disabled')).toBeDefined()
  })
})
