import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import InviteLinkSection from '@/components/project/invite/InviteLinkSection.vue'
import type { InviteLinkResponse } from '@/types/inviteLink'

const inviteLinkStoreMock = vi.hoisted(() => ({
  inviteLink: null as InviteLinkResponse | null,
  loadInviteLink: vi.fn<(projectId: number) => Promise<void>>(),
  createInviteLink: vi.fn<(projectId: number) => Promise<void>>(),
  deleteInviteLink: vi.fn<(projectId: number) => Promise<void>>(),
}))

vi.mock('@/stores/inviteLinkStore', () => ({
  useInviteLinkStore: () => inviteLinkStoreMock,
}))

const writeTextMock = vi.fn<(text: string) => Promise<void>>()
const PROJECT_ID = 7

// No trailing Z: read as local time, so the shown date is the same in every time zone.
const INVITE_LINK: InviteLinkResponse = {
  token: 'active-token',
  expiresAt: '2027-01-04T17:18:00',
}

async function clickButton(wrapper: VueWrapper, label: string) {
  const button = wrapper.findAll('button').find((candidate) => candidate.text() === label)
  if (!button) throw new Error(`No button "${label}"`)

  await button.trigger('click')
  await flushPromises()
}

describe('InviteLinkSection', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    inviteLinkStoreMock.inviteLink = INVITE_LINK
    inviteLinkStoreMock.loadInviteLink.mockResolvedValue()
    inviteLinkStoreMock.createInviteLink.mockResolvedValue()
    inviteLinkStoreMock.deleteInviteLink.mockResolvedValue()
    writeTextMock.mockResolvedValue()
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: writeTextMock },
      configurable: true,
    })
  })

  it('shows the full join link and its expiry', async () => {
    const wrapper = mount(InviteLinkSection, { props: { projectId: PROJECT_ID } })
    await flushPromises()

    expect(inviteLinkStoreMock.loadInviteLink).toHaveBeenCalledWith(PROJECT_ID)
    expect(wrapper.get('input').element.value).toBe(`${window.location.origin}/join/active-token`)
    expect(wrapper.text()).toContain('Valid until 4 Jan 2027, 17:18')
  })

  it('offers to create a link when there is none', async () => {
    inviteLinkStoreMock.inviteLink = { token: null, expiresAt: null }

    const wrapper = mount(InviteLinkSection, { props: { projectId: PROJECT_ID } })
    await flushPromises()

    expect(wrapper.find('input').exists()).toBe(false)
    expect(wrapper.text()).toContain('Create invite link')
  })

  it('copies the link and confirms it', async () => {
    const wrapper = mount(InviteLinkSection, { props: { projectId: PROJECT_ID } })
    await flushPromises()

    await clickButton(wrapper, 'Copy')

    expect(writeTextMock).toHaveBeenCalledWith(`${window.location.origin}/join/active-token`)
    expect(wrapper.text()).toContain('Copied')
  })

  it('resets the copied state after renewing', async () => {
    const wrapper = mount(InviteLinkSection, { props: { projectId: PROJECT_ID } })
    await flushPromises()

    await clickButton(wrapper, 'Copy')

    expect(wrapper.text()).toContain('Copied')

    await clickButton(wrapper, 'Renew')

    expect(inviteLinkStoreMock.createInviteLink).toHaveBeenCalledWith(PROJECT_ID)
    expect(wrapper.text()).not.toContain('Copied')
  })

  it('shows no link when loading fails', async () => {
    inviteLinkStoreMock.loadInviteLink.mockRejectedValue(new Error('Network down'))

    const wrapper = mount(InviteLinkSection, { props: { projectId: PROJECT_ID } })
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('Could not load the invite link.')
    expect(wrapper.find('input').exists()).toBe(false)
  })

  it('keeps the link and shows an error when disabling fails', async () => {
    inviteLinkStoreMock.deleteInviteLink.mockRejectedValue(new Error('Network down'))

    const wrapper = mount(InviteLinkSection, { props: { projectId: PROJECT_ID } })
    await flushPromises()

    await clickButton(wrapper, 'Disable')

    expect(inviteLinkStoreMock.deleteInviteLink).toHaveBeenCalledWith(PROJECT_ID)
    expect(wrapper.get('[role="alert"]').text()).toBe('Could not disable the invite link.')
    expect(wrapper.get('input').element.value).toBe(`${window.location.origin}/join/active-token`)
  })
})
