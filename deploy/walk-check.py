#!/usr/bin/env python3
"""Waarom leverde een wandeling (bijna) geen punten op? Alleen lezen, schrijft niets.

Draai op de server (k3s), via de Cloud Shell:

    ssh -i ~/.ssh/stepire_key ubuntu@152.70.59.254 \\
      'curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/walk-check.py \\
       && sudo python3 walk-check.py' > ~/walk-check.txt

Zonder argument: de laatste wandeling. Met een sleutel: ``sudo python3 walk-check.py <walkId>``.

Wat het toont:

1. de laatste 5 wandelingen (status, tijd, afstand, punten, aantal GPS-punten);
2. van de gekozen wandeling: wat de app doorstuurde (ruwe punten als ze er nog zijn: hoeveel
   te onnauwkeurig, te snel of een sprong, zoals de score-service ze weggooit);
3. het spoor tegen de straten van de map-service (dezelfde vraag als de score-service): per
   straat hoeveel meter binnen 20 m, en hoeveel meter zonder straat;
4. het bewaarde resultaat in ``scored_walk`` en de waarschuwingen in de logs van walk- en
   score-service.
"""

import json
import math
import subprocess
import sys
import urllib.error
import urllib.request
from datetime import datetime

KUBECTL = ["k3s", "kubectl", "-n", "stepire"]
MAX_ACCURACY, MAX_SPEED, MAX_JUMP, MATCH, SAMPLE = 25, 12, 100, 20, 5


def run(args):
    return subprocess.run(KUBECTL + args, capture_output=True, text=True).stdout


def mongo(script):
    out = run(["exec", "mongo-0", "--", "mongosh", "stepire_walks", "--quiet", "--eval", script])
    return [json.loads(line) for line in out.splitlines() if line.startswith("{")]


def mysql(database, query):
    command = f'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -N -B {database} -e "{query}" 2>/dev/null'
    return run(["exec", "mysql-0", "--", "sh", "-c", command])


def meters(a, b):
    """Afstand in meter tussen (lon, lat) a en b."""
    lat = math.radians((a[1] + b[1]) / 2)
    dx = (b[0] - a[0]) * 111320 * math.cos(lat)
    dy = (b[1] - a[1]) * 110540
    return math.hypot(dx, dy)


def to_segment(p, a, b):
    """Afstand in meter van punt p tot het lijnstuk a-b."""
    lat = math.radians(p[1])
    kx, ky = 111320 * math.cos(lat), 110540
    ax, ay = (a[0] - p[0]) * kx, (a[1] - p[1]) * ky
    bx, by = (b[0] - p[0]) * kx, (b[1] - p[1]) * ky
    dx, dy = bx - ax, by - ay
    length = dx * dx + dy * dy
    t = 0 if length == 0 else max(0, min(1, -(ax * dx + ay * dy) / length))
    return math.hypot(ax + t * dx, ay + t * dy)


def seconds(value):
    """Tijd van een GPS-punt in seconden (ISO-tekst of {"$date": ...})."""
    return datetime.fromisoformat(str(date(value)).replace("Z", "+00:00")).timestamp()


def date(value):
    return value.get("$date") if isinstance(value, dict) else value


