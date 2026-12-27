import assert from 'node:assert/strict'
import { spawn } from 'node:child_process'
import { randomBytes } from 'node:crypto'
import { once } from 'node:events'
import { readdirSync, readFileSync } from 'node:fs'
import { after, before, test } from 'node:test'
import { setTimeout as delay } from 'node:timers/promises'
import { createProvider } from './ai-fixture.mjs'

const provider = createProvider()
const api = 'http://127.0.0.1:16632/api'
let app

before(async () => {
    const port = Number(process.env.RAG_TEST_DB_PORT)
    assert.ok(Number.isInteger(port) && port > 0 && port <= 65535 && process.env.RAG_TEST_DB_PASSWORD,
        'Set RAG_TEST_DB_PORT and RAG_TEST_DB_PASSWORD for a disposable local ragtest database')
    provider.listen(0, '127.0.0.1')
    await once(provider, 'listening')
    const jars = readdirSync('target').filter(name => name.endsWith('.jar'))
    assert.equal(jars.length, 1, 'Run Maven clean verify first')
    app = spawn('java', ['-jar', 'target/' + jars[0], '--server.address=127.0.0.1', '--server.port=16632'], {
        stdio: 'inherit',
        env: {
            PATH: process.env.PATH,
            SPRING_PROFILES_ACTIVE: 'cloud',
            CLOUD_DB_URL: 'jdbc:postgresql://127.0.0.1:' + port + '/ragtest',
            CLOUD_DB_USERNAME: 'raguser',
            CLOUD_DB_PASSWORD: process.env.RAG_TEST_DB_PASSWORD,
            GEMINI_API_KEY: 'test-only',
            SPRING_AI_OPENAI_BASE_URL: 'http://127.0.0.1:' + provider.address().port,
            JWT_SECRET: randomBytes(32).toString('base64')
        }
    })
    for (let i = 0; i < 120 && app.exitCode === null; i++) {
        const response = await fetch(api + '/auth/csrf').catch(() => null)
        if (response?.ok) return
        await delay(500)
    }
    assert.fail('Spring Boot did not start')
})

after(() => {
    app?.kill()
    provider.close()
})

async function session() {
    const response = await fetch(api + '/auth/csrf')
    const {headerName, token} = await response.json()
    const csrf = response.headers.get('set-cookie').split(';')[0]
    let cookie = csrf
    return async (path, status, body, method = body ? 'POST' : 'GET') => {
        const headers = {cookie, [headerName]: token}
        if (body && !(body instanceof FormData)) {
            headers['Content-Type'] = 'application/json'
            body = JSON.stringify(body)
        }
        const result = await fetch(api + path, {method, headers, body})
        assert.equal(result.status, status, method + ' ' + path + ' returned ' + result.status)
        const jwt = result.headers.getSetCookie().find(value => value.startsWith('RAG_ACCESS_TOKEN='))
        if (jwt) {
            assert.match(jwt, /HttpOnly/i)
            assert.match(jwt, /Secure/i)
            cookie = jwt.includes('Max-Age=0') ? csrf : csrf + '; ' + jwt.split(';')[0]
        }
        return result.headers.get('content-type')?.includes('application/json')
            ? result.json() : result.text()
    }
}

async function account() {
    const request = await session()
    const username = 'test' + randomBytes(6).toString('hex')
    const credentials = {username, password: randomBytes(16).toString('hex')}
    await request('/auth/register', 201, {...credentials, email: username + '@example.test'})
    const user = await request('/auth/login', 200, credentials)
    assert.equal(user.username, username)
    assert.equal(user.token, undefined)
    assert.equal((await request('/auth/me', 200)).userId, user.userId)
    return request
}

function file(name, content) {
    const form = new FormData()
    form.set('file', new Blob([content]), name)
    return form
}

test('sessions require CSRF, enforce roles and clear the cookie on logout', async () => {
    const response = await fetch(api + '/auth/logout', {method: 'POST'})
    assert.equal(response.status, 403)
    const guest = await session()
    await guest('/auth/login', 401, {username: 'unknown', password: 'wrong-password'})
    const user = await account()
    await user('/auth/admin', 403)
    await user('/auth/logout', 200, {})
    await user('/auth/me', 401)
    await user('/documents', 401)
})

test('invalid documents return a client error and leave the library empty', async () => {
    const user = await account()
    for (const name of ['broken.docx', 'broken.pdf', 'unsupported.csv']) {
        await user('/documents/upload', 400, file(name, 'invalid content'))
    }
    await user('/documents/upload', 400, file('blank.txt', '   '))
    assert.deepEqual(await user('/documents', 200), [])
})

