import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'

import {
    UploadCloud,
    FileText,
    X,
    CheckCircle2,
    AlertCircle,
    ArrowRight,
    Loader2,
    ShieldCheck,
    FileCheck2
} from 'lucide-react'

import { uploadDocument } from '../api/documentApi'
import '../styles/upload.css'

export default function Upload() {

    const inputRef = useRef(null)

    const [file, setFile] = useState(null)
    const [dragging, setDragging] = useState(false)
    const [uploading, setUploading] = useState(false)
    const [progress, setProgress] = useState(0)
    const [error, setError] = useState('')
    const [result, setResult] = useState('')

    const MAX_SIZE = 10 * 1024 * 1024

    const allowedFormats = ['pdf', 'docx', 'txt']

    const selectFile = (selectedFile) => {

        if (!selectedFile || uploading) return

        setError('')
        setResult('')
        setProgress(0)
        setFile(null)

        const extension = selectedFile.name
            .split('.')
            .pop()
            .toLowerCase()

        if (
            !selectedFile.name.includes('.') ||
            !allowedFormats.includes(extension)
        ) {
            setError('Only PDF, DOCX and TXT files are supported.')
            return
        }

        if (selectedFile.size === 0) {
            setError('The selected file is empty.')
            return
        }

        if (selectedFile.size > MAX_SIZE) {
            setError('File size must be 10 MB or smaller.')
            return
        }

        setFile(selectedFile)
    }

    const handleDrop = (event) => {

        event.preventDefault()
        setDragging(false)

        if (uploading) return

        if (event.dataTransfer.files.length !== 1) {
            setFile(null)
            setResult('')
            setError('Please upload one document at a time.')
            return
        }

        selectFile(event.dataTransfer.files[0])
    }

    const removeFile = () => {

        setFile(null)
        setProgress(0)
        setError('')
        setResult('')

        if (inputRef.current) {
            inputRef.current.value = ''
        }
    }

    const formatSize = (bytes) => {

        if (bytes < 1024) {
            return `${bytes} B`
        }

        if (bytes < 1024 * 1024) {
            return `${(bytes / 1024).toFixed(2)} KB`
        }

        return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
    }

    const handleUpload = async () => {

        if (!file || uploading) return

        setUploading(true)
        setError('')
        setResult('')
        setProgress(0)

        try {

            const response = await uploadDocument(
                file,
                setProgress
            )

            setProgress(100)
            setResult(response)
            setFile(null)

            if (inputRef.current) {
                inputRef.current.value = ''
            }

        } catch (err) {

            if (err.response?.status === 401) {

                setError(
                    'Your session has expired. Please sign out and sign in again.'
                )

            } else if (err.response?.status === 403) {

                setError(
                    'You do not have permission to upload documents.'
                )

            } else if (err.response?.status === 413) {

                setError('The uploaded file is too large.')

            } else if (err.code === 'ECONNABORTED') {

                setError(
                    'The request timed out. The server may still be processing your document.'
                )

            } else {

                const message = err.response?.data

                setError(
                    typeof message === 'string'
                        ? message
                        : message?.error ||
                        'Upload failed. Please check the backend connection.'
                )
            }

        } finally {
            setUploading(false)
        }
    }

    return (
        <div className="upload-page">

            <div className="upload-heading">

                <h1>Upload documents</h1>

                <p>
                    Add documents to your personal knowledge base.
                </p>

            </div>

            <div className="upload-layout">

                {/* Upload area */}

                <section className="upload-panel">

                    <div
                        className={`drop-zone ${
                            dragging ? 'drop-zone-active' : ''
                        }`}

                        onDragOver={(event) => {
                            event.preventDefault()

                            if (!uploading) {
                                setDragging(true)
                            }
                        }}

                        onDragLeave={() => setDragging(false)}

                        onDrop={handleDrop}
                    >

                        <div className="upload-icon">
                            <UploadCloud size={38} />
                        </div>

                        <h2>Drag and drop your document</h2>

                        <p>or choose a file from your device</p>

                        <input
                            ref={inputRef}
                            type="file"
                            accept=".pdf,.docx,.txt"
                            hidden
                            disabled={uploading}
                            onChange={(event) => {
                                selectFile(event.target.files[0])
                                event.target.value = ''
                            }}
                        />

                        <button
                            type="button"
                            className="browse-button"
                            disabled={uploading}
                            onClick={() => inputRef.current?.click()}
                        >
                            Browse files
                        </button>

                        <span className="upload-limit">
              PDF, DOCX or TXT · Maximum 10 MB
            </span>

                    </div>

                    {/* Selected file */}

                    {file && (
                        <div className="selected-file">

                            <div className="selected-file-icon">
                                <FileText size={25} />
                            </div>

                            <div className="selected-file-info">

                                <strong>{file.name}</strong>

                                <span>{formatSize(file.size)}</span>

                            </div>

                            {!uploading && (
                                <button
                                    className="remove-file"
                                    onClick={removeFile}
                                    aria-label="Remove selected file"
                                >
                                    <X size={20} />
                                </button>
                            )}

                        </div>
                    )}

                    {/* Upload progress */}

                    {uploading && (
                        <div className="upload-progress">

                            <div className="progress-info">

                <span>
                  {progress < 100
                      ? 'Uploading document...'
                      : 'Processing document and embeddings...'}
                </span>

                                <span>{progress}%</span>

                            </div>

                            <div
                                className="progress-track"
                                role="progressbar"
                                aria-label="File transfer progress"
                                aria-valuenow={progress}
                                aria-valuemin={0}
                                aria-valuemax={100}
                            >

                                <div
                                    className="progress-fill"
                                    style={{ width: `${progress}%` }}
                                />

                            </div>

                        </div>
                    )}

                    {/* Error message */}

                    {error && (
                        <div className="upload-error" role="alert">

                            <AlertCircle size={21} />

                            <span>{error}</span>

                        </div>
                    )}

                    {/* Success message */}

                    {result && (
                        <div className="upload-success" role="status">

                            <div className="success-heading">

                                <CheckCircle2 size={23} />

                                <h3>Upload successful</h3>

                            </div>

                            <p className="upload-result">
                                {result}
                            </p>

                            <Link to="/chat" className="ask-document">

                                Ask about your documents

                                <ArrowRight size={17} />

                            </Link>

                        </div>
                    )}

                    {/* Upload button */}

                    <button
                        className="upload-submit"
                        disabled={!file || uploading}
                        onClick={handleUpload}
                    >

                        {uploading ? (
                            <>
                                <Loader2 size={20} className="spinner" />
                                Processing...
                            </>
                        ) : (
                            <>
                                <UploadCloud size={20} />
                                Upload document
                            </>
                        )}

                    </button>

                </section>

                {/* Information panel */}

                <aside className="upload-information">

                    <div className="upload-info-card">

                        <h3>Supported formats</h3>

                        <div className="upload-format">

                            <div className="file-badge pdf-badge">
                                PDF
                            </div>

                            <div>
                                <strong>PDF documents</strong>
                                <p>Text-based PDF files</p>
                            </div>

                        </div>

                        <div className="upload-format">

                            <div className="file-badge docx-badge">
                                DOCX
                            </div>

                            <div>
                                <strong>Word documents</strong>
                                <p>Microsoft Word files</p>
                            </div>

                        </div>

                        <div className="upload-format">

                            <div className="file-badge txt-badge">
                                TXT
                            </div>

                            <div>
                                <strong>Text documents</strong>
                                <p>UTF-8 plain text files</p>
                            </div>

                        </div>

                    </div>

                    <div className="upload-tip">

                        <div className="tip-heading">

                            <ShieldCheck size={23} />

                            <h3>Personal knowledge base</h3>

                        </div>

                        <p>
                            Uploaded document chunks are associated
                            with your authenticated account.
                        </p>

                    </div>

                    <div className="upload-note">

                        <FileCheck2 size={23} />

                        <div>

                            <h3>After uploading</h3>

                            <p>
                                Your document is processed for semantic
                                search and AI-powered question answering.
                            </p>

                        </div>

                    </div>

                </aside>

            </div>

        </div>
    )
}