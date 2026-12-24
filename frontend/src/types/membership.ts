export type MembershipRole = 'GAME_MASTER' | 'PLAYER'

export interface MembershipResponse {
  id: number, 
  userName: string, 
  nickName: string | null, 
  membershipRole: MembershipRole, 
  isCurrentUser: boolean
}
