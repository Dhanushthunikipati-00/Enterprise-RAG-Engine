import { Link, useLocation } from 'react-router-dom'
import { Menu, ShieldCheck } from 'lucide-react'
import useAuth from '../context/useAuth'

export default function Header({ onMenuClick }) {

    const { user } = useAuth()
    const location = useLocation()

    const titles = {
        '/dashboard': 'Dashboard',
        '/upload': 'Upload Documents',
        '/documents': 'My Documents',
        '/search': 'Semantic Search',
        '/chat': 'AI Assistant',
        '/profile': 'My Profile'
    }

    return (
        <header className="workspace-header">

            <div className="header-left">

                <button
                    className="mobile-menu-button"
                    onClick={onMenuClick}
                    aria-label="Open navigation"
                >
                    <Menu size={24} />
                </button>

                <div className="breadcrumb">
                    Workspace
                    <span>/</span>
                    <strong>{titles[location.pathname]}</strong>
                </div>

            </div>

            <div className="header-right">

                <div className="workspace-badge">
                    <ShieldCheck size={16} />
                    Personal workspace
                </div>

                <Link
                    to="/profile"
                    className="user-avatar"
                    aria-label="Open profile"
                >
                    {user?.username?.charAt(0).toUpperCase()}
                </Link>

            </div>

        </header>
    )
}