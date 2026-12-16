#!/usr/bin/env python3
"""Meet hoe snel de map-service een kaartscherm vult (sinds 0.18.0).

Draai op de server (k3s), via de Cloud Shell:

    ssh -i ~/.ssh/stepire_key ubuntu@152.70.59.254 \\
      'curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/map-speed.py \\
       && sudo python3 map-speed.py'

Optioneel een plaats: ``sudo python3 map-speed.py 51.172 5.170`` (standaard Olmen).

Wat het meet, rechtstreeks op de map-service (zonder gateway, token of internet ertussen; dat
is de tijd die de server zelf nodig heeft):

1. de lijst gemeenten: tijd, grootte (ruw en zoals Caddy ze met gzip verstuurt), ETag en 304;
2. de 25 vakken rond de plaats zoals de app ze vraagt (ring 0, 1, 2 telkens tegelijk);
3. dezelfde 25 vakken opnieuw met ``If-None-Match``: hoeveel 304 en hoeveel bytes nog.

Het schrijft niets in de databank.
"""

import concurrent.futures
import gzip
import math
import statistics
import subprocess
import sys
import time
import urllib.error
import urllib.request

LON_SIZE = 0.016  # zoals MapTile in de app
LAT_SIZE = 0.010
KUBECTL = ["k3s", "kubectl"]


def cluster_ip(service):
    """Het ClusterIP van een service in de namespace stepire."""
    out = subprocess.run(
        KUBECTL + ["-n", "stepire", "get", "svc", service, "-o", "jsonpath={.spec.clusterIP}"],
        capture_output=True, text=True, check=True)
    return out.stdout.strip()


def get(url, etag=None):
    """GET; geeft (status, seconden, inhoud, ETag, X-Map-Complete)."""
    request = urllib.request.Request(url)
    if etag:
        request.add_header("If-None-Match", etag)
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            body = response.read()
            return (response.status, time.perf_counter() - start, body,
                    response.headers.get("ETag"), response.headers.get("X-Map-Complete"))
    except urllib.error.HTTPError as error:
        body = error.read()
        return (error.code, time.perf_counter() - start, body,
                error.headers.get("ETag"), error.headers.get("X-Map-Complete"))


def tiles_around(lat, lon):
    """De 25 vakken rond de plaats, per ring (0, 1, 2), zoals de app."""
    x0, y0 = math.floor(lon / LON_SIZE), math.floor(lat / LAT_SIZE)
    rings = []
    for distance in range(3):
        ring = [(x0 + dx, y0 + dy)
                for dx in range(-distance, distance + 1)
                for dy in range(-distance, distance + 1)
                if max(abs(dx), abs(dy)) == distance]
        rings.append(ring)
    return rings


def bbox(tile):
    x, y = tile
    return (f"{x * LON_SIZE:.5f},{y * LAT_SIZE:.5f},"
            f"{(x + 1) * LON_SIZE:.5f},{(y + 1) * LAT_SIZE:.5f}")


def load_screen(base, rings, etags=None):
    """Laadt de rings na elkaar, de vakken van één ring tegelijk. Geeft per vak het resultaat."""
    results = {}
    start = time.perf_counter()
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as pool:
        for ring in rings:
            futures = {
                pool.submit(get, f"{base}/streets?bbox={bbox(tile)}",
                            (etags or {}).get(tile)): tile
                for tile in ring}
            for future in concurrent.futures.as_completed(futures):
                results[futures[future]] = future.result()
    return results, time.perf_counter() - start


def kb(size):
    return f"{size / 1024:.0f} kB"


def main():
    lat = float(sys.argv[1]) if len(sys.argv) > 1 else 51.172
    lon = float(sys.argv[2]) if len(sys.argv) > 2 else 5.170
    base = f"http://{cluster_ip('map-service')}:8082/api/map"

    print("== Gemeenten ==")
    status, seconds, body, etag, _ = get(f"{base}/municipalities")
    count = body.count(b'"municipalityId"')
    loaded = body.count(b'"loaded":true')
    print(f"{status} in {seconds:.2f} s, {count} gemeenten ({loaded} ingeladen), "
          f"{kb(len(body))} ruw / {kb(len(gzip.compress(body)))} met gzip, ETag: {etag or 'GEEN'}")
    if etag:
        status, seconds, body, _, _ = get(f"{base}/municipalities", etag)
        print(f"Opnieuw met ETag: {status} in {seconds:.2f} s, {len(body)} bytes")

    print(f"\n== Kaartscherm rond {lat}, {lon} (25 vakken) ==")
    rings = tiles_around(lat, lon)
    first, total = load_screen(base, rings)
    times = [result[1] for result in first.values()]
    raw = sum(len(result[2]) for result in first.values())
    zipped = sum(len(gzip.compress(result[2])) for result in first.values())
    streets = sum(result[2].count(b'"streetId"') for result in first.values())
    errors = [tile for tile, result in first.items() if result[0] != 200]
    incomplete = [tile for tile, result in first.items() if result[4] == "false"]
    print(f"Alles in {total:.2f} s; per vak {min(times):.2f} / {statistics.median(times):.2f} / "
          f"{max(times):.2f} s (min / mediaan / max)")
    print(f"{streets} straten, {kb(raw)} ruw / {kb(zipped)} met gzip; "
          f"fouten: {len(errors)}, nog in te laden: {len(incomplete)}")

    etags = {tile: result[3] for tile, result in first.items() if result[3]}
    print(f"\n== Opnieuw met ETag ({len(etags)} van 25 vakken hebben er een) ==")
    second, total = load_screen(base, rings, etags)
    not_modified = sum(1 for result in second.values() if result[0] == 304)
    raw = sum(len(result[2]) for result in second.values())
    print(f"Alles in {total:.2f} s; {not_modified}× 304; nog {kb(raw)} verstuurd")
    print("\nKLAAR")


if __name__ == "__main__":
    main()
