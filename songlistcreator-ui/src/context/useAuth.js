import { createContext, useContext } from 'react'

export const AuthContext = createContext({
    user: null,
    role: 'ANONYMOUS',
    isAuthenticated: false,
    isEditor: false,
    isAdmin: false,
    devMode: false,
    googleClientId: null,
    loading: true,
    loginWithGoogle: async () => {},
    devLogin: async () => {},
    logout: async () => {},
    refreshAuth: async () => {}
})

export function useAuth() {
    return useContext(AuthContext)
}
