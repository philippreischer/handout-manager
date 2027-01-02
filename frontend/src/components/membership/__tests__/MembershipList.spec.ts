import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import MembershipList from '@/components/membership/MembershipList.vue'
import type { MembershipResponse } from '@/types/membership'

const membershipStoreMock = vi.hoisted(() => ({
  memberships: [] as MembershipResponse[],
  loadMemberships: vi.fn<(projectId: number) => Promise<void>>(),
}))

vi.mock('@/stores/membershipStore', () => ({
  useMembershipStore: () => membershipStoreMock,
}))

const PROJECT_ID = 7

const BEN: MembershipResponse = {
  id: 4,
  userName: 'Ben',
  nickName: 'Van Richten',
  membershipRole: 'PLAYER',
  isCurrentUser: false,
}

const CHRIS: MembershipResponse = {
  id: 5,
  userName: 'Chris',
  nickName: null,
  membershipRole: 'PLAYER',
  isCurrentUser: true,
}

const ZORA: MembershipResponse = {
  id: 9,
  userName: 'Zora',
  nickName: null,
  membershipRole: 'GAME_MASTER',
  isCurrentUser: true,
}

describe('MembershipList', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    membershipStoreMock.memberships = []
    membershipStoreMock.loadMemberships.mockResolvedValue()
  })

  it('loads the memberships of its project', () => {
    mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })

    expect(membershipStoreMock.loadMemberships).toHaveBeenCalledWith(PROJECT_ID)
  })

  it('shows display name, user name and role', async () => {
    membershipStoreMock.memberships = [BEN]
    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })
    await flushPromises()

    const entry = wrapper.get('li').text()

    expect(entry).toContain('Van Richten')
    expect(entry).toContain('Ben')
    expect(entry).toContain('Player')
  })

  it('shows the user name only once without a nickname', async () => {
    membershipStoreMock.memberships = [CHRIS]
    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })
    await flushPromises()

    expect(wrapper.get('li').text().match(/Chris/g)).toHaveLength(1)
  })

  it('marks only the current user', async () => {
    membershipStoreMock.memberships = [BEN, CHRIS]
    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })
    await flushPromises()

    const marked = wrapper.findAll('li').map((entry) => entry.text().includes('(you)'))

    expect(marked).toEqual([false, true])
  })

  it('hides memberships of another project while loading', () => {
    membershipStoreMock.memberships = [BEN]

    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })

    expect(wrapper.text()).toContain('Loading members…')
    expect(wrapper.find('li').exists()).toBe(false)
  })

  it('shows an error instead of the list when loading fails', async () => {
    membershipStoreMock.memberships = [BEN]
    membershipStoreMock.loadMemberships.mockRejectedValue(new Error('Network down'))
    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toBe('Could not load members.')
    expect(wrapper.find('li').exists()).toBe(false)
  })

  it('lets the game master remove players but not themselves', async () => {
    membershipStoreMock.memberships = [ZORA, BEN]
    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: true } })
    await flushPromises()

    const labels = wrapper.findAll('button').map((button) => button.attributes('aria-label'))

    expect(labels).toEqual(['Remove Van Richten'])
  })

  it('offers players no way to remove others', async () => {
    membershipStoreMock.memberships = [ZORA, BEN]
    const wrapper = mount(MembershipList, { props: { projectId: PROJECT_ID, isGameMaster: false } })
    await flushPromises()

    expect(wrapper.find('button').exists()).toBe(false)
  })
})
