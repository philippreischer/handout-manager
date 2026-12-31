import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import client from '@/api/httpClient'
import { useInviteLinkStore } from '@/stores/inviteLinkStore'
import type { InviteLinkResponse, InvitePreviewResponse } from '@/types/inviteLink'
import type { ProjectResponse } from '@/types/project'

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

const INVITE_PREVIEW: InvitePreviewResponse = {
  projectId: 7,
  projectName: 'Curse of Strahd',
  gameSystem: null,
  isMember: false,
}
const JOINED_PROJECT: ProjectResponse = {
  id: 7,
  name: 'Curse of Strahd',
  gameSystem: null,
  description: null,
  membershipRole: 'PLAYER',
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

  it('loads the preview for a token', async () => {
    clientMock.get.mockResolvedValue(axiosResponse(INVITE_PREVIEW))
    const store = useInviteLinkStore()

    await store.loadInvitePreview('active-token')

    expect(clientMock.get).toHaveBeenCalledWith('/api/invite-links/active-token')
    expect(store.invitePreview).toEqual(INVITE_PREVIEW)
  })

  it('keeps a manipulated token inside its path segment', async () => {
    clientMock.get.mockResolvedValue(axiosResponse(INVITE_PREVIEW))
    const store = useInviteLinkStore()

    await store.loadInvitePreview('../projects/5')

    expect(clientMock.get).toHaveBeenCalledWith('/api/invite-links/..%2Fprojects%2F5')
  })

  it('sends the nickname when joining and returns the project', async () => {
    clientMock.post.mockResolvedValue(axiosResponse(JOINED_PROJECT))
    const store = useInviteLinkStore()

    const result = await store.joinProject('active-token', 'Van Richten')

    expect(clientMock.post).toHaveBeenCalledWith('/api/invite-links/active-token/memberships', {
      nickName: 'Van Richten',
    })
    expect(result).toEqual(JOINED_PROJECT)
  })
})
