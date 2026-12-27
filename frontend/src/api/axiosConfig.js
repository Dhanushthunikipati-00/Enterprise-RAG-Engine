import axios from 'axios'

const api = axios.create({
    baseURL: '/api',
    timeout: 120000,
    withCredentials: true
})

const csrfApi = axios.create({
    baseURL: '/api',
    timeout: 60000,
    withCredentials: true
})

let pendingCsrfRequest = null

const getCsrfToken = async () => {

    if (!pendingCsrfRequest) {

        pendingCsrfRequest = csrfApi
            .get('/auth/csrf')
            .then(response => response.data)
            .finally(() => {
                pendingCsrfRequest = null
            })
    }

    return pendingCsrfRequest
}

// Attach CSRF token to requests that modify data
api.interceptors.request.use(
    async (config) => {

        const method = config.method?.toUpperCase()

        const protectedMethods = [
            'POST',
            'PUT',
            'PATCH',
            'DELETE'
        ]

        if (protectedMethods.includes(method)) {

            const csrf = await getCsrfToken()

            if (!csrf.token || !csrf.headerName) {

                throw new Error(
                    'Unable to obtain CSRF token'
                )
            }

            config.headers.set(
                csrf.headerName,
                csrf.token
            )
        }

        return config
    },

    (error) => Promise.reject(error)
)

export default api
