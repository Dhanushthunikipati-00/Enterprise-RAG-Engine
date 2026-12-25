import api from './axiosConfig'

export const askQuestion = async (question) => {

    const response = await api.post(
        '/rag/ask',
        {
            question: question.trim()
        },
        {
            timeout: 300000
        }
    )

    return response.data
}