#!/usr/bin/env python3
"""Demodata voor de uitlegvideo en de demo: wandelingen, nep-spelers en groepen rond één straat.

Draait op de VM zelf, net als de rooktest, en praat rechtstreeks met de services in het
Docker-netwerk met een kop `X-Player-Id`. Er is geen token of wachtwoord van een echte speler
nodig: de speler wordt opgezocht via zijn e-mailadres. Het e-mailadres en de straat staan niet
in dit bestand; je geeft ze mee bij het starten.

    sudo python3 demo-data.py --email jij@example.com --street Middenstraat
    sudo python3 demo-data.py --email jij@example.com --street Middenstraat --remove

Wat het doet:
  1. de speler opzoeken (MySQL `stepire_auth`) en de straat zoeken in de gemeente (map-service)
  2. vier nep-spelers maken (`demo-...@example.com`, willekeurig wachtwoord dat nergens bewaard
     wordt, eigen kleur)
  3. wandelingen langs echte straten binnen ±800 m van die straat, met de gewone regels:
     5 voor de speler (verschillende dagen, met naam en notitie), enkele per nep-speler
  4. in de voorbije 22 uur een moment met regen zoeken (radar); daar komt één wandeling
  5. drie groepen van de nep-spelers; de speler is lid van één ervan
  6. één vrije straat vlak naast de gekozen straat blijft over voor een echte wandeling

`--remove` verwijdert de nep-spelers met al hun wandelingen, punten en groepen (zoals
"Account verwijderen" in de app) en de demowandelingen van de speler. Punten van verwijderde
wandelingen blijven staan, zoals in de app.
"""

import argparse
import json
import math
import re
import secrets
import subprocess
import sys
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone
from zoneinfo import ZoneInfo

COMPOSE = ["docker", "compose", "-f", "/opt/stepire/docker-compose.prod.yml"]
KUBECTL = ["k3s", "kubectl", "-n", "stepire"]
PORTS = {"auth-service": 8081, "map-service": 8082, "walk-service": 8084, "score-service": 8085,
         "weather-service": 8086, "group-service": 8087}
BRUSSELS = ZoneInfo("Europe/Brussels")
STEP_METERS = 4.0  # één GPS-punt om de 4 m
SECONDS_PER_POINT = 3  # 4 m per 3 s = 4,8 km/u: rustig wandelen
RIVALS = [("Fien", "#D9A441"), ("JensWandelt", "#3E7C74"), ("Mieke_W", "#8A6A88"),
          ("Tuur", "#5B6C9E")]
GROUPS = [
    ("Fien", "Wandelclub De Wezelaars", "Elke zondag om 10 uur wandelen we samen.", ["Tuur",
                                                                                    "Mieke_W"]),
    ("JensWandelt", "Joggers van Balen", "Lopen en wandelen langs de Nete. Iedereen welkom.",
     ["ME", "Fien"]),
    ("Mieke_W", "Gezinswandelingen Balen", "Korte tochten met kinderen en kinderwagen.", []),
]
# (dagen geleden, uur, minuut, naam, notitie, straten uit de buurt; "H" = de gekozen straat)
MY_WALKS = [
    (5, 9, 20, "Ochtendronde", "Rustig begin van de dag.", ["H", 0, 1]),
    (4, 18, 40, "Na het werk", "", [2, 3]),
    (3, 14, 5, "Met de hond", "De hond wou niet naar huis.", [4, 5]),
    (2, 10, 30, "Zondagwandeling", "Samen met de buren.", ["H", 6]),
]
WEATHER_WALK = ("Wandeling in de regen", "Natte voeten, maar extra punten.", [7, 8])
# nep-speler: lijst van (dagen geleden, uur, straten)
RIVAL_WALKS = {
    "Fien": [(4, 10, [9, 10, 11]), (2, 16, [12])],
    "JensWandelt": [(3, 7, [2, 13]), (1, 7, [2, 14])],  # pakt straat 2 af van de speler
    "Mieke_W": [(5, 15, [15, 16]), (2, 11, [17])],
    "Tuur": [(1, 19, ["H", 18, 19])],  # tweede op de gekozen straat
}


def on_k3s():
    """Draait de server op k3s (sinds fase 6) in plaats van Docker Compose?"""
    try:
        with open("/opt/stepire/mode", encoding="utf-8") as file:
            return file.read().strip() == "k3s"
    except OSError:
        return False


