import { defineStore } from 'pinia'
import { ref } from 'vue'
import client from '@/api/httpClient'
import type { InviteLinkResponse, InvitePreviewResponse } from '@/types/inviteLink'
import type { ProjectResponse } from '@/types/project'

export const useInviteLinkStore = defineStore('inviteLink', () => {
  const inviteLink = ref<InviteLinkResponse | null>(null)
  const invitePreview = ref<InvitePreviewResponse | null>(null)

  async function loadInviteLink(projectId: number) {
    const response = await client.get<InviteLinkResponse>(`/api/projects/${projectId}/invite-link`)
    inviteLink.value = response.data
  }

  async function createInviteLink(projectId: number) {
    const response = await client.post<InviteLinkResponse>(`/api/projects/${projectId}/invite-link`)
    inviteLink.value = response.data
  }

  async function loadInvitePreview(token: string) {
    const response = await client.get<InvitePreviewResponse>(
      `/api/invite-links/${encodeURIComponent(token)}`,
    )
    invitePreview.value = response.data
  }

  async function joinProject(token: string, nickName: string) {
    const response = await client.post<ProjectResponse>(
      `/api/invite-links/${encodeURIComponent(token)}/memberships`,
      { nickName },
    )
    return response.data
  }

  async function deleteInviteLink(projectId: number) {
    await client.delete(`/api/projects/${projectId}/invite-link`)
    inviteLink.value = null
  }

  function clearInviteLink() {
    inviteLink.value = null
    invitePreview.value = null
  }

  return {
    inviteLink,
    invitePreview,
    loadInviteLink,
    createInviteLink,
    loadInvitePreview,
    joinProject,
    deleteInviteLink,
    clearInviteLink,
  }
})
