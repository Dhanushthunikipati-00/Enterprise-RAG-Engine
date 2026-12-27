import { createServer } from 'node:http'

// Keep the cloud adapter, request paths and vector dimensions under test
// without sending any document or API key to a remote model.
export function createProvider() {
    return createServer(async (request, response) => {
        let body = ''
        for await (const chunk of request) body += chunk
        const {input, model, messages, dimensions} = JSON.parse(body)
        response.setHeader('Content-Type', 'application/json')

        if (request.url === '/v1beta/openai/embeddings' && dimensions === 768) {
            const texts = Array.isArray(input) ? input : [input]
            const data = texts.map((text, index) => {
                const embedding = Array(768).fill(0)
                const topics = ['fee', 'instructor', 'lunch', 'workshop', 'coding']
                const topic = topics.findIndex(word => text.toLowerCase().includes(word))
                embedding[topic === -1 ? topics.length : topic] = 1
                return {object: 'embedding', embedding, index}
            })
            return response.end(JSON.stringify({object: 'list', model, data}))
        }

        if (request.url === '/v1beta/openai/chat/completions') {
            const prompt = messages.at(-1).content
            const quote = prompt.includes('coding session uses Java') && prompt.includes('Which coding')
            let content = quote ? (prompt.includes('Quoted answer: Java') ? 'YES' : 'Java') : 'NONE'
            if (prompt.includes('Campus Library Portal') && prompt.includes('City Bus Tracker')) {
                content = prompt.includes('Quoted answer:') ? 'YES' : 'Campus Library Portal\nCity Bus Tracker\nPlant Monitor\nImaginary App'
            }
            return response.end(JSON.stringify({
                id: 'fixture', object: 'chat.completion', created: 1, model,
                choices: [{index: 0, message: {role: 'assistant', content}, finish_reason: 'stop'}]
            }))
        }

        response.writeHead(400).end(JSON.stringify({error: 'Unexpected AI request'}))
    })
}
