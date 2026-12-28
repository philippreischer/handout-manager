import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import client from '@/api/httpClient'
import { useInviteLinkStore } from '@/stores/inviteLinkStore'
import type { InviteLinkResponse } from '@/types/inviteLink'

const clientMock = vi.hoisted(() => ({
  get: vi.fn<typeof client.get>(),
  post: vi.fn<typeof client.post>(),
  delete: vi.fn<typeof client.delete>(),
}))

vi.mock('@/api/httpClient', () => ({ default: clientMock }))

const PROJECT_ID = 7

const INVITE_LINK: InviteLinkResponse = {
  token: 'active-token',
  expiresAt: '2027-01-04T17:18:00Z',
}
const NEW_INVITE_LINK: InviteLinkResponse = {
  token: 'new-active-token',
  expiresAt: '2027-02-04T17:18:00Z',
}

// Only the part of an Axios response the store reads.
function axiosResponse<T>(data: T) {
  return { data } as never
}

describe('inviteLinkStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('loads the invite link of the project', async () => {
    clientMock.get.mockResolvedValue(axiosResponse(INVITE_LINK))
    const store = useInviteLinkStore()

    await store.loadInviteLink(PROJECT_ID)

    expect(clientMock.get).toHaveBeenCalledWith('/api/projects/7/invite-link')
    expect(store.inviteLink).toEqual(INVITE_LINK)
  })

  it('replaces the link when a new one is created', async () => {
    clientMock.post.mockResolvedValue(axiosResponse(NEW_INVITE_LINK))
    const store = useInviteLinkStore()
    store.inviteLink = INVITE_LINK

    await store.createInviteLink(PROJECT_ID)

    expect(clientMock.post).toHaveBeenCalledWith('/api/projects/7/invite-link')
    expect(store.inviteLink).toEqual(NEW_INVITE_LINK)
  })

  it('removes the link after deleting it', async () => {
    clientMock.delete.mockResolvedValue(axiosResponse(undefined))
    const store = useInviteLinkStore()
    store.inviteLink = INVITE_LINK

    await store.deleteInviteLink(PROJECT_ID)

    expect(clientMock.delete).toHaveBeenCalledWith('/api/projects/7/invite-link')
    expect(store.inviteLink).toBeNull()
  })

  it('keeps list and current project when deleting fails', async () => {
    clientMock.delete.mockRejectedValue(new Error('Forbidden'))
    const store = useInviteLinkStore()
    store.inviteLink = INVITE_LINK

    await expect(store.deleteInviteLink(PROJECT_ID)).rejects.toThrow('Forbidden')

    expect(store.inviteLink).toEqual(INVITE_LINK)
  })
})
