import { NavLink } from 'react-router-dom'
import {
    BookOpen,
    LayoutDashboard,
    UploadCloud,
    FolderOpen,
    Search,
    MessageSquare,
    User,
    LogOut,
    X
} from 'lucide-react'

import useAuth from '../context/useAuth'

export default function Sidebar({ isOpen, onClose }) {

    const { user, logout } = useAuth()

    const menuItems = [
        {
            name: 'Dashboard',
            path: '/dashboard',
            icon: LayoutDashboard
        },
        {
            name: 'Upload Documents',
            path: '/upload',
            icon: UploadCloud
        },
        {
            name: 'My Documents',
            path: '/documents',
            icon: FolderOpen
        },
        {
            name: 'Semantic Search',
            path: '/search',
            icon: Search
        },
        {
            name: 'AI Assistant',
            path: '/chat',
            icon: MessageSquare
        },
        {
            name: 'My Profile',
            path: '/profile',
            icon: User
        }
    ]

    return (
        <aside className={`sidebar ${isOpen ? 'sidebar-open' : ''}`}>

            <div className="sidebar-brand">

                <div className="brand-icon">
                    <BookOpen size={24} />
                </div>

                <div>
                    <h2>Knowledge</h2>
                    <span>ENTERPRISE RAG</span>
                </div>

                <button
                    className="sidebar-close"
                    onClick={onClose}
                    aria-label="Close navigation"
                >
                    <X size={22} />
                </button>

            </div>

            <div className="sidebar-menu">

                <p className="menu-label">WORKSPACE</p>

                <nav>
                    {menuItems.map((item) => {

                        const Icon = item.icon

                        return (
                            <NavLink
                                key={item.path}
                                to={item.path}
                                onClick={onClose}
                                className={({ isActive }) =>
                                    isActive
                                        ? 'nav-item nav-active'
                                        : 'nav-item'
                                }
                            >
                                <Icon size={20} />
                                <span>{item.name}</span>
                            </NavLink>
                        )
                    })}
                </nav>

            </div>

            <div className="sidebar-footer">

                <div className="sidebar-user">

                    <div className="user-avatar">
                        {user?.username?.charAt(0).toUpperCase()}
                    </div>

                    <div className="sidebar-user-info">
                        <strong>{user?.username}</strong>
                        <span>{user?.role}</span>
                    </div>

                </div>

                <button
                    className="logout-button"
                    onClick={logout}
                >
                    <LogOut size={19} />
                    Sign out
                </button>

            </div>

        </aside>
    )
}