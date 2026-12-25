import {
    useState,
    useEffect,
    useCallback
} from 'react'

import {
    loginUser,
    logoutUser,
    getCurrentUser
} from '../api/authApi'

import api from '../api/axiosConfig'

import { AuthContext } from './authContextStore'

export function AuthProvider({ children }) {

    const [user, setUser] = useState(null)

    const [loading, setLoading] = useState(true)

    const [sessionError, setSessionError] = useState(false)

    const [logoutError, setLogoutError] = useState(false)

    // Clear authentication state
    const clearSession = useCallback(() => {

        setUser(null)
        setLogoutError(false)

    }, [])

    // Restore session when the browser refreshes
    useEffect(() => {

        let active = true

        const restoreSession = async () => {

            try {

                const data = await getCurrentUser()

                if (!active) {
                    return
                }

                if (
                    !data.expiresAt ||
                    data.expiresAt <= Date.now()
                ) {
                    clearSession()
                    return
                }

                setUser({
                    userId: data.userId,
                    username: data.username,
                    email: data.email,
                    role: data.role,
                    expiresAt: data.expiresAt
                })

                setSessionError(false)

            } catch (error) {

                if (!active) {
                    return
                }

                if (error.response?.status === 401) {

                    clearSession()

                } else {

                    setSessionError(true)
                }

            } finally {

                if (active) {
                    setLoading(false)
                }
            }
        }

        restoreSession()

        return () => {
            active = false
        }

    }, [clearSession])

    // Automatically clear expired sessions
    useEffect(() => {

        if (!user?.expiresAt) {
            return
        }

        const remainingTime =
            user.expiresAt - Date.now()

        const timer = window.setTimeout(() => {

            clearSession()

        }, Math.max(remainingTime, 0))

        return () => {
            window.clearTimeout(timer)
        }

    }, [user, clearSession])

    // Handle unauthorized API responses
    useEffect(() => {

        const interceptor = api.interceptors.response.use(

            (response) => response,

            (error) => {

                const status = error.response?.status
                const url = error.config?.url

                if (
                    status === 401 &&
                    url !== '/auth/login' &&
                    url !== '/auth/register' &&
                    url !== '/auth/me'
                ) {

                    clearSession()
                }

                return Promise.reject(error)
            }
        )

        return () => {
            api.interceptors.response.eject(interceptor)
        }

    }, [clearSession])

    // Login
    const login = async (credentials) => {

        const data = await loginUser(credentials)

        setUser({
            userId: data.userId,
            username: data.username,
            email: data.email,
            role: data.role,
            expiresAt: data.expiresAt
        })

        setSessionError(false)
        setLogoutError(false)

        return data
    }

    // Logout
    const logout = async () => {

        try {

            await logoutUser()

            clearSession()

            return true

        } catch {

            setLogoutError(true)

            return false
        }
    }

    // Wait for session verification before rendering routes
    if (loading) {

        return (
            <div
                style={{
                    display: 'flex',
                    justifyContent: 'center',
                    alignItems: 'center',
                    minHeight: '100vh',
                    backgroundColor: '#faf9f6',
                    color: '#756394',
                    fontSize: '16px',
                    fontWeight: '500'
                }}
            >
                Verifying your session...
            </div>
        )
    }

    // Handle temporary backend connectivity issues
    if (sessionError) {

        return (
            <div
                style={{
                    display: 'flex',
                    flexDirection: 'column',
                    justifyContent: 'center',
                    alignItems: 'center',
                    minHeight: '100vh',
                    backgroundColor: '#faf9f6',
                    color: '#756394',
                    gap: '16px'
                }}
            >

                <p>
                    Unable to verify your session.
                </p>

                <button
                    onClick={() => window.location.reload()}
                    style={{
                        padding: '12px 24px',
                        backgroundColor: '#756394',
                        color: '#ffffff',
                        border: 'none',
                        borderRadius: '10px',
                        cursor: 'pointer'
                    }}
                >
                    Try again
                </button>

            </div>
        )
    }

    return (
        <AuthContext.Provider
            value={{
                user,
                login,
                logout,
                loading,
                isAuthenticated: Boolean(user)
            }}
        >

            {logoutError && (
                <div
                    role="alert"
                    style={{
                        padding: '12px',
                        textAlign: 'center',
                        backgroundColor: '#fce8e6',
                        color: '#923b3b'
                    }}
                >
                    Logout failed. Please try again.
                </div>
            )}

            {children}

        </AuthContext.Provider>
    )
}