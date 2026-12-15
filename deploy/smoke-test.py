#!/usr/bin/env python3
"""Rooktest op de server (fase 4 tot 6): wandelen, punten, rankings, weer, groepen, rate limiting
en monitoring, zonder account.

Draait op de VM zelf (python3 zit standaard in Ubuntu) en praat rechtstreeks met de services, zoals
de gateway dat doet: met een kop `X-Player-Id`. Er is dus geen account, wachtwoord of token nodig.
De test gebruikt een wegwerpspeler `rooktest-...` en ruimt alles op. Werkt met Docker Compose én
met k3s (volgens /opt/stepire/mode): in k3s via de ClusterIP-adressen van de services.

    python3 /opt/stepire/smoke-test.py            # of: python3 smoke-test.py [lon,lat]

Stappen:
  1. een echte straat in Balen ophalen bij de map-service
  2. een wandeling langs die straat bewaren bij de walk-service (die vraagt de weerbonus en laat
     ze scoren)
  3. controleren: status SCORED, punten > 0, straat veroverd, weerbonus ingevuld
  4. eigenaar en totalen opvragen bij de score-service, de kaart en het straatverhaal bij de
     map-service
  5. rankings van de straat, de deelgemeente en de gemeente (Redis)
  6. weer: elke weerbron apart (LibreWXR, OPERA, MET Norway, OpenWeatherMap) en de bonus van nu
  7. groepen: aanmaken, zoeken, aansluiten, verlaten, verwijderen (met een tweede wegwerpspeler)
  8. alles van de wegwerpspelers verwijderen en controleren dat het weg is
  9. via de gateway: interne en beveiligde paden zijn niet bereikbaar zonder token
 10. rate limiting: te veel verzoeken na elkaar op een open pad geven 429 TOO_MANY_REQUESTS
 11. monitoring (enkel k3s): Prometheus haalt elke service op, de weermetrics bestaan, Grafana
     antwoordt (of wacht nog op een wachtwoord)
"""

import json
import math
import subprocess
import sys
import time
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timedelta, timezone

COMPOSE = ["docker", "compose", "-f", "/opt/stepire/docker-compose.prod.yml"]
KUBECTL = ["k3s", "kubectl"]
PORTS = {"map-service": 8082, "walk-service": 8084, "score-service": 8085,
         "weather-service": 8086, "group-service": 8087}
PUBLIC = "https://152-70-59-254.sslip.io"
CENTER = (5.1700, 51.1680)  # lon, lat: centrum van Balen
STEP_METERS = 4.0  # één GPS-punt om de 4 m
SECONDS_PER_POINT = 2  # 4 m per 2 s = 7,2 km/u: stapsnelheid
failures = []


def mode():
    """compose of k3s, zoals switch-to-k3s.sh het in /opt/stepire/mode zette."""
    try:
        with open("/opt/stepire/mode", encoding="utf-8") as file:
            return file.read().strip() or "compose"
    except OSError:
        return "compose"


def check(ok, text):
    """Toont één controle als OK of FOUT en onthoudt de fouten."""
    print(("  OK    " if ok else "  FOUT  ") + text)
    if not ok:
        failures.append(text)


def cluster_ip(service, namespace="stepire"):
    """Het ClusterIP-adres van een Kubernetes-service (bereikbaar vanaf de VM zelf)."""
    return subprocess.run(
        KUBECTL + ["-n", namespace, "get", "svc", service, "-o", "jsonpath={.spec.clusterIP}"],
        capture_output=True, text=True, check=True,
    ).stdout.strip()


