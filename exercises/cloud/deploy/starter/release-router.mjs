export function createReleaseRouter({ timeoutMs = 2000 } = {}) {
  return {
    status: () => ({ active: null, previous: null }),
    promote: async () => { throw new Error('Implement candidate verification and promotion'); },
    rollback: async () => { throw new Error('Implement verified rollback'); },
    handle: (request, response) => response.writeHead(503).end()
  };
}
