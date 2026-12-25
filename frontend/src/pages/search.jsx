import { useState } from 'react'
import { Link } from 'react-router-dom'

import {
    Search as SearchIcon,
    FileText,
    Sparkles,
    ArrowRight,
    Loader2,
    AlertCircle,
    ChevronDown,
    ChevronUp,
    SearchX,
    X
} from 'lucide-react'

import { searchDocuments } from '../api/searchApi'
import '../styles/search.css'

function SearchResultCard({ document }) {

    const [expanded, setExpanded] = useState(false)

    const content = document.content || ''

    const fileName =
        document.metadata?.fileName || 'Unknown document'

    const chunkIndex =
        document.metadata?.chunkIndex

    const totalChunks =
        document.metadata?.totalChunks

    const score = Number(document.score)

    const percentage = Number.isFinite(score)
        ? Math.min(100, Math.max(0, Math.round(score * 100)))
        : 0

    const getScoreClass = () => {

        if (percentage >= 75) {
            return 'score-high'
        }

        if (percentage >= 60) {
            return 'score-medium'
        }

        return 'score-low'
    }

    return (
        <article className="search-result-card">

            <div className="result-header">

                <div className="result-document">

                    <div className="result-file-icon">
                        <FileText size={23} />
                    </div>

                    <div className="result-file-info">

                        <h3>{fileName}</h3>

                        <span>
              {chunkIndex != null
                  ? `Chunk ${chunkIndex}${
                      totalChunks ? ` of ${totalChunks}` : ''
                  }`
                  : 'Document section'}
            </span>

                    </div>

                </div>

                <div className={`similarity-badge ${getScoreClass()}`}>
                    {percentage}% similarity
                </div>

            </div>

            <div className="similarity-track">

                <div
                    className={`similarity-fill ${getScoreClass()}`}
                    style={{ width: `${percentage}%` }}
                />

            </div>

            <p className="result-content">

                {expanded || content.length <= 350
                    ? content
                    : `${content.slice(0, 350)}...`}

            </p>

            {content.length > 350 && (

                <button
                    className="expand-result"
                    onClick={() => setExpanded(!expanded)}
                    aria-expanded={expanded}
                >

                    {expanded ? 'Show less' : 'Read more'}

                    {expanded
                        ? <ChevronUp size={17} />
                        : <ChevronDown size={17} />}

                </button>

            )}

        </article>
    )
}

