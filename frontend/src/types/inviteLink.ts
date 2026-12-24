export interface InviteLinkResponse {
  token: string | null, 
  expiresAt: string | null
}

export interface InvitePreviewResponse {
  projectId: number, 
  projectName: string, 
  gameSystem: string | null, 
  isMember: boolean
}