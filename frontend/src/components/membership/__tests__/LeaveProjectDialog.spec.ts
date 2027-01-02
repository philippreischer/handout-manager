import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LeaveProjectDialog from '@/components/membership/LeaveProjectDialog.vue'

const replaceMock = vi.hoisted(() => vi.fn())
const membershipStoreMock = vi.hoisted(() => ({
  leaveProject: vi.fn<(projectId: number) => Promise<void>>(),
}))

vi.mock('vue-router', () => ({ useRouter: () => ({ replace: replaceMock }) }))
vi.mock('@/stores/membershipStore', () => ({ useMembershipStore: () => membershipStoreMock }))

const PROJECT_ID = 7

async function submitDialog() {
  const wrapper = mount(LeaveProjectDialog, {
    props: { projectId: PROJECT_ID, projectName: 'Curse of Strahd' },
  })
  await wrapper.get('form').trigger('submit')
  await flushPromises()
  return wrapper
}

describe('LeaveProjectDialog', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    // The test environment does not implement opening a dialog.
    HTMLDialogElement.prototype.showModal = vi.fn()
    membershipStoreMock.leaveProject.mockResolvedValue()
  })

  it('leaves the project and goes back to the overview', async () => {
    await submitDialog()

    expect(membershipStoreMock.leaveProject).toHaveBeenCalledWith(PROJECT_ID)
    expect(replaceMock).toHaveBeenCalledWith({ name: 'projects' })
  })

  it('stays on the page when leaving fails', async () => {
    membershipStoreMock.leaveProject.mockRejectedValue(new Error('Network down'))

    const wrapper = await submitDialog()

    expect(wrapper.get('[role="alert"]').text()).toBe('Could not leave the project.')
    expect(replaceMock).not.toHaveBeenCalled()
  })
})
