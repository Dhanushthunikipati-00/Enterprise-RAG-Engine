import api from './axiosConfig'

// Upload a document
export const uploadDocument = async (file, onProgress) => {

    const formData = new FormData()

    formData.append('file', file)

    const response = await api.post(
        '/documents/upload',
        formData,
        {
            timeout: 300000,

            onUploadProgress: (event) => {

                if (event.total && onProgress) {

                    const percentage = Math.round(
                        (event.loaded * 100) / event.total
                    )

                    onProgress(percentage)
                }
            }
        }
    )

    return response.data
}

// Retrieve all documents belonging to the logged-in user
export const getDocuments = async () => {

    const response = await api.get('/documents')

    return response.data
}

// Delete a document using its unique ID
export const deleteDocument = async (documentId) => {

    if (!documentId) {
        throw new Error('Document ID is required')
    }

    const response = await api.delete(
        `/documents/${encodeURIComponent(documentId)}`
    )

    return response.data
}