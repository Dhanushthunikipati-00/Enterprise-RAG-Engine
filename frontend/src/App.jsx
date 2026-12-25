import {
    Routes,
    Route,
    Navigate
} from 'react-router-dom'

import Login from './pages/Login'
import Register from './pages/Register'
import Dashboard from './pages/Dashboard'
import Upload from './pages/Upload'
import MyDocuments from './pages/MyDocuments'
import Search from './pages/Search'
import Chat from './pages/Chat'
import Profile from './pages/Profile'

import ProtectedRoute from './components/ProtectedRoute'
import PublicRoute from './components/PublicRoute'

import DashboardLayout from './layouts/DashboardLayout'

export default function App() {

    return (
        <Routes>

            {/* Default route */}

            <Route
                path="/"
                element={<Navigate to="/dashboard" replace />}
            />

            {/* Public routes */}

            <Route element={<PublicRoute />}>

                <Route
                    path="/login"
                    element={<Login />}
                />

                <Route
                    path="/register"
                    element={<Register />}
                />

            </Route>

            {/* Protected routes */}

            <Route element={<ProtectedRoute />}>

                <Route element={<DashboardLayout />}>

                    <Route
                        path="/dashboard"
                        element={<Dashboard />}
                    />

                    <Route
                        path="/upload"
                        element={<Upload />}
                    />

                    <Route
                        path="/documents"
                        element={<MyDocuments />}
                    />

                    <Route
                        path="/search"
                        element={<Search />}
                    />

                    <Route
                        path="/chat"
                        element={<Chat />}
                    />

                    <Route
                        path="/profile"
                        element={<Profile />}
                    />

                </Route>

            </Route>

            {/* Fallback route */}

            <Route
                path="*"
                element={<Navigate to="/" replace />}
            />

        </Routes>
    )
}