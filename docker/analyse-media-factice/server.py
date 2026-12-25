"""Faux service analyse-media, pour le développement seulement.

Il respecte le contrat de l'ADR 0012 mais ne regarde pas l'image : tous les scores sont nuls.
"""

import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PORT = 8000
MAX_BODY_BYTES = 200 * 1024
HEALTH_PATHS = {"/health/liveness", "/health/readiness"}
FUTURE_PATHS = {"/v1/ages/estimations", "/v1/documents/lectures"}
ANALYSIS = {
    "modele": "factice",
    "version": "0",
    "scores": {"nudite_explicite": 0.0, "suggestif": 0.0},
    "dureeMs": 0,
}


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path in HEALTH_PATHS:
            self._reply(200, {"status": "UP"})
        else:
            self._reply(404, {"erreur": "introuvable"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", 0))
        if length > MAX_BODY_BYTES:
            self.close_connection = True
            self._reply(413, {"erreur": "image trop lourde"})
            return
        self.rfile.read(length)
        if self.path == "/v1/images/analyses":
            self._reply(200, ANALYSIS)
        elif self.path in FUTURE_PATHS:
            self._reply(501, {"erreur": "non disponible"})
        else:
            self._reply(404, {"erreur": "introuvable"})

    def _reply(self, status, body):
        payload = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)


if __name__ == "__main__":
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
