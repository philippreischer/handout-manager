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

  function clearMemberships() {
    memberships.value = []
  }

  return {
    memberships,
    loadMemberships,
    clearMemberships,
  }
})
