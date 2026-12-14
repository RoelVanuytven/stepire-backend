#!/usr/bin/env python3
"""Rooktest van fase 4 op de server: wandelen, punten en eigenaars, zonder account.

Draait op de VM zelf (python3 zit standaard in Ubuntu) en praat rechtstreeks met de services in
het Docker-netwerk, zoals de gateway dat doet: met een kop `X-Player-Id`. Er is dus geen account,
wachtwoord of token nodig. De test gebruikt een wegwerpspeler `rooktest-...` en ruimt alles op.

    python3 /opt/stepire/smoke-test.py            # of: python3 smoke-test.py [lon,lat]

Stappen:
  1. een echte straat in Balen ophalen bij de map-service
  2. een wandeling langs die straat bewaren bij de walk-service (die laat ze scoren)
  3. controleren: status SCORED, punten > 0, straat veroverd
  4. eigenaar en totalen opvragen bij de score-service, en de kaart bij de map-service
  5. alles van de wegwerpspeler verwijderen en controleren dat het weg is
  6. via de gateway: interne paden zijn niet bereikbaar van buitenaf
"""

import json
import math
import subprocess
import sys
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timedelta, timezone

COMPOSE = ["docker", "compose", "-f", "/opt/stepire/docker-compose.prod.yml"]
PORTS = {"map-service": 8082, "walk-service": 8084, "score-service": 8085}
PUBLIC = "https://152-70-59-254.sslip.io"
CENTER = (5.1700, 51.1680)  # lon, lat: centrum van Balen
STEP_METERS = 4.0  # één GPS-punt om de 4 m
SECONDS_PER_POINT = 2  # 4 m per 2 s = 7,2 km/u: stapsnelheid
failures = []


def check(ok, text):
    """Toont één controle als OK of FOUT en onthoudt de fouten."""
    print(("  OK    " if ok else "  FOUT  ") + text)
    if not ok:
        failures.append(text)


def base_url(service):
    """Het interne adres van een service: het IP van de container in het Docker-netwerk."""
    container = subprocess.run(
        COMPOSE + ["ps", "-q", service], capture_output=True, text=True, check=True
    ).stdout.strip()
    ip = subprocess.run(
        ["docker", "inspect", "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}",
         container],
        capture_output=True, text=True, check=True,
    ).stdout.strip()
    return f"http://{ip}:{PORTS[service]}"


def call(method, url, body=None, player=None):
    """Eén HTTP-aanroep. Geeft (status, json of None) terug."""
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(url, data=data, method=method)
    request.add_header("Content-Type", "application/json")
    if player:
        request.add_header("X-Player-Id", player)
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        return error.code, None


def meters(a, b):
    """Afstand in meter tussen twee [lon, lat]-punten (haversine)."""
    lat1, lat2 = math.radians(a[1]), math.radians(b[1])
    d_lat, d_lon = lat2 - lat1, math.radians(b[0] - a[0])
    h = math.sin(d_lat / 2) ** 2 + math.cos(lat1) * math.cos(lat2) * math.sin(d_lon / 2) ** 2
    return 2 * 6_371_000 * math.asin(math.sqrt(h))


