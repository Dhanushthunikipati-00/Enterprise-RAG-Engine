import { useEffect, useRef, useState } from 'react'

import {
    Sparkles,
    Send,
    Trash2,
    Copy,
    Check,
    FileText,
    BookOpen,
    MessageSquare,
    User,
    AlertCircle,
    ArrowUpRight
} from 'lucide-react'

import { askQuestion } from '../api/ragApi'
import '../styles/chat.css'

export default function Chat() {

    const [messages, setMessages] = useState([])
    const [question, setQuestion] = useState('')
    const [loading, setLoading] = useState(false)
    const [copiedId, setCopiedId] = useState(null)
    const [error, setError] = useState('')

    const messagesEndRef = useRef(null)
    const inputRef = useRef(null)

    const suggestions = [
        {
            text: 'What is the annual leave policy?',
            color: 'suggestion-lavender',
            icon: BookOpen
        },
        {
            text: 'Can employees work from home?',
            color: 'suggestion-blue',
            icon: MessageSquare
        },
        {
            text: 'What is the business travel allowance?',
            color: 'suggestion-mint',
            icon: FileText
        },
        {
            text: 'What are the office working hours?',
            color: 'suggestion-peach',
            icon: Sparkles
        }
    ]

    useEffect(() => {

        messagesEndRef.current?.scrollIntoView({
            behavior: 'smooth',
            block: 'end'
        })

    }, [messages, loading])

    const sendMessage = async (text) => {

        const trimmedText = text.trim()

        if (!trimmedText || loading) return

        setError('')

        const userMessage = {
            id: crypto.randomUUID(),
            role: 'user',
            content: trimmedText
        }

        setMessages(previous => [
            ...previous,
            userMessage
        ])

        setQuestion('')
        setLoading(true)

        try {

            const response = await askQuestion(trimmedText)

            const assistantMessage = {
                id: crypto.randomUUID(),
                role: 'assistant',
                content: response.answer || 'No answer generated.',
                sources: Array.isArray(response.sources)
                    ? response.sources
                    : []
            }

            setMessages(previous => [
                ...previous,
                assistantMessage
            ])

        } catch (err) {

            if (err.response?.status === 401) {

                setError(
                    'Your session has expired. Please sign out and sign in again.'
                )

            } else if (err.response?.status === 403) {

                setError(
                    'You do not have permission to access this assistant.'
                )

            } else if (err.code === 'ECONNABORTED') {

                setError(
                    'The AI request timed out. Please try again.'
                )

            } else {

                setError(
                    'Unable to generate an answer. Please try again in a moment.'
                )
            }

            setQuestion(trimmedText)

        } finally {

            setLoading(false)
        }
    }

    const handleSubmit = (event) => {

        event.preventDefault()

        sendMessage(question)
    }

    const handleKeyDown = (event) => {

        if (
            event.key === 'Enter' &&
            !event.shiftKey &&
            !event.nativeEvent.isComposing
        ) {
            event.preventDefault()
            sendMessage(question)
        }
    }

    const copyAnswer = async (content, id) => {

        try {

            await navigator.clipboard.writeText(content)

            setCopiedId(id)

            setTimeout(() => {
                setCopiedId(null)
            }, 2000)

        } catch {

            setError('Unable to copy the answer.')
        }
    }

    const clearConversation = () => {

        if (loading) return

        setMessages([])
        setQuestion('')
        setError('')
        setCopiedId(null)

        inputRef.current?.focus()
    }

    return (
        <div className="chat-page">

            {/* Chat header */}

            <div className="chat-header">

                <div>

                    <h1>AI Assistant</h1>

                    <p>
                        Ask questions about your uploaded documents.
                    </p>

                </div>

                <button
                    className="clear-chat-button"
                    onClick={clearConversation}
                    disabled={loading || messages.length === 0}
                >

                    <Trash2 size={17} />

                    Clear chat

                </button>

            </div>

            {/* Main chat container */}

            <section className="chat-container">

                <div
                    className="chat-messages"
                    role="log"
                    aria-live="polite"
                >

                    {/* Welcome screen */}

                    {messages.length === 0 && (

                        <div className="chat-welcome">

                            <div className="chat-welcome-icon">
                                <Sparkles size={38} />
                            </div>

                            <h2>How can I help you today?</h2>

                            <p>
                                Ask a question and discover answers
                                from your personal knowledge base.
                            </p>

                            <div className="chat-suggestions">

                                {suggestions.map((suggestion) => {

                                    const Icon = suggestion.icon

                                    return (

                                        <button
                                            key={suggestion.text}
                                            className={`chat-suggestion ${suggestion.color}`}
                                            onClick={() =>
                                                sendMessage(suggestion.text)
                                            }
                                            disabled={loading}
                                        >

                                            <Icon size={21} />

                                            <span>{suggestion.text}</span>

                                            <ArrowUpRight size={17} />

                                        </button>
                                    )
                                })}

                            </div>

                        </div>
                    )}

                    {/* Conversation messages */}

                    {messages.map((message) => (

                        <div
                            key={message.id}
                            className={`message-row ${
                                message.role === 'user'
                                    ? 'user-message'
                                    : 'assistant-message'
                            }`}
                        >

                            <div className="message-avatar">

                                {message.role === 'user'
                                    ? <User size={20} />
                                    : <Sparkles size={20} />}

                            </div>

                            <div className="message-bubble">

                                <div className="message-label">

                                    {message.role === 'user'
                                        ? 'You'
                                        : 'Knowledge Assistant'}

                                </div>

                                <p className="message-content">
                                    {message.content}
                                </p>

                                {/* Source documents */}

                                {message.sources?.length > 0 && (

                                    <div className="message-sources">

                    <span className="sources-label">
                      Retrieved sources
                    </span>

                                        <div className="source-list">

                                            {message.sources.map((source) => (

                                                <div
                                                    className="source-chip"
                                                    key={source}
                                                >

                                                    <FileText size={15} />

                                                    {source}

                                                </div>

                                            ))}

                                        </div>

                                    </div>
                                )}

                                {/* Copy answer */}

                                {message.role === 'assistant' && (

                                    <button
                                        className="copy-answer"
                                        onClick={() =>
                                            copyAnswer(message.content, message.id)
                                        }
                                    >

                                        {copiedId === message.id ? (
                                            <>
                                                <Check size={15} />
                                                Copied
                                            </>
                                        ) : (
                                            <>
                                                <Copy size={15} />
                                                Copy answer
                                            </>
                                        )}

                                    </button>
                                )}

                            </div>

                        </div>
                    ))}

                    {/* AI typing indicator */}

                    {loading && (

                        <div className="message-row assistant-message">

                            <div className="message-avatar">
                                <Sparkles size={20} />
                            </div>

                            <div className="message-bubble">

                                <div className="message-label">
                                    Knowledge Assistant
                                </div>

                                <div className="typing-indicator">

                                    <span />
                                    <span />
                                    <span />

                                </div>

                                <p className="typing-text">
                                    Searching your documents...
                                </p>

                            </div>

                        </div>
                    )}

                    <div ref={messagesEndRef} />

                </div>

                {/* Error message */}

                {error && (

                    <div className="chat-error" role="alert">

                        <AlertCircle size={19} />

                        {error}

                    </div>
                )}

                {/* Chat input */}

                <div className="chat-input-section">

                    <form
                        className="chat-input-form"
                        onSubmit={handleSubmit}
                    >

            <textarea
                ref={inputRef}
                placeholder="Ask anything about your documents..."
                value={question}
                onChange={(event) =>
                    setQuestion(event.target.value)
                }
                onKeyDown={handleKeyDown}
                rows={1}
                maxLength={1000}
                disabled={loading}
                aria-label="Ask a question"
            />

                        <button
                            type="submit"
                            className="send-message-button"
                            disabled={loading || !question.trim()}
                            aria-label="Send question"
                        >

                            <Send size={21} />

                        </button>

                    </form>

                    <div className="chat-disclaimer">

                        AI-generated answers may contain errors.
                        Verify important information using your documents.

                    </div>

                </div>

            </section>

        </div>
    )
}
