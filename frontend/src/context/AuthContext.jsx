import { useState } from 'react'
import { loginUser } from '../api/authApi'
import { setAuthToken } from '../api/axiosConfig'
import { AuthContext } from './authContextStore'

export function AuthProvider({ children }) {

    const [user, setUser] = useState(null)
    const [token, setToken] = useState(null)

    const login = async (credentials) => {

        const data = await loginUser(credentials)

        setToken(data.token)
        setAuthToken(data.token)

        setUser({
            username: data.username,
            email: data.email,
            role: data.role
        })

        return data
    }

    const logout = () => {
        setToken(null)
        setUser(null)
        setAuthToken(null)
    }

    return (
        <AuthContext.Provider
            value={{
                user,
                token,
                login,
                logout,
                isAuthenticated: Boolean(token)
            }}
        >
            {children}
        </AuthContext.Provider>
    )
}