def base_url(service):
    """Het interne adres van een service: ClusterIP in k3s, IP van de container in Docker."""
    if mode() == "k3s":
        return f"http://{cluster_ip(service)}:{PORTS[service]}"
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
    print(f"   status {walk['status']}, {walk['distanceMeters']} m, {walk['points']} punten, "
          f"weerbonus {walk.get('weatherBonus')}")
    check(walk.get("weatherBonus") in ("NONE", "RAIN", "FROST"), "weerbonus is ingevuld")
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
    story_url = f"{urls['map-service']}/api/map/streets/{street['streetId']}/story"
    status, story = call("GET", story_url, player=player)
    check(status == 200 and story["status"] in ("UNLOCKED", "NONE"),
          f"straatverhaal na de wandeling: {story and story['status']} ({status})")

    rankings(urls, street, player)
    weather(urls, lon, lat)
    groups(urls, player)

    print("8. Opruimen")
    for url in (f"{urls['walk-service']}/api/internal/players/{player}/walks",
                f"{urls['score-service']}/api/internal/players/{player}/scores",
                f"{urls['group-service']}/api/internal/players/{player}/groups",
                f"{urls['group-service']}/api/internal/players/{player}-b/groups"):
        status, _ = call("DELETE", url)
        check(status == 204, f"verwijderd ({status}) {url.split('/api/')[1]}")
    status, totals = call("GET", totals_url)
    check(totals and totals["empireMeters"] == 0 and totals["points"] == 0,
          f"totalen zijn terug 0 ({totals})")
    status, owners = call("POST", owners_url, {"streetIds": [street["streetId"]]})
    check(not any(o["playerId"] == player for o in owners or []), "de straat is weer vrij")
    status, walks = call("GET", f"{urls['walk-service']}/api/walks", player=player)
    check(walks == [], "geen wandelingen meer")

    status, ranking = call("GET", f"{urls['score-service']}/api/rankings/street/"
                                  f"{street['streetId']}", player=player)
    check(not any(e["isMe"] for e in ranking or []), "de speler staat niet meer in de ranking")

    print("9. Gateway")
    for path in ("/api/internal/owners", "/walks", "/rankings/municipality/balen",
                 "/weather/bonus?lat=51.17&lon=5.17", "/groups"):
        status, _ = call("GET", PUBLIC + path)
        check(status == 401, f"{path} zonder token geeft 401 ({status})")
    status, _ = call("GET", PUBLIC + "/actuator/prometheus")
    check(status != 200, f"/actuator/prometheus is niet publiek ({status})")

    rate_limit()
    if mode() == "k3s":
        monitoring()



def rankings(urls, street, player):
    """Stap 5: de rankings van de straat, haar deelgemeente en haar gemeente."""
    print("5. Rankings")
    base = f"{urls['score-service']}/api/rankings"
    status, ranking = call("GET", f"{base}/street/{street['streetId']}", player=player)
    me = [e for e in ranking or [] if e["isMe"]]
    check(status == 200 and me and me[0]["title"] == "Eigenaar",
          f"straat: speler is Eigenaar ({status}, {me[:1]})")
    for level, area in (("district", street.get("districtId")),
                        ("municipality", street.get("municipalityId"))):
        status, ranking = call("GET", f"{base}/{level}/{area}?type=points",
                               player=player)
        me = [e for e in ranking or [] if e["isMe"]]
        check(status == 200 and len(me) == 1 and me[0]["empireMeters"] > 0,
              f"{level} {area}: speler staat erin ({me[:1]})")
    status, _ = call("GET", f"{base}/provincie/antwerpen", player=player)
    check(status == 400, f"onbekend niveau geeft 400 ({status})")


def weather(urls, lon, lat):
    """Stap 6: elke weerbron apart, en de weerbonus van nu."""
    print("6. Weer")
    base = urls["weather-service"]
    status, sources = call("GET", f"{base}/api/internal/weather/sources?lat={lat}&lon={lon}")
    for source in sources or []:
        print(f"   {source['source']}: {source['status']} - {source['detail']}")
        if source["source"] != "OpenWeatherMap":
            check(source["status"] == "OK", f"{source['source']} antwoordt")
    status, bonus = call("GET", f"{base}/api/weather/bonus?lat={lat}&lon={lon}")
    check(status == 200 and bonus["source"] != "geen bron", f"weerbonus van nu: {bonus}")


