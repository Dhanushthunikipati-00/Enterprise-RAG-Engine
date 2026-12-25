import api from './axiosConfig'

export const searchDocuments = async (query) => {

    const response = await api.get('/search', {
        params: {
            query: query.trim()
        }
    })

    return response.data
}