test('search and answers cite the owner’s documents and exclude deleted content', async () => {
    const user = await account()
    const other = await account()
    const guide = 'Workshop_Guide.txt'
    const text = [
        '1. The workshop venue is Cedar Hall.',
        '2. The registration fee is 450 rupees.',
        '3. The instructor is Mira Rao.',
        '4. The coding session uses Java.',
        '5. The lunch break lasts 40 minutes.'
    ].join('\n')
    const search = '/search?query=registration%20fee'
    await user('/documents/upload', 200, file(guide, text))
    await user('/documents/upload', 400, file('renamed.txt', text))
    const [document] = await user('/documents', 200)
    assert.equal(document.totalChunks, 5)
    assert.equal((await user(search, 200))[0].metadata.fileName, guide)
    const ask = question => user('/rag/ask', 200, {question})
    for (const [question, answer] of [
        ['What is the registration fee?', '450 rupees'],
        ['Who is the instructor?', 'Mira Rao'],
        ['How long does the lunch break last?', '40 minutes'],
        ['Which coding language is used?', 'Java']
    ]) {
        const result = await ask(question)
        assert.equal(result.answer, answer)
        assert.deepEqual(result.sources, [guide])
    }
    const missing = await ask('What is the workshop date?')
    assert.match(missing.answer, /not available/)
    assert.deepEqual(missing.sources, [])
    const combined = await ask('Who is the instructor? And what is the registration fee?')
    assert.equal(combined.answer, '1. Mira Rao\n\n2. 450 rupees')
    assert.deepEqual(combined.sources, [guide])

    const path = '/documents/' + document.documentId
    await other(path, 404, null, 'DELETE')
    assert.deepEqual(await other(search, 200), [])
    await other('/documents/upload', 200, file('other.txt', 'The registration fee is 99 rupees.'))
    assert.deepEqual((await other(search, 200)).map(r => r.metadata.fileName), ['other.txt'])
    assert.equal((await ask('What is the registration fee?')).answer, '450 rupees')
    await user(path, 200, null, 'DELETE')
    assert.deepEqual(await user(search, 200), [])
    assert.deepEqual((await ask('Who is the instructor?')).sources, [])
    assert.equal((await other(search, 200)).length, 1)
    const [remaining] = await other('/documents', 200)
    await other('/documents/' + remaining.documentId, 200, null, 'DELETE')
})

test('project questions return separate, cited resume entries and exclude ongoing work', async () => {
    const user = await account()
    const name = 'sample-resume.pdf'
    const question = 'Which projects have they completed?'
    const pdf = readFileSync(new URL('./fixtures/sample-resume.pdf', import.meta.url))
    await user('/documents/upload', 200, file(name, pdf))
    const [document] = await user('/documents', 200)
    const result = await user('/rag/ask', 200, {question})
    assert.match(result.answer, /Campus Library Portal/)
    assert.match(result.answer, /City Bus Tracker/)
    assert.doesNotMatch(result.answer, /Plant Monitor|Data Analytics Foundations|asha@/)
    assert.deepEqual(result.sources, [name])

    const other = await account()
    const isolated = await other('/rag/ask', 200, {question})
    assert.deepEqual(isolated.sources, [])
    assert.match(isolated.answer, /not available/)
    await user('/documents/' + document.documentId, 200, null, 'DELETE')
    const removed = await user('/rag/ask', 200, {question})
    assert.deepEqual(removed.sources, [])
    assert.match(removed.answer, /not available/)
})

test('older flattened resume chunks support verified, non-contiguous project titles', async () => {
    const user = await account()
    const name = 'legacy.txt'
    // A pre-fix upload stored the whole resume on one line with no title boundaries.
    const text = 'EDUCATION B.Tech PROJECTS Campus Library Portal | Java ' +
        'Built a Spring Boot service to process loans and book reservations. ' +
        'City Bus Tracker | React Developed search for bus routes and published times. ' +
        'Plant Monitor (in progress) CERTIFICATIONS Data Analytics Foundations'
    await user('/documents/upload', 200, file(name, text))
    const answer = await user('/rag/ask', 200, {question: 'Which projects have they completed?'})
    assert.match(answer.answer, /• Campus Library Portal\n• City Bus Tracker/)
    assert.doesNotMatch(answer.answer, /Plant Monitor|Data Analytics Foundations|Imaginary App/)
    assert.deepEqual(answer.sources, [name])
    const [document] = await user('/documents', 200)
    await user('/documents/' + document.documentId, 200, null, 'DELETE')
})