def base_url(service):
    """Het interne adres van een service: ClusterIP in k3s, IP van de container in Docker."""
    if on_k3s():
        ip = subprocess.run(KUBECTL + ["get", "svc", service, "-o", "jsonpath={.spec.clusterIP}"],
                            capture_output=True, text=True, check=True).stdout.strip()
        return f"http://{ip}:{PORTS[service]}"
    container = subprocess.run(COMPOSE + ["ps", "-q", service], capture_output=True, text=True,
                               check=True).stdout.strip()
    ip = subprocess.run(
        ["docker", "inspect", "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}",
         container], capture_output=True, text=True, check=True).stdout.strip()
    return f"http://{ip}:{PORTS[service]}"


def call(method, url, body=None, player=None):
    """Eén HTTP-aanroep. Geeft (status, json of None) terug."""
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(url, data=data, method=method)
    request.add_header("Content-Type", "application/json")
    if player:
        request.add_header("X-Player-Id", player)
    try:
        with urllib.request.urlopen(request, timeout=90) as response:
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


def sql(query):
    """Eén query op `stepire_auth`; geeft de rijen als lijsten van tekst."""
    runner = KUBECTL + ["exec", "-i", "mysql-0", "--"] if on_k3s() else \
        COMPOSE + ["exec", "-T", "mysql-auth"]
    out = subprocess.run(
        runner + ["sh", "-c", 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -N -B stepire_auth 2>/dev/null'],
        input=query, capture_output=True, text=True, check=True).stdout
    return [line.split("\t") for line in out.splitlines() if line]


def player_by_email(email):
    """(player_id, naam, kleur) of None."""
    rows = sql(f"SELECT player_id, player_name, color FROM player WHERE email = '{email}';")
    return rows[0] if rows else None


def streets_in(urls, lon1, lat1, lon2, lat2):
    """Alle straten in een vak (map-service, intern)."""
    status, streets = call("GET", f"{urls['map-service']}/api/internal/streets?bbox="
                                  f"{lon1:.5f},{lat1:.5f},{lon2:.5f},{lat2:.5f}")
    if status != 200:
        sys.exit(f"map-service antwoordt niet ({status})")
    return streets or []


def find_street(urls, municipality, name):
    """De straat met die naam in de gemeente (eerste deelgemeente bij twijfel)."""
    status, cities = call("GET", f"{urls['map-service']}/api/map/municipalities")
    city = next((c for c in cities or [] if c["municipalityId"] == municipality), None)
    if not city:
        sys.exit(f"gemeente {municipality} niet gevonden")
    lon, lat = city["center"]
    found = {}
    for dx in (-0.09, -0.03, 0.03):
        for dy in (-0.06, -0.02, 0.02):
            for s in streets_in(urls, lon + dx, lat + dy, lon + dx + 0.06, lat + dy + 0.04):
                if s["municipalityId"] == municipality and s["name"].lower() == name.lower():
                    found[s["streetId"]] = s
    if not found:
        sys.exit(f"{name} niet gevonden in {municipality}")
    for street_id in sorted(found):
        print(f"   gevonden: {street_id} ({found[street_id]['lengthMeters']} m)")
    return found[sorted(found)[0]]


def owners(urls, street_ids):
    """streetId -> eigenaar (of afwezig als de straat vrij is)."""
    status, rows = call("POST", f"{urls['score-service']}/api/internal/owners",
                        {"streetIds": street_ids})
    return {r["streetId"]: r for r in rows or [] if r.get("playerId")}


def route(streets, start):
    """Eén lijn langs de straten: telkens de langste lijn, vanaf het dichtste uiteinde."""
    path, here = [start], start
    for street in streets:
        line = max(street["lines"], key=lambda ln: sum(meters(a, b) for a, b in zip(ln, ln[1:])))
        if meters(here, line[-1]) < meters(here, line[0]):
            line = list(reversed(line))
        path += line
        here = line[-1]
    return path


def gps_points(path, start_time):
    """GPS-punten om de STEP_METERS langs het pad, op wandeltempo."""
    points = []
    for a, b in zip(path, path[1:]):
        steps = max(1, int(meters(a, b) // STEP_METERS))
        points += [[a[0] + (b[0] - a[0]) * i / steps, a[1] + (b[1] - a[1]) * i / steps]
                   for i in range(steps)]
    points.append(path[-1])
    return [{"lon": round(p[0], 7), "lat": round(p[1], 7), "accuracyMeters": 5,
             "time": (start_time + timedelta(seconds=i * SECONDS_PER_POINT))
             .strftime("%Y-%m-%dT%H:%M:%SZ")} for i, p in enumerate(points)]


def local_time(days_ago, hour, minute=0):
    """Een tijdstip in Brussel, `days_ago` dagen geleden, als UTC."""
    day = datetime.now(BRUSSELS).date() - timedelta(days=days_ago)
    return datetime(day.year, day.month, day.day, hour, minute, tzinfo=BRUSSELS) \
        .astimezone(timezone.utc)


def save_walk(urls, player, points, name=None, note=None):
    """Bewaart één wandeling (en de notitie); geeft het antwoord terug."""
    body = {"startedAt": points[0]["time"], "endedAt": points[-1]["time"], "points": points}
    if name:
        body["name"] = name
    status, walk = call("POST", f"{urls['walk-service']}/api/walks", body, player)
    if status != 201:
        print(f"   FOUT bij bewaren ({status})")
        return None
    if note:
        call("PUT", f"{urls['walk-service']}/api/walks/{walk['walkId']}",
             {"name": walk["name"], "note": note}, player)
    print(f"   {walk['name']}: {walk['status']}, {walk['distanceMeters']} m, "
          f"{walk['points']} punten, weer {walk.get('weatherBonus')}")
    return walk


def rainy_moment(urls, path):
    """Zoekt in de voorbije 22 uur een eindtijd waarop de radar regen zag langs dit pad."""
    points = gps_points(path, datetime.now(timezone.utc))
    duration = timedelta(seconds=SECONDS_PER_POINT * (len(points) - 1))
    middle = [points[len(points) // 2]["lon"], points[len(points) // 2]["lat"]]
    now = datetime.now(timezone.utc).replace(second=0, microsecond=0)
    for hours in range(1, 23):
        end = now - timedelta(hours=hours)
        status, bonus = call("POST", f"{urls['weather-service']}/api/internal/weather/walk-bonus",
                             {"lat": middle[1], "lon": middle[0],
                              "startedAt": (end - duration).strftime("%Y-%m-%dT%H:%M:%SZ"),
                              "endedAt": end.strftime("%Y-%m-%dT%H:%M:%SZ")})
        if status == 200 and bonus and bonus.get("bonus") in ("RAIN", "FROST"):
            print(f"   {bonus['bonus']} om {end.astimezone(BRUSSELS):%d/%m %H:%M} "
                  f"({bonus.get('source')})")
            return end - duration
    print("   geen regen of vrieskou gevonden in de voorbije 22 uur")
    return None


def make_rival(urls, name, color):
    """Maakt een nep-speler (of vindt hem terug); geeft (id, nieuw?) terug."""
    email = f"demo-{name.lower()}@example.com"
    status, answer = call("POST", f"{urls['auth-service']}/api/auth/register",
                          {"playerName": name, "email": email,
                           "password": secrets.token_urlsafe(24), "isThirteenOrOlder": True})
    if status == 201:
        player = answer["player"]["playerId"]
        call("PUT", f"{urls['auth-service']}/api/players/me",
             {"playerName": name, "color": color}, player)
        return player, True
    row = player_by_email(email)
    if not row:
        sys.exit(f"nep-speler {name} niet aangemaakt ({status})")
    return row[0], False


def remove(urls, me):
    """Verwijdert de nep-spelers (alles) en de demowandelingen van de speler."""
    for name, _ in RIVALS:
        row = player_by_email(f"demo-{name.lower()}@example.com")
        if row:
            status, _ = call("DELETE", f"{urls['auth-service']}/api/players/me", player=row[0])
            print(f"   {name}: {'verwijderd' if status == 204 else status}")
    demo = {w[3] for w in MY_WALKS} | {WEATHER_WALK[0]}
    status, walks = call("GET", f"{urls['walk-service']}/api/walks", player=me)
    for walk in walks or []:
        if walk["name"] in demo:
            call("DELETE", f"{urls['walk-service']}/api/walks/{walk['walkId']}", player=me)
            print(f"   wandeling {walk['name']} verwijderd")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--email", required=True)
    parser.add_argument("--street", required=True)
    parser.add_argument("--municipality", default="balen")
    parser.add_argument("--remove", action="store_true")
    args = parser.parse_args()
    if not re.fullmatch(r"[^'\"\\\s]+@[^'\"\\\s]+", args.email):
        sys.exit("ongeldig e-mailadres")
    urls = {s: base_url(s) for s in ("auth-service", "map-service", "walk-service",
                                     "score-service", "weather-service", "group-service")}

    print("1. Speler en straat")
    row = player_by_email(args.email)
    if not row:
        sys.exit("geen speler met dat e-mailadres")
    me, my_name, my_color = row
    print(f"   speler {my_name} ({my_color})")
    if args.remove:
        remove(urls, me)
        return
    home = find_street(urls, args.municipality, args.street)
    start = home["lines"][0][0]
    near = [s for s in streets_in(urls, start[0] - 0.012, start[1] - 0.008, start[0] + 0.012,
                                  start[1] + 0.008)
            if s["municipalityId"] == args.municipality and s["streetId"] != home["streetId"]
            and 60 <= s["lengthMeters"] <= 900]
    distance = {s["streetId"]: min(meters(start, p) for ln in s["lines"] for p in ln)
                for s in near}
    near.sort(key=lambda s: distance[s["streetId"]])
    taken = owners(urls, [s["streetId"] for s in near] + [home["streetId"]])
    touching = [s for s in near if s["streetId"] not in taken and 120 <= s["lengthMeters"] <= 450
                and min(meters(p, q) for ln in s["lines"] for p in ln
                        for hl in home["lines"] for q in hl) < 15]
    live = touching[0] if touching else None
    near = [s for s in near if s is not live]
    print(f"   {len(near)} straten in de buurt; vrij voor de echte wandeling: "
          f"{live['name'] if live else 'geen'}")

    def pick(keys):
        return [home if k == "H" else near[k] for k in keys if k == "H" or k < len(near)]

    print("2. Nep-spelers")
    rivals = {}
    for name, color in RIVALS:
        rivals[name] = make_rival(urls, name, color)
        print(f"   {name}: {'nieuw' if rivals[name][1] else 'bestond al'}")

    print("3. Wandelingen van de speler")
    status, existing = call("GET", f"{urls['walk-service']}/api/walks", player=me)
    if any(w["name"] == MY_WALKS[0][3] for w in existing or []):
        print("   bestaan al: overgeslagen")
    else:
        for days, hour, minute, name, note, keys in MY_WALKS:
            path = route(pick(keys), start)
            save_walk(urls, me, gps_points(path, local_time(days, hour, minute)), name, note)
        print("4. Wandeling met weerbonus")
        name, note, keys = WEATHER_WALK
        path = route(pick(keys), start)
        when = rainy_moment(urls, path) or local_time(1, 17, 45)
        save_walk(urls, me, gps_points(path, when), name, note)

    print("5. Wandelingen van de nep-spelers")
    for name, walks in RIVAL_WALKS.items():
        player, new = rivals[name]
        for days, hour, keys in walks if new else []:
            streets = pick(keys)
            save_walk(urls, player, gps_points(route(streets, streets[0]["lines"][0][0]),
                                               local_time(days, hour, 10)))

    print("6. Groepen")
    ids = {name: player for name, (player, _) in rivals.items()} | {"ME": me}
    for owner, name, description, members in GROUPS:
        status, group = call("POST", f"{urls['group-service']}/api/groups",
                             {"name": name, "description": description}, ids[owner])
        if status != 201:
            print(f"   {name}: {status} (bestaat al?)")
            continue
        for member in members:
            call("POST", f"{urls['group-service']}/api/groups/{group['groupId']}/join",
                 player=ids[member])
        print(f"   {name}: {1 + len(members)} leden")

    print("7. Overzicht")
    status, totals = call("GET", f"{urls['score-service']}/api/internal/players/{me}/totals")
    print(f"   {my_name}: {totals}")
    shown = owners(urls, [s["streetId"] for s in [home] + near[:20]])
    for s in [home] + near[:20]:
        print(f"   {s['name'][:28]:28} {shown.get(s['streetId'], {}).get('playerName', 'vrij')}")
    print(f"START {start[0]:.6f},{start[1]:.6f}")
    if live:
        line = max(live["lines"], key=len)
        print(f"LIVE {live['name']} {live['lengthMeters']} m: "
              + " ".join(f"{p[0]:.6f},{p[1]:.6f}" for p in line))


if __name__ == "__main__":
    main()
