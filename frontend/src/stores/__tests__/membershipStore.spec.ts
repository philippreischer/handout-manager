import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import client from '@/api/httpClient'
import { useMembershipStore } from '@/stores/membershipStore'
import type { MembershipResponse } from '@/types/membership'

const clientMock = vi.hoisted(() => ({
  get: vi.fn<typeof client.get>(),
  delete: vi.fn<typeof client.delete>(),
}))

vi.mock('@/api/httpClient', () => ({ default: clientMock }))

const PROJECT_ID = 7

// Neither sorted by id nor by user name, so any sorting in the store would show up.
const MEMBERSHIPS: MembershipResponse[] = [
  { id: 9, userName: 'Zora', nickName: null, membershipRole: 'GAME_MASTER', isCurrentUser: true },
  { id: 12, userName: 'Emil', nickName: 'Ärni', membershipRole: 'PLAYER', isCurrentUser: false },
  { id: 4, userName: 'Chris', nickName: null, membershipRole: 'PLAYER', isCurrentUser: false },
]

// Only the part of an Axios response the store reads.
function axiosResponse<T>(data: T) {
  return { data } as never
}

describe('membershipStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('loads the memberships of the given project in backend order', async () => {
    clientMock.get.mockResolvedValue(axiosResponse(MEMBERSHIPS))
    const store = useMembershipStore()

    await store.loadMemberships(PROJECT_ID)

    expect(clientMock.get).toHaveBeenCalledWith('/api/projects/7/memberships')
    expect(store.memberships).toEqual(MEMBERSHIPS)
  })

  it('clears the memberships', () => {
    const store = useMembershipStore()
    store.memberships = MEMBERSHIPS

    store.clearMemberships()

    expect(store.memberships).toEqual([])
  })

  it('removes only the given membership', async () => {
    clientMock.delete.mockResolvedValue(axiosResponse(undefined))
    const store = useMembershipStore()
    store.memberships = MEMBERSHIPS

    await store.removeMembership(PROJECT_ID, 12)

    expect(clientMock.delete).toHaveBeenCalledWith('/api/projects/7/memberships/12')
    expect(store.memberships.map((membership) => membership.id)).toEqual([9, 4])
  })

  it('keeps the memberships when removing fails', async () => {
    clientMock.delete.mockRejectedValue(new Error('Forbidden'))
    const store = useMembershipStore()
    store.memberships = MEMBERSHIPS

    await expect(store.removeMembership(PROJECT_ID, 12)).rejects.toThrow('Forbidden')

    expect(store.memberships).toEqual(MEMBERSHIPS)
  })

  it('clears the memberships after leaving', async () => {
    clientMock.delete.mockResolvedValue(axiosResponse(undefined))
    const store = useMembershipStore()
    store.memberships = MEMBERSHIPS

    await store.leaveProject(PROJECT_ID)

    expect(clientMock.delete).toHaveBeenCalledWith('/api/projects/7/memberships/me')
    expect(store.memberships).toEqual([])
  })
})
