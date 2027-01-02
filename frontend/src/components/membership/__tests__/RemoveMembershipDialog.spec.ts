import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import RemoveMembershipDialog from '@/components/membership/RemoveMembershipDialog.vue'
import type { InviteLinkResponse } from '@/types/inviteLink'
import type { MembershipResponse } from '@/types/membership'

const membershipStoreMock = vi.hoisted(() => ({
  removeMembership: vi.fn<(projectId: number, membershipId: number) => Promise<void>>(),
}))
const inviteLinkStoreMock = vi.hoisted(() => ({
  inviteLink: null as InviteLinkResponse | null,
  loadInviteLink: vi.fn<(projectId: number) => Promise<void>>(),
  createInviteLink: vi.fn<(projectId: number) => Promise<void>>(),
}))

vi.mock('@/stores/membershipStore', () => ({ useMembershipStore: () => membershipStoreMock }))
vi.mock('@/stores/inviteLinkStore', () => ({ useInviteLinkStore: () => inviteLinkStoreMock }))

const closeMock = vi.fn()
const PROJECT_ID = 7
const BEN: MembershipResponse = {
  id: 4,
  userName: 'Ben',
  nickName: 'Van Richten',
  membershipRole: 'PLAYER',
  isCurrentUser: false,
}

async function mountDialog() {
  const wrapper = mount(RemoveMembershipDialog, {
    props: { projectId: PROJECT_ID, membership: BEN },
  })
  await flushPromises()
  return wrapper
}

describe('RemoveMembershipDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    // The test environment does not implement opening and closing a dialog.
    HTMLDialogElement.prototype.showModal = vi.fn()
    HTMLDialogElement.prototype.close = closeMock
    inviteLinkStoreMock.inviteLink = { token: 'active-token', expiresAt: '2027-01-04T17:18:00Z' }
    inviteLinkStoreMock.loadInviteLink.mockResolvedValue()
    inviteLinkStoreMock.createInviteLink.mockResolvedValue()
    membershipStoreMock.removeMembership.mockResolvedValue()
  })

  it('renews the link when the box is ticked', async () => {
    const wrapper = await mountDialog()

    await wrapper.get('input[type="checkbox"]').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(inviteLinkStoreMock.createInviteLink).toHaveBeenCalledWith(PROJECT_ID)
    expect(membershipStoreMock.removeMembership).toHaveBeenCalledWith(PROJECT_ID, BEN.id)
  })

  it('stays open when removing fails', async () => {
    membershipStoreMock.removeMembership.mockRejectedValue(new Error('Network down'))
    const wrapper = await mountDialog()

    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('Could not remove the member.')
    expect(closeMock).not.toHaveBeenCalled()
  })
})
