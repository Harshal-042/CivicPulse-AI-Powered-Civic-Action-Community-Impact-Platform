const http = require('http');

let cachedAlive = null;
let cachedAt = 0;
const CACHE_TTL_MS = 3000;

function isSpringBootReachable() {
  const now = Date.now();
  if (cachedAlive !== null && now - cachedAt < CACHE_TTL_MS) {
    return Promise.resolve(cachedAlive);
  }

  return new Promise((resolve) => {
    const req = http.get(
      {
        hostname: '127.0.0.1',
        port: 8080,
        path: '/api/health',
        timeout: 250,
        headers: {
          'x-civicpulse-proxy-probe': '1',
          Accept: 'application/json',
        },
      },
      (res) => {
        const contentType = String(res.headers['content-type'] || '');
        const alive = res.statusCode === 200 && contentType.includes('application/json');
        res.resume();
        cachedAlive = alive;
        cachedAt = Date.now();
        resolve(alive);
      }
    );

    req.on('timeout', () => {
      req.destroy();
      cachedAlive = false;
      cachedAt = Date.now();
      resolve(false);
    });

    req.on('error', () => {
      cachedAlive = false;
      cachedAt = Date.now();
      resolve(false);
    });
  });
}

module.exports = {
  '/api': {
    target: 'http://127.0.0.1:8080',
    secure: false,
    changeOrigin: true,
    configure(proxy) {
      proxy.on('error', (_err, _req, res) => {
        cachedAlive = false;
        cachedAt = Date.now();
        if (res && 'writeHead' in res && !res.headersSent && !res.writableEnded) {
          res.writeHead(503, { 'Content-Type': 'application/json' });
          res.end(
            JSON.stringify({
              error: 'Spring Boot backend is not running on http://localhost:8080.',
            })
          );
        }
      });
    },
    async bypass(req, res) {
      if (req.headers['x-civicpulse-proxy-probe'] === '1') {
        res.statusCode = 404;
        res.end();
        return req.url;
      }

      const alive = await isSpringBootReachable();
      if (alive) {
        return undefined;
      }

      res.statusCode = 503;
      res.setHeader('Content-Type', 'application/json');
      res.end(
        JSON.stringify({
          error: 'Spring Boot backend is not running on http://localhost:8080.',
        })
      );
      return req.url;
    },
  },
};