export default function Search() {

    const [query, setQuery] = useState('')
    const [results, setResults] = useState([])
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')
    const [searched, setSearched] = useState(false)
    const [lastQuery, setLastQuery] = useState('')

    const suggestions = [
        'Annual leave policy',
        'Business travel allowance',
        'Work from home',
        'Expense reimbursement'
    ]

    const performSearch = async (searchQuery) => {

        const trimmedQuery = searchQuery.trim()

        if (loading) return

        if (!trimmedQuery) {
            setError('Please enter a search query.')
            return
        }

        setLoading(true)
        setError('')
        setResults([])
        setSearched(false)
        setLastQuery(trimmedQuery)

        try {

            const data = await searchDocuments(trimmedQuery)

            if (!Array.isArray(data)) {
                throw new Error('Unexpected search response')
            }

            setResults(data)
            setSearched(true)

        } catch (err) {

            if (err.response?.status === 401) {

                setError(
                    'Your session has expired. Please sign out and sign in again.'
                )

            } else if (err.response?.status === 403) {

                setError(
                    'You do not have permission to search documents.'
                )

            } else {

                setError(
                    err.response?.data?.error ||
                    'Search failed. Please check your backend connection.'
                )
            }

        } finally {

            setLoading(false)
        }
    }

    const handleSubmit = (event) => {

        event.preventDefault()

        performSearch(query)
    }

    const handleSuggestion = (suggestion) => {

        setQuery(suggestion)

        performSearch(suggestion)
    }

    const clearSearch = () => {

        setQuery('')
        setResults([])
        setSearched(false)
        setError('')
        setLastQuery('')
    }

    return (
        <div className="search-page">

            {/* Page heading */}

            <div className="search-heading">

                <h1>Semantic search</h1>

                <p>
                    Discover relevant information across your documents.
                </p>

            </div>

            {/* Search banner */}

            <section className="search-banner">

                <div className="search-banner-title">

                    <div className="search-banner-icon">
                        <Sparkles size={25} />
                    </div>

                    <div>

                        <h2>What would you like to find?</h2>

                        <p>
                            Search by meaning, even when the exact words differ.
                        </p>

                    </div>

                </div>

                <form
                    className="semantic-search-form"
                    onSubmit={handleSubmit}
                >

                    <div className="search-input-wrapper">

                        <SearchIcon size={22} />

                        <input
                            type="text"
                            value={query}
                            placeholder="Search your documents..."
                            onChange={(event) => setQuery(event.target.value)}
                            aria-label="Search documents"
                            disabled={loading}
                            required
                        />

                        {query && !loading && (

                            <button
                                type="button"
                                className="clear-search"
                                onClick={clearSearch}
                                aria-label="Clear search"
                            >
                                <X size={19} />
                            </button>

                        )}

                    </div>

                    <button
                        type="submit"
                        className="search-submit"
                        disabled={loading || !query.trim()}
                    >

                        {loading ? (
                            <>
                                <Loader2 size={19} className="search-spinner" />
                                Searching...
                            </>
                        ) : (
                            <>
                                <SearchIcon size={19} />
                                Search
                            </>
                        )}

                    </button>

                </form>

                {/* Suggested queries */}

                <div className="search-suggestions">

                    <span>Try searching</span>

                    {suggestions.map((suggestion) => (

                        <button
                            key={suggestion}
                            onClick={() => handleSuggestion(suggestion)}
                            disabled={loading}
                        >
                            {suggestion}
                        </button>

                    ))}

                </div>

            </section>

            {/* Error state */}

            {error && (

                <div className="search-error" role="alert">

                    <AlertCircle size={21} />

                    <span>{error}</span>

                </div>

            )}

            {/* Loading state */}

            {loading && (

                <div className="search-state" role="status">

                    <Loader2
                        size={40}
                        className="search-spinner"
                    />

                    <h3>Searching your knowledge base</h3>

                    <p>Finding relevant document sections...</p>

                </div>

            )}

            {/* Initial state */}

            {!searched && !loading && !error && (

                <div className="search-state">

                    <div className="search-state-icon">
                        <SearchIcon size={36} />
                    </div>

                    <h3>Explore your knowledge base</h3>

                    <p>
                        Enter a question or select a suggested query
                        to discover relevant document sections.
                    </p>

                    <Link to="/upload" className="search-action-link">

                        Upload a document

                        <ArrowRight size={17} />

                    </Link>

                </div>

            )}

            {/* Empty results */}

            {searched && !loading && results.length === 0 && (

                <div className="search-state">

                    <div className="search-state-icon">
                        <SearchX size={38} />
                    </div>

                    <h3>No matching documents found</h3>

                    <p>
                        No relevant document sections were found for
                        “{lastQuery}”. Try a different search.
                    </p>

                    <Link to="/upload" className="search-action-link">

                        Upload a document

                        <ArrowRight size={17} />

                    </Link>

                </div>

            )}

            {/* Search results */}

            {searched && results.length > 0 && (

                <section className="search-results">

                    <div className="results-heading">

                        <div>

                            <h2>Search results</h2>

                            <p>
                                {results.length} matching document
                                {results.length === 1 ? ' section' : ' sections'}
                            </p>

                        </div>

                        <Link to="/chat" className="search-chat-link">

                            <Sparkles size={17} />

                            Ask AI

                            <ArrowRight size={16} />

                        </Link>

                    </div>

                    <div className="results-list">

                        {results.map((document) => (

                            <SearchResultCard
                                key={document.id}
                                document={document}
                            />

                        ))}

                    </div>

                </section>

            )}

        </div>
    )
}