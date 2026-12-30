"""Loopback-only catalogue and synthetic session. Never forwards requests."""
import argparse
import base64
import json
import secrets
import ssl
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[3]
IMAGE = (ROOT / 'components/core/ui/src/commonMain/composeResources/drawable/default_start_image.jpeg').read_bytes()
GUEST = json.loads((ROOT / 'components/profile/unauthorized/remote-content/guest-profile.example.json').read_text())
DATE = '2030-05-01T10:00:00.000Z'
ACCOUNT = dict(id=73, email="ios@example.invalid", name="Симулятор", surname="Тестов",
               number="", birthday="1990-01-01", createdAt=DATE, sex="male", address=None,
               age=None, comment_for_address=None, instagram=None, photo_id=None, team=None,
               telegram=None, vk=None, whatsapp=None)
ACCOUNTS = {ACCOUNT["email"]: ACCOUNT,
            "70000000074": dict(ACCOUNT, id=74, name="Макет", email=None, number="70000000074")}


def session_token(account):
    claims = json.dumps(dict(userId=account['id'], role='user', iat=1, exp=4102444800)).encode()
    return "fixture." + base64.urlsafe_b64encode(claims).decode().rstrip("=") + ".fixture"


def start(env, base, detail):
    picture = dict(fullPath=base + 'poster.jpg', path='poster.jpg', extension='jpg',
                   name='poster.jpg', id=43, createdAt=DATE, updatedAt=DATE, main_news_id=None, lastModified=None)
    data = dict.fromkeys(('afisha_link archive_start_code city city_id close_reg conditionFile condition_file '
                          'condition_short coordinates copernico_id copernico_preset driving_directions finish_reg '
                          'isRescheduled payment_type photos_link rang reg_link reg_on_loc result_columns_json result_json '
                          'results_link search_service season_id serial_number short_name start_reg start_time status').split())
    data.update(id=42, name='Тестовый старт ' + env, slug='fixture-' + env, start_date=DATE,
                registration_start_date='2025-01-01T00:00:00.000Z', registration_end_date=DATE,
                createdAt=DATE, updatedAt=DATE, kindOfSports=[], viewsCount=1, on_main_page=True,
                reg_on_site=True, isClosed=False, isOpen='true', results=[], description='SportSauce ' + env,
                start_status=dict(code=3, name='Регистрация открыта'), payment_disabled=None,
                afishaLinkFile=picture, poster_link=43, posterLinkFile=picture, organizers=[])
    if detail:
        data.update(distances=[], distinctDistances={}, sponsors=[], useful_links=[], payment_disabled=False)
    return data


class Catalogue(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass  # Keep headers and query strings out of logs.

    def do_POST(self):
        if self.path == '/dev/authentication/log-in':
            try:
                size = int(self.headers.get('Content-Length', '0'))
                if not 0 < size <= 1024:
                    return self.send_error(400)
                payload = json.loads(self.rfile.read(size))
            except ValueError:
                return self.send_error(400)
            login = payload.get("email") if isinstance(payload, dict) else None
            account = ACCOUNTS.get(login) if isinstance(login, str) else None
            if not account or payload.get("password") != "TestOnly73":
                return self.send_error(401)
            print("dev session-created", flush=True)
            response = dict(user=account, accessToken=session_token(account), refreshToken="fixture-only")
            return self.respond('application/json', json.dumps(response).encode())
        # Only the XCTest runner knows this single-use path. The app cannot change its server.
        if not args.offline or not self.server.resume_path or self.path != self.server.resume_path:
            return self.send_error(404)
        self.server.resume_path = None
        args.offline.unlink(missing_ok=True)
        self.send_response(204)
        self.end_headers()

    def do_GET(self):
        if self.path == '/_health':
            return self.respond('text/plain', b'SportSauce fixtures')
        env, _, route = urlsplit(self.path).path.strip('/').partition('/')
        route = route.strip('/')
        if env not in ('dev', 'prod'):
            return self.send_error(404)
        base = f'https://127.0.0.1:{self.server.server_port}/{env}/'
        print(env, route, flush=True)
        if args.offline and args.offline.exists():
            self.close_connection = True
            return
        if route == 'poster.jpg':
            return self.respond('image/jpeg', IMAGE)
        if route == 'authentication':
            data = next((user for user in ACCOUNTS.values()
                         if self.headers.get("Authorization") == "Bearer " + session_token(user)), None)
            if env != 'dev' or not data:
                return self.send_error(401)
        elif route == 'guest.json':
            guest = dict(GUEST['variants'][0], imageUrl=base + 'poster.jpg', panelTitle='Профиль ' + env)
            data = dict(GUEST, variants=[guest])
        elif route == 'start':
            data = dict(count=1, rows=[start(env, base, False)])
        elif route in ('start/42', 'start/fixture-' + env):
            data = start(env, base, True)
        elif route == 'start/42/info':
            data = dict(start_id=42, guide=[], program=[], faq=[], updates=[])
        elif route == 'start/42/refund-rules/effective':
            data = dict(source='start', start_id=42, start_date=DATE, rules=[])
        elif route in ('kind-of-sport', 'city', 'distance'):
            data = []
        else:
            data = dict(count=0, rows=[])
        self.respond('application/json', json.dumps(data, ensure_ascii=False).encode())

    def respond(self, mime, body):
        self.send_response(200)
        self.send_header('Content-Type', mime)
        self.send_header('Content-Length', str(len(body)))
        self.send_header('Cache-Control', 'no-store')
        self.end_headers()
        self.wfile.write(body)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('cert')
    parser.add_argument('key')
    parser.add_argument('--port', type=int, default=18743)
    parser.add_argument('--port-file', type=Path)
    parser.add_argument('--resume-key-file', type=Path)
    parser.add_argument('--offline', type=Path, help='Drop connections while this file exists')
    args = parser.parse_args()
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.load_cert_chain(args.cert, args.key)
    with ThreadingHTTPServer(('127.0.0.1', args.port), Catalogue) as server:
        server.socket = context.wrap_socket(server.socket, server_side=True)
        server.resume_path = None
        if args.resume_key_file:
            key = secrets.token_hex(16)
            server.resume_path = '/_resume/' + key
            args.resume_key_file.write_text(key)
        if args.port_file:
            args.port_file.write_text(str(server.server_port))
        server.serve_forever()
