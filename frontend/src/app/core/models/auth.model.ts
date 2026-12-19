export interface Profile {
  id: string;
  username: string;
  mustChangePassword: boolean;
  hasAvatar: boolean;
  avatarVersion: number;
}

export interface LoginResult {
  token: string;
  expiresAt: string;
  profile: Profile;
}
