import { useState, useEffect, useCallback } from 'react'
import apiClient from '../api/client'
import { AuthContext } from './useAuth'

const ANONYMOUS_STATE = {
    authenticated: false,
    email: null,
    name: null,
    picture: null,
    role: 'ANONYMOUS',
    devMode: false,
    googleClientId: null
}

export function AuthProvider({ children }) {
    const [authState, setAuthState] = useState(ANONYMOUS_STATE)
    const [loading, setLoading] = useState(true)

    const refreshAuth = useCallback(async () => {
        try {
            const res = await apiClient.get('/api/auth/me')
            setAuthState(res.data || ANONYMOUS_STATE)
        } catch (err) {
            console.error('Failed to fetch auth status:', err)
            setAuthState(ANONYMOUS_STATE)
        } finally {
            setLoading(false)
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/auth/me')
            .then(res => {
                if (!cancelled) {
                    setAuthState(res.data || ANONYMOUS_STATE)
                }
            })
            .catch(err => {
                console.error('Failed to fetch initial auth status:', err)
                if (!cancelled) {
                    setAuthState(ANONYMOUS_STATE)
                }
            })
            .finally(() => {
                if (!cancelled) {
                    setLoading(false)
                }
            })
        return () => { cancelled = true }
    }, [])

    useEffect(() => {
        const handleUnauthorized = () => {
            refreshAuth()
        }
        window.addEventListener('slc:unauthorized', handleUnauthorized)
        return () => window.removeEventListener('slc:unauthorized', handleUnauthorized)
    }, [refreshAuth])

    const loginWithGoogle = useCallback(async (credential) => {
        const res = await apiClient.post('/api/auth/google', { credential })
        setAuthState(res.data || ANONYMOUS_STATE)
        return res.data
    }, [])

    const devLogin = useCallback(async (role, email) => {
        const res = await apiClient.post('/api/auth/dev-login', { role, email })
        setAuthState(res.data || ANONYMOUS_STATE)
        return res.data
    }, [])

    const logout = useCallback(async () => {
        try {
            const res = await apiClient.post('/api/auth/logout')
            setAuthState(res.data || ANONYMOUS_STATE)
        } catch (err) {
            console.error('Logout error:', err)
            setAuthState(ANONYMOUS_STATE)
        }
    }, [])

    const role = authState.role || 'ANONYMOUS'
    const isAuthenticated = Boolean(authState.authenticated && role !== 'ANONYMOUS')
    const isAdmin = role === 'ADMIN'
    const isEditor = role === 'EDITOR' || isAdmin

    const user = isAuthenticated
        ? { email: authState.email, name: authState.name, picture: authState.picture }
        : null

    return (
        <AuthContext.Provider
            value={{
                user,
                role,
                isAuthenticated,
                isEditor,
                isAdmin,
                devMode: Boolean(authState.devMode),
                googleClientId: authState.googleClientId || null,
                loading,
                loginWithGoogle,
                devLogin,
                logout,
                refreshAuth
            }}
        >
            {children}
        </AuthContext.Provider>
    )
}
