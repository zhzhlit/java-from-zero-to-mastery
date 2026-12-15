import { once } from 'node:events';
import { createServer } from 'node:http';
import { createInterface } from 'node:readline';
import { createReleaseRouter } from './release-router.mjs';

const ports = process.argv.slice(2).map(Number);
if (ports.length !== 3 || new Set(ports).size !== 3
  || !ports.every(port => Number.isInteger(port) && port > 0 && port <= 65535)) {
  console.error('Usage: node rehearse.mjs <router-port> <blue-port> <green-port>');
  process.exit(1);
}
const [routerPort, bluePort, greenPort] = ports;
const router = createReleaseRouter();
const server = createServer(router.handle);
server.listen(routerPort, '127.0.0.1');
try {
  await once(server, 'listening');
} catch (error) {
  console.error(error.message);
  process.exit(1);
}

console.log('Commands: blue, green, rollback, status, quit');
const input = createInterface({ input: process.stdin });
try {
  for await (const line of input) {
    const command = line.trim();
    if (command === 'quit') break;
    try {
      let result;
      switch (command) {
        case 'blue': result = await router.promote({ port: bluePort, title: 'blue' }); break;
        case 'green': result = await router.promote({ port: greenPort, title: 'green' }); break;
        case 'rollback': result = await router.rollback(); break;
        case 'status': result = router.status(); break;
        default: throw new Error('Unknown command');
      }
      console.log(JSON.stringify(result));
    } catch (error) {
      console.error(error.message);
    }
  }
} finally {
  input.close();
  server.close();
}
