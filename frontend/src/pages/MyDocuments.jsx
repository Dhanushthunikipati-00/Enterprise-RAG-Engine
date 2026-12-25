import { useEffect, useMemo, useRef, useState } from 'react'

import {
    Files,
    FileText,
    FileSpreadsheet,
    File,
    Layers,
    Search,
    Trash2,
    RefreshCw,
    FolderOpen,
    AlertTriangle,
    X,
    CalendarDays,
    CheckCircle2,
    LoaderCircle
} from 'lucide-react'

import {
    getDocuments,
    deleteDocument
} from '../api/documentApi'

import '../styles/myDocuments.css'

export default function MyDocuments() {

    const [documents, setDocuments] = useState([])
    const [searchTerm, setSearchTerm] = useState('')
    const [loading, setLoading] = useState(true)
    const [deleting, setDeleting] = useState(false)
    const [error, setError] = useState('')
    const [success, setSuccess] = useState('')
    const [selectedDocument, setSelectedDocument] = useState(null)

    const dialogRef = useRef(null)
    const requestId = useRef(0)

    // Fetch uploaded documents
    const fetchDocuments = async () => {

        const currentRequest = ++requestId.current

        try {
            setLoading(true)
            setError('')

            const data = await getDocuments()

            if (currentRequest !== requestId.current) return

            if (!Array.isArray(data)) {
                throw new Error('Invalid document response')
            }

            setDocuments(data)

        } catch (err) {

            if (currentRequest !== requestId.current) return

            setError(
                err.response?.status === 401
                    ? 'Your session has expired. Please sign in again.'
                    : 'Unable to load documents. Please try again.'
            )

        } finally {

            if (currentRequest === requestId.current) {
                setLoading(false)
            }
        }
    }

    // Load documents when the page opens
    useEffect(() => {

        let active = true

        getDocuments()
            .then((data) => {

                if (!active) return

                if (!Array.isArray(data)) {
                    throw new Error('Invalid document response')
                }

                setDocuments(data)
            })
            .catch((err) => {

                if (!active) return

                setError(
                    err.response?.status === 401
                        ? 'Your session has expired. Please sign in again.'
                        : 'Unable to load documents. Please try again.'
                )
            })
            .finally(() => {

                if (active) {
                    setLoading(false)
                }
            })

        return () => {
            active = false
        }

    }, [])

    // Automatically hide success notification
    useEffect(() => {

        if (!success) return

        const timer = setTimeout(() => {
            setSuccess('')
        }, 4000)

        return () => clearTimeout(timer)

    }, [success])

    // Filter documents by file name
    const filteredDocuments = useMemo(() => {

        return documents.filter((document) =>
            document.fileName
                .toLowerCase()
                .includes(searchTerm.trim().toLowerCase())
        )

    }, [documents, searchTerm])

    // Calculate total stored chunks
    const totalChunks = useMemo(() => {

        return documents.reduce(
            (total, document) =>
                total + (document.totalChunks || 0),
            0
        )

    }, [documents])

    // Count unique file formats
    const totalFormats = useMemo(() => {

        return new Set(
            documents.map((document) => document.fileType)
        ).size

    }, [documents])

    // Format upload date
    const formatDate = (date) => {

        if (!date) return 'Unknown'

        const parsedDate = new Date(date)

        if (Number.isNaN(parsedDate.getTime())) {
            return 'Unknown'
        }

        return parsedDate.toLocaleString('en-IN', {
            day: '2-digit',
            month: 'short',
            year: 'numeric',
            hour: '2-digit',
            minute: '2-digit',
            hour12: true
        })
    }

    // Display file type icons
    const getFileIcon = (type) => {

        switch (type?.toUpperCase()) {

            case 'PDF':
                return <FileText size={24} />

            case 'DOCX':
                return <FileSpreadsheet size={24} />

            case 'TXT':
                return <File size={24} />

            default:
                return <Files size={24} />
        }
    }

    // Open delete confirmation dialog
    const openDeleteDialog = (document) => {

        setSelectedDocument(document)
        setError('')
        setSuccess('')

        dialogRef.current?.showModal()
    }

    // Close delete confirmation dialog
    const closeDeleteDialog = () => {

        if (deleting) return

        dialogRef.current?.close()
        setSelectedDocument(null)
    }

    // Delete selected document
    const handleDelete = async () => {

        if (!selectedDocument || deleting) return

        try {

            setDeleting(true)
            setError('')

            await deleteDocument(
                selectedDocument.documentId
            )

            setDocuments((previousDocuments) =>
                previousDocuments.filter(
                    (document) =>
                        document.documentId !==
                        selectedDocument.documentId
                )
            )

            setSuccess(
                `${selectedDocument.fileName} deleted successfully.`
            )

            dialogRef.current?.close()
            setSelectedDocument(null)

        } catch (err) {

            dialogRef.current?.close()
            setSelectedDocument(null)

            setError(
                err.response?.status === 404
                    ? 'Document not found. Please refresh the page.'
                    : 'Unable to delete document. Please try again.'
            )

        } finally {
            setDeleting(false)
        }
    }

    return (

        <div className="documents-page">

            {/* Page header */}

            <div className="documents-header">

                <div>
                    <h1>My Documents</h1>

                    <p>
                        Organize and manage your personal
                        knowledge base.
                    </p>
                </div>

                <button
                    className="documents-refresh-btn"
                    onClick={fetchDocuments}
                    disabled={loading || deleting}
                >
                    <RefreshCw
                        size={17}
                        className={loading ? 'documents-spin' : ''}
                    />

                    Refresh
                </button>

            </div>

            {/* Summary cards */}

            <div className="documents-stats">

                <div className="document-stat-card stat-lavender">

                    <div className="document-stat-icon">
                        <Files size={25} />
                    </div>

                    <div>
                        <p>Total Documents</p>
                        <h2>{documents.length}</h2>
                    </div>

                </div>

                <div className="document-stat-card stat-mint">

                    <div className="document-stat-icon">
                        <Layers size={25} />
                    </div>

                    <div>
                        <p>Stored Chunks</p>
                        <h2>{totalChunks}</h2>
                    </div>

                </div>

                <div className="document-stat-card stat-peach">

                    <div className="document-stat-icon">
                        <FolderOpen size={25} />
                    </div>

                    <div>
                        <p>File Formats</p>
                        <h2>{totalFormats}</h2>
                    </div>

                </div>

            </div>

            {/* Success notification */}

            {success && (

                <div
                    className="documents-success"
                    role="status"
                >
                    <CheckCircle2 size={19} />

                    <span>{success}</span>

                    <button
                        onClick={() => setSuccess('')}
                        aria-label="Dismiss success message"
                    >
                        <X size={17} />
                    </button>
                </div>

            )}

            {/* Error notification */}

            {error && (

                <div
                    className="documents-error"
                    role="alert"
                >
                    <AlertTriangle size={19} />

                    <span>{error}</span>

                    <button
                        onClick={() => setError('')}
                        aria-label="Dismiss error message"
                    >
                        <X size={17} />
                    </button>
                </div>

            )}

            {/* Document library */}

            <div className="documents-library">

                <div className="documents-library-header">

                    <div>
                        <h2>Document Library</h2>

                        <p>
                            {filteredDocuments.length}
                            {' '}
                            {filteredDocuments.length === 1
                                ? 'document'
                                : 'documents'}
                        </p>
                    </div>

                    <div className="documents-search">

                        <Search size={18} />

                        <input
                            type="text"
                            placeholder="Search documents..."
                            aria-label="Search documents"
                            value={searchTerm}
                            onChange={(event) =>
                                setSearchTerm(event.target.value)
                            }
                        />

                        {searchTerm && (

                            <button
                                onClick={() => setSearchTerm('')}
                                aria-label="Clear search"
                            >
                                <X size={16} />
                            </button>

                        )}

                    </div>

                </div>

                {/* Loading state */}

                {loading ? (

                    <div className="documents-loading">

                        <LoaderCircle
                            size={35}
                            className="documents-spin"
                        />

                        <p>Loading your documents...</p>

                    </div>

                ) : filteredDocuments.length === 0 ? (

                    <div className="documents-empty">

                        <div className="documents-empty-icon">
                            <FolderOpen size={42} />
                        </div>

                        <h3>
                            {error
                                ? 'Unable to display documents'
                                : searchTerm
                                    ? 'No matching documents'
                                    : 'No documents yet'}
                        </h3>

                        <p>
                            {error
                                ? 'Please refresh and try again.'
                                : searchTerm
                                    ? 'Try a different search term.'
                                    : 'Upload your first document to get started.'}
                        </p>

                    </div>

                ) : (

                    <div className="documents-list">

                        {filteredDocuments.map((document) => (

                            <div
                                className="document-row"
                                key={document.documentId}
                            >

                                <div className="document-main-info">

                                    <div
                                        className={
                                            `document-file-icon ${
                                                document.fileType
                                                    ?.toLowerCase()
                                            }`
                                        }
                                    >
                                        {getFileIcon(document.fileType)}
                                    </div>

                                    <div className="document-details">

                                        <h3 title={document.fileName}>
                                            {document.fileName}
                                        </h3>

                                        <div className="document-date">

                                            <CalendarDays size={14} />

                                            <span>
                                                {formatDate(
                                                    document.uploadedAt
                                                )}
                                            </span>

                                        </div>

                                    </div>

                                </div>

                                <div className="document-meta">

                                    <span className="document-type-badge">
                                        {document.fileType}
                                    </span>

                                    <span className="document-chunks">

                                        <Layers size={15} />

                                        {document.totalChunks}
                                        {' '}
                                        {document.totalChunks === 1
                                            ? 'chunk'
                                            : 'chunks'}

                                    </span>

                                </div>

                                <button
                                    className="document-delete-btn"
                                    onClick={() =>
                                        openDeleteDialog(document)
                                    }
                                    aria-label={
                                        `Delete ${document.fileName}`
                                    }
                                    title="Delete document"
                                    disabled={deleting}
                                >
                                    <Trash2 size={18} />
                                </button>

                            </div>

                        ))}

                    </div>

                )}

            </div>

            {/* Delete confirmation popup */}

            <dialog
                ref={dialogRef}
                className="document-delete-dialog"
                aria-labelledby="delete-dialog-title"
                onCancel={(event) => {

                    if (deleting) {
                        event.preventDefault()
                    } else {
                        setSelectedDocument(null)
                    }
                }}
            >

                <div className="delete-dialog-content">

                    <div className="delete-dialog-icon">
                        <Trash2 size={28} />
                    </div>

                    <h2 id="delete-dialog-title">
                        Delete document?
                    </h2>

                    <p>
                        Are you sure you want to delete
                        {' '}
                        <strong>
                            {selectedDocument?.fileName}
                        </strong>
                        ?
                    </p>

                    <p className="delete-dialog-warning">
                        This will permanently remove the document
                        and its associated vector embeddings.
                        This action cannot be undone.
                    </p>

                    <div className="delete-dialog-actions">

                        <button
                            className="delete-cancel-btn"
                            onClick={closeDeleteDialog}
                            disabled={deleting}
                        >
                            Cancel
                        </button>

                        <button
                            className="delete-confirm-btn"
                            onClick={handleDelete}
                            disabled={deleting}
                        >
                            {deleting ? (
                                <>
                                    <LoaderCircle
                                        size={17}
                                        className="documents-spin"
                                    />
                                    Deleting...
                                </>
                            ) : (
                                <>
                                    <Trash2 size={17} />
                                    Delete
                                </>
                            )}
                        </button>

                    </div>

                </div>

            </dialog>

        </div>
    )
}