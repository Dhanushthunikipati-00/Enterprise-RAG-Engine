import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
    ArrowRight, FileText, Files, FolderOpen, Layers,
    MessageSquare, RefreshCw, Search, Sparkles, UploadCloud
} from 'lucide-react'
import useAuth from '../context/useAuth'
import { getDocuments } from '../api/documentApi'
import '../styles/dashboard.css'

const actions = [
    ['/upload', UploadCloud, 'Upload Documents', 'Add a PDF, DOCX or TXT file.', 'mint'],
    ['/search', Search, 'Semantic Search', 'Find passages by meaning.', 'blue'],
    ['/chat', MessageSquare, 'AI Assistant', 'Ask questions about your documents.', 'peach']
]

const formatter = new Intl.DateTimeFormat('en-IN', {
    day: 'numeric', month: 'short', year: 'numeric',
    hour: 'numeric', minute: '2-digit'
})

function timestamp(value) {
    return Date.parse(value) || 0
}

function summarize(items) {
    const formats = new Set()
    let chunks = 0
    for (const item of items) {
        if (item.fileType) formats.add(item.fileType.toUpperCase())
        chunks += Number(item.totalChunks) || 0
    }
    return {
        count: items.length, chunks, formats: formats.size,
        recent: [...items].sort((a, b) =>
            timestamp(b.uploadedAt) - timestamp(a.uploadedAt)
        ).slice(0, 5)
    }
}

function LibraryOverview() {
    const [revision, setRevision] = useState(0)
    const [summary, setSummary] = useState(null)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        let active = true
        async function load() {
            try {
                const items = await getDocuments()
                if (!Array.isArray(items)) throw new Error('Invalid document list')
                if (active) setSummary(summarize(items))
            } catch (err) {
                if (!active) return
                const status = err.response?.status
                setError(status === 401 ? 'Please sign in again to view your documents.'
                    : status === 403 ? 'Your account cannot access this document list.'
                        : 'Could not load your library. Check the backend and try again.')
            } finally {
                if (active) setLoading(false)
            }
        }
        load()
        return () => { active = false }
    }, [revision])

    function refresh() {
        setLoading(true)
        setError('')
        setRevision(previous => previous + 1)
    }

    return (
        <section className="dashboard-panel db-library" aria-labelledby="library-title">
            <div className="db-heading">
                <h2 id="library-title">Your library</h2>
                <button type="button" disabled={loading} onClick={refresh}>
                    <RefreshCw size={16} aria-hidden="true" />
                    {loading ? 'Loading…' : error ? 'Retry' : 'Refresh'}
                </button>
            </div>
            {error && <p role="alert" className="db-error">{error}</p>}
            {loading && !summary && <p role="status">Loading your documents…</p>}
            {summary && (
                <>
                    {error && <p>Showing the last successful update.</p>}
                    <dl className="db-stats">
                        {[
                            ['Total Documents', Files, summary.count],
                            ['Stored Chunks', Layers, summary.chunks],
                            ['File Formats', FolderOpen, summary.formats]
                        ].map(([label, Icon, value]) => (
                            <div key={label}>
                                <dt><Icon size={19} aria-hidden="true" />{label}</dt>
                                <dd>{value.toLocaleString('en-IN')}</dd>
                            </div>
                        ))}
                    </dl>
                    <div className="db-heading">
                        <h3>Recent uploads</h3>
                        <Link to="/documents">My Documents <ArrowRight size={16} /></Link>
                    </div>
                    {summary.count === 0 ? (
                        <p>No documents yet. <Link to="/upload">Upload your first file</Link></p>
                    ) : (
                        <ul className="db-list">
                            {summary.recent.map(item => (
                                <li key={item.documentId}>
                                    <span className="db-format">{item.fileType}</span>
                                    <strong>{item.fileName}</strong>
                                    <span>{item.totalChunks} {item.totalChunks === 1 ? 'chunk' : 'chunks'}</span>
                                    <time dateTime={item.uploadedAt}>
                                        {timestamp(item.uploadedAt)
                                            ? formatter.format(new Date(item.uploadedAt))
                                            : 'Date unavailable'}
                                    </time>
                                </li>
                            ))}
                        </ul>
                    )}
                </>
            )}
        </section>
    )
}

export default function Dashboard() {
    const { user } = useAuth()
    return (
        <div className="dashboard-page">
            <section className="welcome-banner">
                <div className="welcome-content">
                    <div className="welcome-label"><Sparkles size={16} /> PERSONAL WORKSPACE</div>
                    <h1>Welcome back{user?.username ? ', ' + user.username : ''}</h1>
                    <p>Search your files and ask questions about what they contain.</p>
                    <Link className="primary-button" to="/documents">
                        <FolderOpen size={18} /> My Documents
                    </Link>
                </div>
                <div className="banner-art" aria-hidden="true">
                    <div className="art-circle circle-one" />
                    <div className="art-circle circle-two" />
                    <div className="art-document">
                        <FileText size={34} />
                        <div className="art-line" /><div className="art-line" />
                        <div className="art-line art-short" />
                    </div>
                    <div className="art-sparkle"><Sparkles size={30} /></div>
                    <div className="art-search"><Search size={25} /></div>
                </div>
            </section>
            <LibraryOverview key={user?.username} />
            <section>
                <div className="section-heading"><h2>Quick actions</h2></div>
                <div className="action-grid">
                    {actions.map(([to, Icon, title, description, color]) => (
                        <Link key={to} className={'action-card action-' + color} to={to}>
                            <div className="action-top" aria-hidden="true">
                                <span className="action-icon"><Icon size={24} /></span>
                                <ArrowRight size={19} />
                            </div>
                            <h3>{title}</h3>
                            <p>{description}</p>
                        </Link>
                    ))}
                </div>
            </section>
        </div>
    )
}
