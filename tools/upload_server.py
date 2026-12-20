"""Local-only, token-protected upload helper for moving test files to tmp/.

Set QINGYU_UPLOAD_TOKEN before running it. By default it binds 127.0.0.1; if
you need it on the LAN, set QINGYU_UPLOAD_HOST=0.0.0.0 and use a strong token.
"""
import hmac
import os
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
OUT = os.environ.get('QINGYU_UPLOAD_DIR', os.path.join(ROOT, 'tmp'))
TOKEN = os.environ.get('QINGYU_UPLOAD_TOKEN', '')
HOST = os.environ.get('QINGYU_UPLOAD_HOST', '127.0.0.1')
PORT = int(os.environ.get('QINGYU_UPLOAD_PORT', '8900'))


class H(BaseHTTPRequestHandler):
    def do_POST(self):
        if not TOKEN or not hmac.compare_digest(
                self.headers.get('X-Token', ''), TOKEN):
            self.send_error(403, 'forbidden')
            return
        n = int(self.headers.get('Content-Length', '0'))
        name = os.path.basename(self.headers.get('X-Filename', 'upload.bin'))
        if not name or name in ('.', '..'):
            self.send_error(400, 'bad filename')
            return
        data = self.rfile.read(n)
        with open(os.path.join(OUT, name), 'wb') as f:
            f.write(data)
        self.send_response(200)
        self.end_headers()
        self.wfile.write(b'OK %d' % len(data))

    def log_message(self, fmt, *args):
        print(fmt % args, flush=True)


if not TOKEN:
    print('Set QINGYU_UPLOAD_TOKEN before running this helper.', file=sys.stderr)
    raise SystemExit(1)
os.makedirs(OUT, exist_ok=True)
print('Upload server on %s:%d -> %s' % (HOST, PORT, OUT), flush=True)
ThreadingHTTPServer((HOST, PORT), H).serve_forever()
