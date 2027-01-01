import { defineStore } from 'pinia'
import { ref } from 'vue'
import client from '@/api/httpClient'
import type { MembershipResponse } from '@/types/membership'

export const useMembershipStore = defineStore('membership', () => {
  const memberships = ref<MembershipResponse[]>([])

  async function loadMemberships(projectId: number) {
    const response = await client.get<MembershipResponse[]>(
      `/api/projects/${projectId}/memberships`,
    )
    memberships.value = response.data
  }

  async function removeMembership(projectId: number, membershipId: number) {
    await client.delete(`/api/projects/${projectId}/memberships/${membershipId}`)
    memberships.value = memberships.value.filter((membership) => membership.id !== membershipId)
  }

  async function leaveProject(projectId: number) {
    await client.delete(`/api/projects/${projectId}/memberships/me`)
    clearMemberships()
  }

  function clearMemberships() {
    memberships.value = []
  }

  return {
    memberships,
    loadMemberships,
    removeMembership,
    leaveProject,
    clearMemberships,
  }
})