def groups(urls, player):
    """Stap 7: een groep aanmaken, zoeken, aansluiten, verlaten en verwijderen."""
    print("7. Groepen")
    base, other = f"{urls['group-service']}/api/groups", f"{player}-b"
    name = f"Rooktest {player[-8:]}"
    status, group = call("POST", base, {"name": name, "description": "rooktest"}, player)
    check(status == 201 and group and group["isOwner"], f"groep aangemaakt ({status})")
    if not group:
        return
    gid = group["groupId"]
    status, found = call("GET", f"{base}?q={player[-8:]}", player=other)
    check(status == 200 and [g["groupId"] for g in found or []] == [gid], "zoeken vindt de groep")
    status, joined = call("POST", f"{base}/{gid}/join", player=other)
    check(status == 200 and joined["memberCount"] == 2, f"aansluiten ({status})")
    status, mine = call("GET", f"{base}?mine=true", player=other)
    check(status == 200 and any(g["groupId"] == gid for g in mine or []), "mijn groepen")
    status, _ = call("DELETE", f"{base}/{gid}/members/me", player=other)
    check(status == 204, f"verlaten ({status})")
    status, _ = call("DELETE", f"{base}/{gid}", player=other)
    check(status == 403, f"een ander mag niet verwijderen ({status})")
    status, _ = call("DELETE", f"{base}/{gid}", player=player)
    check(status == 204, f"eigenaar verwijdert de groep ({status})")
    status, _ = call("GET", f"{base}/{gid}", player=player)
    check(status == 404, f"de groep is weg ({status})")



def rate_limit():
    """Stap 10: 15 verzoeken snel na elkaar op een open pad; de gateway laat er hoogstens 10 door."""
    print("10. Rate limiting")
    statuses, body = [], None
    for _ in range(15):
        request = urllib.request.Request(PUBLIC + "/auth/status")
        try:
            with urllib.request.urlopen(request, timeout=10) as response:
                statuses.append(response.status)
        except urllib.error.HTTPError as error:
            statuses.append(error.code)
            if error.code == 429:
                body = json.loads(error.read() or b"{}")
    print(f"   statussen: {statuses}")
    check(statuses[0] == 200, "het eerste verzoek mag door")
    check(429 in statuses, "na te veel verzoeken volgt 429")
    check(body is not None and body.get("code") == "TOO_MANY_REQUESTS",
          f"429 in de vaste foutvorm ({body})")


def monitoring():
    """Stap 11: Prometheus haalt alle services op; weermetrics; Grafana."""
    print("11. Monitoring")
    prometheus = f"http://{cluster_ip('prometheus', 'monitoring')}:9090"
    status, targets = call("GET", f"{prometheus}/api/v1/targets")
    active = (targets or {}).get("data", {}).get("activeTargets", [])
    for target in active:
        name = target["labels"].get("service")
        check(target["health"] == "up", f"Prometheus haalt {name} op ({target['health']})")
    check(len([t for t in active if t["labels"].get("job") == "stepire"]) == 7,
          "Prometheus kent de 7 services")
    # De teller ontstaat pas bij het eerste weerantwoord (de wandeling van stap 2); Prometheus
    # haalt hem bij de volgende scrape op. Daarom tot 60 s wachten.
    status, series = 0, []
    for _ in range(7):
        status, result = call("GET", f"{prometheus}/api/v1/query?query=stepire_weather_answers_total")
        series = (result or {}).get("data", {}).get("result", [])
        if status == 200 and series:
            break
        time.sleep(10)
    check(status == 200 and series, f"weermetrics bestaan ({len(series)} reeksen)")
    status, _ = call("GET", f"http://{cluster_ip('grafana', 'monitoring')}:3000/api/health")
    if status == 200:
        check(True, "Grafana antwoordt")
        status, _ = call("GET", PUBLIC + "/grafana/api/dashboards/uid/stepire-overzicht")
        check(status == 401, f"Grafana via het internet vraagt een login ({status})")
    else:
        print("   OVERGESLAGEN Grafana: nog geen wachtwoord (sudo bash k8s/grafana-password.sh)")

if __name__ == "__main__":
    main()
    print("\nGESLAAGD" if not failures else f"\n{len(failures)} FOUT(EN)")
    sys.exit(1 if failures else 0)
