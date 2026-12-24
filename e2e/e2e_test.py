#!/usr/bin/env python3
"""End-to-end test van de hele backend, enkel via de API-gateway.

Draait tegen de volledige stack uit docker-compose.yml (7 services, MySQL, MongoDB, Redis):
twee nieuwe spelers registreren, inloggen, profiel, wandeling met CRUD, rankings, meldingen,
groep met CRUD, aansluiten, groepswandeling, rate limiting en tot slot beide accounts wissen.

Gebruik:  python3 e2e/e2e_test.py [basis-adres]     (standaard http://localhost:8083)
Enkel de standaardbibliotheek van Python 3; geen account of wachtwoord nodig (zelf aangemaakt).
Exitcode 0 = alles OK, 1 = minstens één stap mislukt.
"""

import json
import random
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8083").rstrip("/")
FAILURES = []


def call(method, path, token=None, body=None):
    """Doet één verzoek en geeft (status, json-of-None) terug."""
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(BASE + path, data=data, method=method)
    request.add_header("Content-Type", "application/json")
    if token:
        request.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        raw = error.read()
        try:
            return error.code, json.loads(raw) if raw else None
        except ValueError:
            return error.code, None


def check(label, condition, detail=""):
    """Schrijft OK of FOUT en onthoudt de fouten."""
    print(("OK    " if condition else "FOUT  ") + label + ("" if condition else f"  ({detail})"))
    if not condition:
        FAILURES.append(label)
    return condition


def wait_for_gateway(seconds=240):
    """Wacht tot de gateway en de auth-service antwoorden."""
    deadline = time.time() + seconds
    while time.time() < deadline:
        try:
            status, _ = call("GET", "/auth/status")
            if status == 200:
                return True
        except OSError:
            pass
        time.sleep(3)
    return False


def new_player(tag):
    """Registreert een nieuwe speler en logt in. Geeft (token, email) terug."""
    number = random.randint(1000, 9999)
    email = f"e2e-{tag}-{number}@example.com"
    password = "wandelen-e2e-123"
    status, body = call(
        "POST",
        "/auth/register",
        body={
            "playerName": f"E2e{tag}{number}",
            "email": email,
            "password": password,
            "isThirteenOrOlder": True,
        },
    )
    check(f"registreren speler {tag} (201)", status == 201, status)
    status, body = call("POST", "/auth/login", body={"email": email, "password": password})
    check(f"inloggen speler {tag} (200 + token)", status == 200 and body and body.get("token"), status)
    return body["token"] if body else None


def walk_body():
    """Een korte wandeling van 5 GPS-punten in Balen (zonder ingeladen straten = 0 punten)."""
    start = datetime.now(timezone.utc) - timedelta(minutes=10)
    points = []
    for i in range(5):
        points.append(
            {
                "lat": 51.1700 + i * 0.0002,
                "lon": 5.1700,
                "time": (start + timedelta(seconds=20 * i)).isoformat().replace("+00:00", "Z"),
                "accuracyMeters": 5.0,
            }
        )
    return {
        "name": "E2E-wandeling",
        "startedAt": points[0]["time"],
        "endedAt": points[-1]["time"],
        "points": points,
    }


def test_profile(token):
    status, body = call("GET", "/players/me")
    check("profiel zonder token = 401 in de vaste vorm", status == 401 and body and body.get("code"), status)
    status, body = call("GET", "/players/me", token)
    check("profiel met token (200, 0 punten)", status == 200 and body["points"] == 0, status)
    status, body = call("PUT", "/players/me", token, {"color": "#8FA58C"})
    check("profiel aanpassen (kleur)", status == 200 and body["color"] == "#8FA58C", status)
    status, body = call("GET", "/map/municipalities", token)
    check("gemeenten opvragen (200, lijst)", status == 200 and isinstance(body, list), status)


def test_walks(token):
    sent = walk_body()
    status, walk = call("POST", "/walks", token, sent)
    if not check("wandeling bewaren (201)", status == 201 and walk and walk.get("walkId"), status):
        return
    walk_id = walk["walkId"]
    # Sinds 0.20.0: dezelfde wandeling opnieuw sturen geeft de bewaarde terug, geen tweede.
    status, again = call("POST", "/walks", token, sent)
    check("zelfde wandeling opnieuw = dezelfde (geen dubbele)", status == 201 and again and again.get("walkId") == walk_id, status)
    check("wandeling heeft een status", walk["status"] in ("SCORED", "PENDING"), walk.get("status"))
    status, body = call("GET", "/walks?q=E2E&sort=date", token)
    check("wandeling gevonden met zoeken", status == 200 and any(w["walkId"] == walk_id for w in body), status)
    status, body = call("PUT", f"/walks/{walk_id}", token, {"name": "E2E aangepast", "note": "test"})
    check("wandeling aanpassen", status == 200 and body["name"] == "E2E aangepast", status)
    status, body = call("GET", f"/walks/{walk_id}", token)
    check("wandeling met spoor", status == 200 and body.get("track"), status)
    status, _ = call("DELETE", f"/walks/{walk_id}", token)
    check("wandeling verwijderen (204)", status == 204, status)
    status, _ = call("GET", f"/walks/{walk_id}", token)
    check("verwijderde wandeling = 404", status == 404, status)


