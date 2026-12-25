
import { useState } from 'react'
import {
    Link,
    useNavigate,
    useLocation
} from 'react-router-dom'
import {
    BookOpen,
    Eye,
    EyeOff,
    Sparkles,
    ArrowRight,
    ShieldCheck,
    FileText,
    Search
} from 'lucide-react'

import useAuth from '../context/useAuth'
import '../styles/auth.css'

export default function Login() {
    const { login } = useAuth()
    const navigate = useNavigate()
    const location = useLocation()

    const [formData, setFormData] = useState({
        username: '',
        password: ''
    })

    const [showPassword, setShowPassword] = useState(false)
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')

    const handleChange = (event) => {
        setFormData({
            ...formData,
            [event.target.name]: event.target.value
        })
    }

    const handleSubmit = async (event) => {
        event.preventDefault()
        setError('')
        setLoading(true)

        try {
            await login(formData)
            navigate('/dashboard', { replace: true })
        } catch (err) {
            setError(
                err.response?.data?.error ||
                'Unable to sign in. Please try again.'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <div className="auth-container">

            <section className="auth-brand-panel">

                <div className="brand-logo">
                    <div className="brand-icon">
                        <BookOpen size={25} />
                    </div>

                    <div>
                        <h2>Knowledge</h2>
                        <span>ENTERPRISE RAG</span>
                    </div>
                </div>

                <div className="brand-content">

          <span className="brand-tag">
            <Sparkles size={15} />
            Intelligent knowledge workspace
          </span>

                    <h1>
                        Your knowledge.
                        <br />
                        <span>Made accessible.</span>
                    </h1>

                    <p>
                        Discover insights, search documents,
                        and ask questions with the power of AI.
                    </p>

                    <div className="brand-illustration">

                        <div className="floating-card document-card">
                            <FileText size={34} />
                            <div className="illustration-line" />
                            <div className="illustration-line short" />
                            <div className="illustration-line" />
                        </div>

                        <div className="floating-card search-card">
                            <Search size={25} />
                        </div>

                        <div className="floating-card ai-card">
                            <Sparkles size={30} />
                        </div>

                    </div>
                </div>

                <div className="brand-footer">
                    <ShieldCheck size={18} />
                    Private. Intelligent. Organized.
                </div>

            </section>

            <section className="auth-form-panel">

                <div className="auth-form-wrapper">

                    <h1>Welcome back</h1>

                    <p className="auth-subtitle">
                        Sign in to your knowledge workspace.
                    </p>

                    {location.state?.message && !error && (
                        <div className="auth-success" role="status">
                            {location.state.message}
                        </div>
                    )}
                    {error && (
                        <div className="auth-error" role="alert">
                            {error}
                        </div>
                    )}

                    <form onSubmit={handleSubmit}>

                        <div className="form-group">

                            <label htmlFor="username">
                                Username
                            </label>

                            <input
                                id="username"
                                type="text"
                                name="username"
                                placeholder="Enter your username"
                                value={formData.username}
                                onChange={handleChange}
                                autoComplete="username"
                                required
                            />

                        </div>

                        <div className="form-group">

                            <label htmlFor="password">
                                Password
                            </label>

                            <div className="password-field">

                                <input
                                    id="password"
                                    type={showPassword ? 'text' : 'password'}
                                    name="password"
                                    placeholder="Enter your password"
                                    value={formData.password}
                                    onChange={handleChange}
                                    autoComplete="current-password"
                                    required
                                />

                                <button
                                    type="button"
                                    className="password-toggle"
                                    aria-label={
                                        showPassword
                                            ? 'Hide password'
                                            : 'Show password'
                                    }
                                    onClick={() =>
                                        setShowPassword(!showPassword)
                                    }
                                >
                                    {showPassword
                                        ? <EyeOff size={19} />
                                        : <Eye size={19} />}
                                </button>

                            </div>
                        </div>

                        <button
                            type="submit"
                            className="auth-submit"
                            disabled={loading}
                        >
                            {loading ? 'Signing in...' : 'Sign in'}

                            {!loading && <ArrowRight size={18} />}
                        </button>

                    </form>

                    <p className="auth-switch">
                        Don't have an account?{' '}
                        <Link to="/register">
                            Create account
                        </Link>
                    </p>

                </div>

                <div className="auth-copyright">
                    Enterprise Document Search & RAG Engine
                </div>

            </section>

        </div>
    )
}
