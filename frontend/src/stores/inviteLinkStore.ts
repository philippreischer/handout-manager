import { defineStore } from 'pinia'
import { ref } from 'vue'
import client from '@/api/httpClient'
import type { InviteLinkResponse } from '@/types/inviteLink'

export const useInviteLinkStore = defineStore('inviteLink', () => {
  const inviteLink = ref<InviteLinkResponse | null>(null)

  async function loadInviteLink(projectId: number) {
    const response = await client.get<InviteLinkResponse>(`/api/projects/${projectId}/invite-link`)
    inviteLink.value = response.data
  }

  async function createInviteLink(projectId: number) {
    const response = await client.post<InviteLinkResponse>(`/api/projects/${projectId}/invite-link`)
    inviteLink.value = response.data
  }

  async function deleteInviteLink(projectId: number) {
    await client.delete(`/api/projects/${projectId}/invite-link`)
    inviteLink.value = null
  }

  function clearInviteLink() {
    inviteLink.value = null
  }

  return {
    inviteLink,
    loadInviteLink,
    createInviteLink,
    deleteInviteLink,
    clearInviteLink,
  }
})
