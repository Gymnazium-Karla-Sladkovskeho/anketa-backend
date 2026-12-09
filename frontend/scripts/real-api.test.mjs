import assert from 'node:assert/strict';
import { createServer } from 'vite';

// This verifies the real transport against explicit HTTP fixtures, without contacting a live service.
process.env.VITE_API_URL = 'https://backend.example.test/gateway';
process.env.API_PROXY_TARGET = 'http://127.0.0.1:18080';
const server = await createServer({
  server: { middlewareMode: true, hmr: false, watch: null },
  appType: 'custom'
});
const originalFetch = globalThis.fetch;
try {
  const { login } = await server.ssrLoadModule('/src/lib/features/auth/api/auth.api.ts');
  const { usersApi } = await server.ssrLoadModule('/src/lib/features/users/api/users.api.ts');
  const { surveysApi, getOwnedSurvey } = await server.ssrLoadModule(
    '/src/lib/features/surveys/api/surveys.api.ts'
  );
  const { templatesApi } = await server.ssrLoadModule(
    '/src/lib/features/templates/api/templates.api.ts'
  );
  const { ApiError } = await server.ssrLoadModule('/src/lib/core/api/index.ts');
  const poll = {
    id: 7,
    name: 'Contract survey',
    from: '2026-01-01T00:00:00Z',
    to: '2026-02-01T00:00:00Z',
    teacher: { id: 3, name: 'Test', lastname: 'Teacher', active: true },
    questions: [{ type: 'OPEN', name: 'Comment' }]
  };
  const requests = [];
  let deleted = false;
  globalThis.fetch = async (request) => {
    const url = new URL(request.url);
    assert.equal(url.origin, 'https://backend.example.test');
    assert.equal(request.credentials, 'same-origin');
    requests.push({ path: url.pathname, method: request.method });
    const path = url.pathname.replace(/^\/gateway/, '');
    if (path !== '/auth')
      assert.equal(request.headers.get('Authorization'), 'Bearer contract-token');
    if (request.method === 'POST' && path === '/auth') {
      assert.deepEqual(await request.json(), {
        username: 'teacher',
        password: 'test-password'
      });
      return Response.json(
        { access_token: 'contract-token', token_type: 'Bearer', expires_in: 3600 },
        { status: 201 }
      );
    }
    if (path === '/auth/me')
      return Response.json({ name: 'Test', lastname: 'Teacher', role: 'ROLE_TEACHER' });
    if (path === '/poll' && request.method === 'GET') return Response.json(deleted ? [] : [poll]);
    if (path === '/poll/7' && request.method === 'GET') return Response.json(poll);
    if (path === '/poll/7' && request.method === 'PATCH') {
      assert.equal(request.headers.get('Content-Type'), 'application/json');
      const body = await request.json();
      assert.deepEqual(Object.keys(body), ['to']);
      poll.to = body.to;
      return new Response(null, { status: 204 });
    }
    if (path === '/poll/7' && request.method === 'DELETE') {
      deleted = true;
      return new Response(null, { status: 204 });
    }
    if (path === '/poll' && request.method === 'POST') {
      const body = await request.json();
      assert.deepEqual(body, {
        name: 'New survey',
        from: '2026-01-01T00:00:00Z',
        to: '2026-03-01T00:00:00Z',
        questions: [{ type: 'NUMERIC', name: 'Rating' }]
      });
      return new Response(null, { status: 201 });
    }
    if (path === '/poll/pdf/7')
      return new Response('%PDF-backend-fixture', {
        headers: { 'Content-Type': 'application/pdf' }
      });
    if (path === '/student' && request.method === 'POST') {
      assert.deepEqual(await request.json(), {
        name: 'Test',
        lastname: 'Student',
        class: '1.A',
        username: 'test.student'
      });
      return Response.json({ username: 'test.student', password: 'generated' }, { status: 201 });
    }
    if (path === '/auth/password/3') {
      assert.equal(request.method, 'POST');
      assert.equal(url.search, '');
      return Response.json({ username: 'teacher', password: 'generated' }, { status: 201 });
    }
    if (path === '/teacher') {
      const page = Number(url.searchParams.get('page'));
      if (page === 99) return new Response('Unavailable', { status: 404 });
      return Response.json({
        page,
        page_size: 100,
        total_pages: 2,
        payload: [{ id: page, name: 'Test', lastname: 'Teacher', active: true }]
      });
    }
    if (path === '/template/global' && request.method === 'POST')
      return new Response(null, { status: 201 });
    return new Response('Backend route unavailable', { status: 404 });
  };
  assert.equal((await login({ login: 'teacher', password: 'test-password' })).role, 'teacher');
  assert.equal((await getOwnedSurvey(7)).id, 7);
  const beforeForbidden = requests.length;
  await assert.rejects(getOwnedSurvey(99), (e) => e instanceof ApiError && e.status === 403);
  assert.equal(requests.length, beforeForbidden + 1); // Own list only; no read of another author's survey.
  await surveysApi.changeClosingDate(7, '2026-12-01T00:00:00.000Z');
  assert.equal((await getOwnedSurvey(7)).to, '2026-12-01T00:00:00.000Z');
  const input = {
    name: 'New survey',
    from: '2026-01-01T00:00:00Z',
    to: '2026-03-01T00:00:00Z',
    questions: [{ type: 'NUMERIC', name: 'Rating' }]
  };
  assert.equal(await surveysApi.create(input), undefined);
  assert.equal((await surveysApi.pdf(7)).type, 'application/pdf');
  await usersApi.createStudent({
    name: 'Test',
    lastname: 'Student',
    class: '1.A',
    username: 'test.student'
  });
  await usersApi.resetPassword(3);
  assert.equal(
    await templatesApi.create(
      { name: 'Global', questions: [{ type: 'OPEN', name: 'Comment' }] },
      true
    ),
    undefined
  );
  assert.deepEqual(
    (await usersApi.allTeachers()).map((teacher) => teacher.id),
    [1, 2]
  );
  await assert.rejects(usersApi.teachers(99), (e) => e instanceof ApiError && e.status === 404);
  await surveysApi.remove(7);
  await assert.rejects(getOwnedSurvey(7), (e) => e instanceof ApiError && e.status === 403);
  const proxy = server.config.server.proxy['/api'];
  assert.equal(proxy.target, 'http://127.0.0.1:18080');
  assert.equal(proxy.rewrite('/api/poll/7'), '/poll/7');
  console.log(
    'Real transport contract checks passed: authenticated fetch, URL prefix, payloads, empty responses, ownership, PDF, and development proxy. No live backend was contacted.'
  );
} finally {
  globalThis.fetch = originalFetch;
  await server.close();
}