def main():
    print("== Laatste 5 wandelingen ==")
    walks = mongo(
        "db.walk.find({}, {points: 0, track: 0}).sort({startedAt: -1}).limit(5)"
        ".forEach(w => print(EJSON.stringify(w, {relaxed: true})))")
    for w in walks:
        print(f"{w.get('walkId')}  speler {str(w.get('playerId'))[:8]}  {w.get('status')}  "
              f"{date(w.get('startedAt'))}  {w.get('distanceMeters')} m  "
              f"{w.get('totalPoints')} ptn  raw {w.get('rawPointCount')}  "
              f"straten {len(w.get('streets') or [])}")
    walk_id = sys.argv[1] if len(sys.argv) > 1 else (walks[0]["walkId"] if walks else None)
    if not walk_id:
        return
    found = mongo(f"db.walk.find({{walkId: '{walk_id}'}})"
                  ".forEach(w => print(EJSON.stringify(w, {relaxed: true})))")
    if not found:
        print("Wandeling niet gevonden:", walk_id)
        return
    w = found[0]
    print(f"\n== Wandeling {walk_id} ==")
    for key in ("status", "startedAt", "endedAt", "distanceMeters", "totalPoints", "weatherBonus",
                "rawPointCount", "compactedAt", "groupWalkId"):
        print(f"{key}: {date(w.get(key))}")
    print("straten:", [(s.get("name"), s.get("points")) for s in w.get("streets") or []])
    print("opbouw:", json.dumps(w.get("breakdown"))[:300])

    points = w.get("points") or []
    if points:
        accurate = sorted((p for p in points if p.get("accuracyMeters", 99) <= MAX_ACCURACY),
                          key=lambda p: seconds(p["time"]))
        acc = sorted(p.get("accuracyMeters", 0) for p in points)
        print(f"\nruwe punten: {len(points)}, nauwkeurig genoeg: {len(accurate)}, "
              f"nauwkeurigheid mediaan {acc[len(acc) // 2]:.0f} m, max {acc[-1]:.0f} m")
        fast = jumps = kept = 0
        for a, b in zip(accurate, accurate[1:]):
            d = meters((a["lon"], a["lat"]), (b["lon"], b["lat"]))
            sec = seconds(b["time"]) - seconds(a["time"])
            if d > MAX_JUMP:
                jumps += 1
            elif sec > 0 and d / sec * 3.6 > MAX_SPEED:
                fast += 1
            else:
                kept += 1
        print(f"stukken: {kept} goed, {fast} te snel (> {MAX_SPEED} km/u), {jumps} sprongen")
        line = [(p["lon"], p["lat"]) for p in accurate]
    else:
        line = [tuple(c) for c in (w.get("track") or {}).get("coordinates", [])]
        print(f"\nruwe punten zijn weg (ingekort); spoor: {len(line)} punten")
    if len(line) < 2:
        print("Te weinig punten in het spoor.")
        return

    lons, lats = [p[0] for p in line], [p[1] for p in line]
    bbox = f"{min(lons) - 0.001:.5f},{min(lats) - 0.001:.5f},{max(lons) + 0.001:.5f},{max(lats) + 0.001:.5f}"
    ip = run(["get", "svc", "map-service", "-o", "jsonpath={.spec.clusterIP}"]).strip()
    try:
        with urllib.request.urlopen(
                f"http://{ip}:8082/api/internal/streets?bbox={bbox}", timeout=60) as r:
            streets = json.loads(r.read())
            complete = r.headers.get("X-Map-Complete")
    except urllib.error.HTTPError as error:
        print(f"\nmap-service gaf {error.code}: {error.read()[:200]}")
        return
    print(f"\n== Spoor tegen de kaart (bbox {bbox}) ==")
    print(f"straten in het gebied: {len(streets)}, X-Map-Complete: {complete}")
    lengths, without, total = {}, 0.0, 0.0
    for a, b in zip(line, line[1:]):
        d = meters(a, b)
        steps = max(1, int(d // SAMPLE))
        for i in range(steps):
            t = (i + 0.5) / steps
            p = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
            best, name = MATCH + 1, None
            for s in streets:
                for part in s["lines"]:
                    for c, e in zip(part, part[1:]):
                        dist = to_segment(p, c, e)
                        if dist < best:
                            best, name = dist, f"{s['name']} ({s['streetId']})"
            total += d / steps
            if name:
                lengths[name] = lengths.get(name, 0) + d / steps
            else:
                without += d / steps
    print(f"spoor {total:.0f} m, zonder straat binnen {MATCH} m: {without:.0f} m")
    for name, length in sorted(lengths.items(), key=lambda x: -x[1])[:12]:
        print(f"  {length:6.0f} m  {name}")
    for s in streets:
        if s["name"] in ("Middenstraat", "Vuurbergstraat"):
            print(f"  op de kaart: {s['name']} {s['streetId']} {s['lengthMeters']} m")

    print("\n== scored_walk ==")
    print(mysql("stepire_score",
                f"select scored_at, left(result_json, 600) from scored_walk where walk_id='{walk_id}'")
          or "(geen rij)")
    for service in ("walk-service", "score-service"):
        logs = run(["logs", f"deploy/{service}", "--since=6h"])
        warnings = [l for l in logs.splitlines() if "WARN" in l or "ERROR" in l]
        print(f"\n== {service}: {len(warnings)} waarschuwingen (laatste 8) ==")
        for line_ in warnings[-8:]:
            print(line_[:200])


if __name__ == "__main__":
    main()
