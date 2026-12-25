
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
    BookOpen,
    Eye,
    EyeOff,
    ArrowRight,
    ShieldCheck,
    UploadCloud,
    Search,
    Sparkles
} from 'lucide-react'

import { registerUser } from '../api/authApi'
import '../styles/auth.css'

export default function Register() {
    const navigate = useNavigate()

    const [formData, setFormData] = useState({
        username: '',
        email: '',
        password: '',
        confirmPassword: ''
    })

    const [showPassword, setShowPassword] = useState(false)
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')

    const handleChange = (event) => {
        setFormData(previous => ({
            ...previous,
            [event.target.name]: event.target.value
        }))
    }

    const handleSubmit = async (event) => {
        event.preventDefault()
        setError('')

        if (formData.username.trim().length < 3) {
            setError('Username must contain at least 3 characters.')
            return
        }

        if (formData.password.length < 8) {
            setError('Password must contain at least 8 characters.')
            return
        }

        if (new TextEncoder().encode(formData.password).length > 72) {
            setError('Password cannot exceed 72 bytes.')
            return
        }

        if (formData.password !== formData.confirmPassword) {
            setError('Passwords do not match.')
            return
        }

        setLoading(true)

        try {
            await registerUser({
                username: formData.username.trim(),
                email: formData.email.trim(),
                password: formData.password
            })

            navigate('/login', {
                replace: true,
                state: {
                    message: 'Account created successfully. Please sign in.'
                }
            })

        } catch (err) {
            setError(
                err.response?.data?.error ||
                'Registration failed. Please try again.'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <div className="auth-container">

            <section className="auth-brand-panel register-brand-panel">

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
            Your intelligent workspace
          </span>

                    <h1>
                        A smarter way
                        <br />
                        <span>to find answers.</span>
                    </h1>

                    <p>
                        Create your personal knowledge workspace.
                        Let your documents work for you.
                    </p>

                    <div className="register-features">

                        <div className="register-feature">
                            <div className="feature-icon mint-icon">
                                <UploadCloud size={21} />
                            </div>
                            <span>Upload and organize documents</span>
                        </div>

                        <div className="register-feature">
                            <div className="feature-icon lavender-icon">
                                <Search size={21} />
                            </div>
                            <span>Discover meaningful information</span>
                        </div>

                        <div className="register-feature">
                            <div className="feature-icon peach-icon">
                                <Sparkles size={21} />
                            </div>
                            <span>Ask questions with AI</span>
                        </div>

                    </div>

                </div>

                <div className="brand-footer">
                    <ShieldCheck size={18} />
                    Private. Intelligent. Organized.
                </div>

            </section>

            <section className="auth-form-panel register-form-panel">

                <div className="auth-form-wrapper">

                    <h1>Create your account</h1>

                    <p className="auth-subtitle">
                        Start building your knowledge workspace.
                    </p>

                    {error && (
                        <div className="auth-error" role="alert">
                            {error}
                        </div>
                    )}

                    <form onSubmit={handleSubmit}>

                        <div className="form-group">
                            <label htmlFor="username">Username</label>

                            <input
                                id="username"
                                type="text"
                                name="username"
                                placeholder="Choose a username"
                                value={formData.username}
                                onChange={handleChange}
                                autoComplete="username"
                                minLength={3}
                                maxLength={100}
                                required
                            />
                        </div>

                        <div className="form-group">
                            <label htmlFor="email">Email address</label>

                            <input
                                id="email"
                                type="email"
                                name="email"
                                placeholder="Enter your email"
                                value={formData.email}
                                onChange={handleChange}
                                autoComplete="email"
                                maxLength={254}
                                required
                            />
                        </div>

                        <div className="form-group">
                            <label htmlFor="password">Password</label>

                            <div className="password-field">

                                <input
                                    id="password"
                                    type={showPassword ? 'text' : 'password'}
                                    name="password"
                                    placeholder="Create a password"
                                    value={formData.password}
                                    onChange={handleChange}
                                    autoComplete="new-password"
                                    minLength={8}
                                    maxLength={72}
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

                            <span className="password-hint">
                Use at least 8 characters.
              </span>

                        </div>

                        <div className="form-group">

                            <label htmlFor="confirmPassword">
                                Confirm password
                            </label>

                            <input
                                id="confirmPassword"
                                type={showPassword ? 'text' : 'password'}
                                name="confirmPassword"
                                placeholder="Confirm your password"
                                value={formData.confirmPassword}
                                onChange={handleChange}
                                autoComplete="new-password"
                                maxLength={72}
                                required
                            />

                        </div>

                        <button
                            type="submit"
                            className="auth-submit"
                            disabled={loading}
                        >
                            {loading
                                ? 'Creating account...'
                                : 'Create account'}

                            {!loading && <ArrowRight size={18} />}
                        </button>

                    </form>

                    <p className="auth-switch">
                        Already have an account?{' '}
                        <Link to="/login">Sign in</Link>
                    </p>

                </div>

                <div className="auth-copyright">
                    Enterprise Document Search & RAG Engine
                </div>

            </section>

        </div>
    )
}
