import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'

import {
    User,
    Mail,
    ShieldCheck,
    Fingerprint,
    LogOut,
    UploadCloud,
    Search,
    Sparkles,
    ArrowUpRight,
    Loader2,
    AlertCircle
} from 'lucide-react'

import useAuth from '../context/useAuth'
import { getCurrentUser } from '../api/authApi'

import '../styles/profile.css'

export default function Profile() {

    const { user, logout } = useAuth()

    const [profile, setProfile] = useState(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {

        let active = true

        const fetchProfile = async () => {

            try {

                const data = await getCurrentUser()

                if (active) {
                    setProfile(data)
                }

            } catch (err) {

                if (!active) return

                if (err.response?.status === 401) {
                    setError(
                        'Your session has expired. Please sign out and sign in again.'
                    )
                } else {
                    setError('Unable to load account information.')
                }

            } finally {

                if (active) {
                    setLoading(false)
                }
            }
        }

        fetchProfile()

        return () => {
            active = false
        }

    }, [])

    const username = profile?.username || user?.username || ''

    const role = profile?.role || user?.role || ''

    const email = user?.email || 'Unavailable'

    const accountDetails = [
        {
            label: 'Username',
            value: username,
            icon: User,
            color: 'profile-lavender'
        },
        {
            label: 'Email address',
            value: email,
            icon: Mail,
            color: 'profile-blue'
        },
        {
            label: 'User ID',
            value: profile?.userId || 'Unavailable',
            icon: Fingerprint,
            color: 'profile-peach'
        },
        {
            label: 'Account role',
            value: role,
            icon: ShieldCheck,
            color: 'profile-mint'
        }
    ]

    const shortcuts = [
        {
            title: 'Upload documents',
            path: '/upload',
            icon: UploadCloud,
            color: 'profile-mint'
        },
        {
            title: 'Semantic search',
            path: '/search',
            icon: Search,
            color: 'profile-blue'
        },
        {
            title: 'AI assistant',
            path: '/chat',
            icon: Sparkles,
            color: 'profile-lavender'
        }
    ]

    if (loading) {
        return (
            <div className="profile-loading">

                <Loader2 size={38} className="profile-spinner" />

                <p>Loading your profile...</p>

            </div>
        )
    }

    return (
        <div className="profile-page">

            {/* Page heading */}

            <div className="profile-heading">

                <h1>My profile</h1>

                <p>
                    View your account and workspace information.
                </p>

            </div>

            {error && (

                <div className="profile-error" role="alert">

                    <AlertCircle size={20} />

                    {error}

                </div>
            )}

            {/* Profile banner */}

            <section className="profile-banner">

                <div className="profile-identity">

                    <div className="profile-avatar">

                        {username.charAt(0).toUpperCase()}

                    </div>

                    <div className="profile-summary">

                        <h2>{username}</h2>

                        <p>{email}</p>

                        <div className="profile-role-badge">

                            <ShieldCheck size={16} />

                            {role === 'ADMIN'
                                ? 'Administrator'
                                : 'Standard user'}

                        </div>

                    </div>

                </div>

                <button
                    className="profile-logout"
                    onClick={logout}
                >

                    <LogOut size={19} />

                    Sign out

                </button>

            </section>

            {/* Account information */}

            <section className="profile-panel">

                <div className="profile-section-heading">

                    <h2>Account information</h2>

                    <p>Your registered account details.</p>

                </div>

                <div className="account-details-grid">

                    {accountDetails.map((item) => {

                        const Icon = item.icon

                        return (

                            <div
                                className="account-detail"
                                key={item.label}
                            >

                                <div
                                    className={`profile-detail-icon ${item.color}`}
                                >

                                    <Icon size={23} />

                                </div>

                                <div className="account-detail-content">

                                    <span>{item.label}</span>

                                    <strong>{item.value}</strong>

                                </div>

                            </div>
                        )
                    })}

                </div>

            </section>

            {/* Workspace shortcuts */}

            <section className="profile-panel">

                <div className="profile-section-heading">

                    <h2>Your workspace</h2>

                    <p>Quick access to your knowledge tools.</p>

                </div>

                <div className="profile-shortcuts">

                    {shortcuts.map((item) => {

                        const Icon = item.icon

                        return (

                            <Link
                                key={item.path}
                                to={item.path}
                                className={`profile-shortcut ${item.color}`}
                            >

                                <Icon size={23} />

                                <span>{item.title}</span>

                                <ArrowUpRight size={19} />

                            </Link>
                        )
                    })}

                </div>

            </section>

            {/* Session information */}

            <section className="profile-security">

                <div className="profile-security-icon">

                    <ShieldCheck size={28} />

                </div>

                <div>

                    <h3>Session information</h3>

                    <p>
                        Your workspace uses JWT authentication.
                        Sign out when you finish using a shared device.
                    </p>

                </div>

            </section>

        </div>
    )
}