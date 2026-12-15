#!/usr/bin/env python3
"""Voorstellen voor straatverhalen bekijken en goed- of afkeuren (beheerder, op de server).

Spelers kunnen in de app voorstellen naar wie of wat een straat genoemd is. Dit script toont de
voorstellen die wachten en keurt ze goed of af. Het praat rechtstreeks met de map-service op de VM,
net als de rooktest: er is geen account of token nodig, maar het werkt ook enkel op de server zelf.

    sudo python3 story-suggestions.py                # lijst van de voorstellen die wachten
    sudo python3 story-suggestions.py --approve 12   # voorstel 12 goedkeuren
    sudo python3 story-suggestions.py --reject 12    # voorstel 12 afkeuren

Goedgekeurd: het voorstel wordt het verhaal van de straat (met Wikidata als er een id bij staat),
de speler krijgt een melding en telt mee voor de badge Geschiedschrijver. Wil je het verhaal ook in
OpenStreetMap, vul het dan zelf aan via https://mapcomplete.org/etymology (eigen OSM-account): de
app schrijft nooit automatisch naar OpenStreetMap.
"""

import argparse
import json
import subprocess
import sys
import urllib.error
import urllib.request

COMPOSE = ["docker", "compose", "-f", "/opt/stepire/docker-compose.prod.yml"]
KUBECTL = ["k3s", "kubectl", "-n", "stepire"]
PORT = 8082


def map_service_url():
    """Het interne adres van de map-service: ClusterIP in k3s, IP van de container in Docker."""
    try:
        with open("/opt/stepire/mode", encoding="utf-8") as file:
            k3s = file.read().strip() == "k3s"
    except OSError:
        k3s = False
    if k3s:
        ip = subprocess.run(KUBECTL + ["get", "svc", "map-service", "-o",
                                       "jsonpath={.spec.clusterIP}"],
                            capture_output=True, text=True, check=True).stdout.strip()
        return f"http://{ip}:{PORT}"
    container = subprocess.run(COMPOSE + ["ps", "-q", "map-service"], capture_output=True,
                               text=True, check=True).stdout.strip()
    ip = subprocess.run(
        ["docker", "inspect", "-f", "{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}",
         container], capture_output=True, text=True, check=True).stdout.strip()
    return f"http://{ip}:{PORT}"


def call(method, url):
    """Eén HTTP-aanroep; geeft (status, json of None)."""
    request = urllib.request.Request(url, method=method)
    try:
        with urllib.request.urlopen(request, timeout=90) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        raw = error.read()
        return error.code, json.loads(raw) if raw else None


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--approve", type=int, metavar="ID")
    group.add_argument("--reject", type=int, metavar="ID")
    args = parser.parse_args()
    base = map_service_url() + "/api/internal/story-suggestions"

    if args.approve or args.reject:
        suggestion = args.approve or args.reject
        action = "approve" if args.approve else "reject"
        status, body = call("POST", f"{base}/{suggestion}/{action}")
        if status == 204:
            print(f"Voorstel {suggestion}: {'goedgekeurd' if args.approve else 'afgekeurd'}")
            return
        sys.exit(f"Mislukt ({status}): {body and body.get('message')}")

    status, pending = call("GET", base)
    if status != 200:
        sys.exit(f"map-service antwoordt niet ({status})")
    if not pending:
        print("Geen voorstellen die wachten.")
        return
    for s in pending:
        wikidata = f" (https://www.wikidata.org/wiki/{s['wikidataId']})" if s["wikidataId"] else ""
        print(f"[{s['suggestionId']}] {s['streetName'] or s['streetId']}: "
              f"{s['namedAfter']}{wikidata}")
        if s["note"]:
            print(f"      {s['note']}")
        print(f"      speler {s['playerId']}, {s['createdAt'][:16].replace('T', ' ')}")


if __name__ == "__main__":
    main()