def walk_along(line):
    """GPS-punten om de STEP_METERS langs een lijn, met tijden op stapsnelheid."""
    points, start = [], datetime.now(timezone.utc) - timedelta(hours=1)
    for a, b in zip(line, line[1:]):
        steps = max(1, int(meters(a, b) // STEP_METERS))
        for i in range(steps):
            f = i / steps
            points.append([a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f])
    points.append(line[-1])
    return [
        {"lon": p[0], "lat": p[1], "accuracyMeters": 5,
         "time": (start + timedelta(seconds=i * SECONDS_PER_POINT)).strftime("%Y-%m-%dT%H:%M:%SZ")}
        for i, p in enumerate(points)
    ]


def main():
    lon, lat = map(float, sys.argv[1].split(",")) if len(sys.argv) > 1 else CENTER
    bbox = f"{lon - 0.006},{lat - 0.004},{lon + 0.006},{lat + 0.004}"
    player = f"rooktest-{uuid.uuid4().hex[:8]}"
    urls = {service: base_url(service) for service in PORTS}
    print(f"Wegwerpspeler: {player}")

    print("1. Straat ophalen")
    status, streets = call("GET", f"{urls['map-service']}/api/internal/streets?bbox={bbox}")
    check(status == 200 and streets, f"map-service geeft straten ({status}, {len(streets or [])})")
    if not streets:
        return
    street = max(
        (s for s in streets if 80 <= s["lengthMeters"] <= 400 and len(s["lines"]) == 1),
        key=lambda s: s["lengthMeters"], default=streets[0],
    )
    print(f"   gekozen: {street['name']} ({street['lengthMeters']} m, {street['streetId']})")

    print("2. Wandeling bewaren")
    points = walk_along(street["lines"][0])
    body = {"name": "Rooktest", "startedAt": points[0]["time"], "endedAt": points[-1]["time"],
            "points": points}
    status, walk = call("POST", f"{urls['walk-service']}/api/walks", body, player)
    check(status == 201 and walk, f"walk-service bewaart de wandeling ({status})")
    if not walk:
        return

    print("3. Resultaat")
    print(f"   status {walk['status']}, {walk['distanceMeters']} m, {walk['points']} punten")
    check(walk["status"] == "SCORED", "status is SCORED (de score-service antwoordt)")
    check(walk["points"] > 0, "de wandeling levert punten op")
    mine = [s for s in walk["streets"] if s["streetId"] == street["streetId"]]
    check(bool(mine) and mine[0]["conquered"], f"{street['name']} is veroverd")
    status, walks = call("GET", f"{urls['walk-service']}/api/walks?sort=points", player=player)
    check(status == 200 and len(walks or []) == 1, "de lijst bevat de wandeling")

    print("4. Eigenaar, totalen en kaart")
    owners_url = f"{urls['score-service']}/api/internal/owners"
    status, owners = call("POST", owners_url, {"streetIds": [street["streetId"]]})
    check(status == 200 and owners and owners[0]["playerId"] == player, "eigenaar is de speler")
    totals_url = f"{urls['score-service']}/api/internal/players/{player}/totals"
    status, totals = call("GET", totals_url)
    check(status == 200 and totals["points"] == walk["points"], f"totalen kloppen ({totals})")
    status, shown = call("GET", f"{urls['map-service']}/api/map/streets?bbox={bbox}")
    check(status == 200 and any(s["streetId"] == street["streetId"] for s in shown or []),
          "de kaart (met eigenaars) antwoordt")

    print("5. Opruimen")
    for url in (f"{urls['walk-service']}/api/internal/players/{player}/walks",
                f"{urls['score-service']}/api/internal/players/{player}/scores"):
        status, _ = call("DELETE", url)
        check(status == 204, f"verwijderd ({status}) {url.split('/api/')[1]}")
    status, totals = call("GET", totals_url)
    check(totals == {"empireMeters": 0, "points": 0}, "totalen zijn terug 0")
    status, owners = call("POST", owners_url, {"streetIds": [street["streetId"]]})
    check(not any(o["playerId"] == player for o in owners or []), "de straat is weer vrij")
    status, walks = call("GET", f"{urls['walk-service']}/api/walks", player=player)
    check(walks == [], "geen wandelingen meer")

    print("6. Gateway")
    for path in ("/api/internal/owners", "/walks"):
        status, _ = call("GET", PUBLIC + path)
        check(status == 401, f"{path} zonder token geeft 401 ({status})")


if __name__ == "__main__":
    main()
    print("\nGESLAAGD" if not failures else f"\n{len(failures)} FOUT(EN)")
    sys.exit(1 if failures else 0)
