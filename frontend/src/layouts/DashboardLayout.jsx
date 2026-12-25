import { useState } from 'react'
import { Outlet } from 'react-router-dom'

import Sidebar from '../components/Sidebar'
import Header from '../components/Header'

import '../styles/dashboard.css'

export default function DashboardLayout() {

    const [sidebarOpen, setSidebarOpen] = useState(false)

    return (
        <div className="workspace-layout">

            <Sidebar
                isOpen={sidebarOpen}
                onClose={() => setSidebarOpen(false)}
            />

            {sidebarOpen && (
                <button
                    className="sidebar-overlay"
                    onClick={() => setSidebarOpen(false)}
                    aria-label="Close navigation"
                />
            )}

            <div className="workspace-main">

                <Header
                    onMenuClick={() => setSidebarOpen(true)}
                />

                <main className="workspace-content">
                    <Outlet />
                </main>

            </div>

        </div>
    )
}