def test_score_and_weather(token):
    status, body = call("GET", "/rankings/municipality/balen?type=points", token)
    check("ranking van een gemeente (200, lijst)", status == 200 and isinstance(body, list), status)
    status, _ = call("GET", "/rankings/land/balen", token)
    check("ongeldige ranking = 400", status == 400, status)
    status, body = call("GET", "/notifications", token)
    check("meldingen (200)", status == 200 and body is not None, status)
    status, _ = call("POST", "/notifications/read", token)
    check("meldingen gelezen (204)", status == 204, status)
    status, body = call("GET", "/weather/bonus?lat=51.17&lon=5.17", token)
    check("weerbonus van nu (200)", status == 200 and body and body.get("bonus"), status)


def test_groups(token_a, token_b):
    name = f"E2E groep {random.randint(1000, 9999)}"
    status, group = call("POST", "/groups", token_a, {"name": name, "description": "e2e"})
    if not check("groep aanmaken (201)", status == 201 and group and group.get("groupId"), status):
        return
    group_id = group["groupId"]
    status, body = call("GET", "/groups?q=E2E", token_a)
    check("groep gevonden met zoeken", status == 200 and any(g["groupId"] == group_id for g in body), status)
    status, body = call("PUT", f"/groups/{group_id}", token_a, {"name": name + " b"})
    check("groep aanpassen (eigenaar)", status == 200 and body["name"].endswith(" b"), status)
    status, _ = call("PUT", f"/groups/{group_id}", token_b, {"name": name + " c"})
    check("groep aanpassen door een ander = 403", status == 403, status)
    status, _ = call("POST", f"/groups/{group_id}/join", token_b)
    check("aansluiten bij een groep (200)", status == 200, status)

    status, group_walk = call("POST", f"/groups/{group_id}/walks", token_a)
    if check("groepswandeling starten (201, code)", status == 201 and group_walk and group_walk.get("code"), status):
        walk_id = group_walk["groupWalkId"]
        status, _ = call("POST", "/group-walks/join", token_b, {"code": group_walk["code"]})
        check("Ik wandel mee met de code (200)", status == 200, status)
        status, body = call("GET", f"/group-walks/{walk_id}", token_a)
        check("groepswandeling met 2 deelnemers", status == 200 and len(body["participants"]) == 2, status)
        status, _ = call("POST", f"/group-walks/{walk_id}/end", token_a)
        check("groepswandeling afsluiten (204)", status == 204, status)
    status, body = call("GET", "/groups/rankings?type=month", token_a)
    check("ranking van de verenigingen (200)", status == 200 and isinstance(body, list), status)

    status, _ = call("DELETE", f"/groups/{group_id}/members/me", token_b)
    check("groep verlaten (204)", status == 204, status)
    status, _ = call("DELETE", f"/groups/{group_id}", token_a)
    check("groep verwijderen (204)", status == 204, status)


def test_rate_limit():
    statuses = [call("GET", "/auth/status") for _ in range(25)]
    limited = [body for status, body in statuses if status == 429]
    check(
        "rate limiting: snel na elkaar = 429 TOO_MANY_REQUESTS",
        limited and limited[0] and limited[0].get("code") == "TOO_MANY_REQUESTS",
        [s for s, _ in statuses],
    )


def main():
    print(f"E2E-test tegen {BASE}")
    if not check("gateway en auth-service antwoorden", wait_for_gateway()):
        return 1
    token_a = new_player("a")
    token_b = new_player("b")
    if not token_a or not token_b:
        return 1
    test_profile(token_a)
    test_walks(token_a)
    test_score_and_weather(token_a)
    test_groups(token_a, token_b)
    for token, tag in ((token_a, "a"), (token_b, "b")):
        status, _ = call("DELETE", "/players/me", token)
        check(f"account {tag} verwijderen (204)", status == 204, status)
    status, _ = call("GET", "/players/me", token_a)
    check("profiel na verwijderen is weg", status != 200, status)
    test_rate_limit()
    print(f"\n{'GESLAAGD' if not FAILURES else 'MISLUKT: ' + ', '.join(FAILURES)}")
    return 0 if not FAILURES else 1


if __name__ == "__main__":
    sys.exit(main())
