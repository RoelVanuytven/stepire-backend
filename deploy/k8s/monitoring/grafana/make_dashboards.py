#!/usr/bin/env python3
"""Maakt de Grafana-dashboards van Stepire (JSON) in de map dashboards/.

Eén dashboard per service (verzoeken, fouten, responstijd, JVM-geheugen), een dashboard voor de
weerbronnen en een overzicht. Alle service-dashboards hebben dezelfde opbouw; daarom maakt dit
script ze, in plaats van ze met de hand te tekenen. Na een wijziging:

    python3 deploy/k8s/monitoring/grafana/make_dashboards.py

en de JSON-bestanden mee committen. Grafana laadt ze bij het starten (zie dashboards.yaml).
De meetwaarden komen van Micrometer (/actuator/prometheus) via Prometheus.
"""

import json
from pathlib import Path

OUT = Path(__file__).parent / "dashboards"
DS = {"type": "prometheus", "uid": "prometheus"}

SERVICES = {
    "api-gateway": "API-gateway",
    "auth-service": "Auth-service",
    "map-service": "Map-service",
    "walk-service": "Walk-service",
    "score-service": "Score-service",
    "weather-service": "Weather-service",
    "group-service": "Group-service",
}

# Huisstijl van Stepire: terracotta, oker, salie, pruim, inkt
COLORS = ["#C4552D", "#D9A441", "#8FA58C", "#8A6A88", "#23302A"]


def target(expr, legend, ref="A"):
    """Eén PromQL-zoekopdracht in een paneel."""
    return {"datasource": DS, "expr": expr, "legendFormat": legend, "refId": ref}


def timeseries(pid, title, description, targets, unit, x, y, w=12, h=8):
    """Een lijngrafiek."""
    return {
        "id": pid,
        "type": "timeseries",
        "title": title,
        "description": description,
        "datasource": DS,
        "gridPos": {"x": x, "y": y, "w": w, "h": h},
        "targets": targets,
        "fieldConfig": {
            "defaults": {
                "unit": unit,
                "min": 0,
                "color": {"mode": "palette-classic"},
                "custom": {"lineWidth": 2, "fillOpacity": 10, "showPoints": "never"},
            },
            "overrides": [],
        },
        "options": {
            "legend": {"displayMode": "list", "placement": "bottom", "showLegend": True},
            "tooltip": {"mode": "multi", "sort": "desc"},
        },
    }


def stat(pid, title, description, expr, unit, x, y, w=6, h=4, mappings=None, thresholds=None):
    """Eén groot getal."""
    return {
        "id": pid,
        "type": "stat",
        "title": title,
        "description": description,
        "datasource": DS,
        "gridPos": {"x": x, "y": y, "w": w, "h": h},
        "targets": [target(expr, "")],
        "fieldConfig": {
            "defaults": {
                "unit": unit,
                # Tellers (increase) geven door extrapolatie soms een kommagetal: afronden.
                "decimals": 0 if unit == "short" else None,
                "mappings": mappings or [],
                "thresholds": thresholds
                or {"mode": "absolute", "steps": [{"color": COLORS[2], "value": None}]},
                "color": {"mode": "thresholds"},
            },
            "overrides": [],
        },
        "options": {
            "reduceOptions": {"calcs": ["lastNotNull"], "fields": "", "values": False},
            "colorMode": "background",
            "graphMode": "none",
            "textMode": "auto",
        },
    }


UP_MAPPINGS = [
    {"type": "value", "options": {"0": {"text": "PLAT", "color": COLORS[0]}}},
    {"type": "value", "options": {"1": {"text": "DRAAIT", "color": COLORS[2]}}},
]
UP_THRESHOLDS = {
    "mode": "absolute",
    "steps": [{"color": COLORS[0], "value": None}, {"color": COLORS[2], "value": 1}],
}


def dashboard(uid, title, description, panels, tags):
    """Het dashboard rond de panelen."""
    return {
        "uid": uid,
        "title": title,
        "description": description,
        "tags": ["stepire"] + tags,
        "timezone": "browser",
        "refresh": "30s",
        "time": {"from": "now-6h", "to": "now"},
        "schemaVersion": 39,
        "version": 1,
        "editable": False,
        "graphTooltip": 1,
        "panels": panels,
        "templating": {"list": []},
        "annotations": {"list": []},
        "links": [
            {"title": "Alle Stepire-dashboards", "type": "dashboards", "tags": ["stepire"],
             "asDropdown": True, "includeVars": False, "keepTime": True}
        ],
    }


def service_dashboard(name, label):
    """Verzoeken, fouten, responstijd en JVM-geheugen van één service."""
    app = f'application="{name}"'
    req = f"http_server_requests_seconds_count{{{app}}}"
    panels = [
        stat(1, "Status", "Haalt Prometheus de service op? (up)",
             f'up{{service="{name}"}}', "none", 0, 0, mappings=UP_MAPPINGS,
             thresholds=UP_THRESHOLDS),
        stat(2, "Verzoeken (laatste uur)", "Alle HTTP-verzoeken van het laatste uur",
             f"sum(increase({req}[1h]))", "short", 6, 0),
        stat(3, "Fouten 5xx (laatste uur)", "Antwoorden met een serverfout (500-599)",
             f'sum(increase(http_server_requests_seconds_count{{{app},status=~"5.."}}[1h])) or vector(0)',
             "short", 12, 0),
        stat(4, "Draait sinds", "Tijd sinds de laatste start van de service",
             f"process_uptime_seconds{{{app}}}", "s", 18, 0),
        timeseries(5, "Verzoeken per seconde", "Per pad (uri), zonder /actuator",
                   [target(f'sum by (uri) (rate(http_server_requests_seconds_count{{{app},uri!~"/actuator.*"}}[$__rate_interval]))', "{{uri}}")],
                   "reqps", 0, 4),
        timeseries(6, "Fouten per seconde", "Antwoorden met status 4xx of 5xx, per status",
                   [target(f'sum by (status) (rate(http_server_requests_seconds_count{{{app},status=~"4..|5.."}}[$__rate_interval]))', "{{status}}")],
                   "reqps", 12, 4),
        timeseries(7, "Responstijd (p95)", "95% van de verzoeken is sneller dan deze tijd, per pad",
                   [target(f'histogram_quantile(0.95, sum by (le, uri) (rate(http_server_requests_seconds_bucket{{{app},uri!~"/actuator.*"}}[$__rate_interval])))', "{{uri}}")],
                   "s", 0, 12),
        timeseries(8, "Gemiddelde responstijd", "Totale tijd gedeeld door het aantal verzoeken",
                   [target(f'sum(rate(http_server_requests_seconds_sum{{{app},uri!~"/actuator.*"}}[$__rate_interval])) / sum(rate(http_server_requests_seconds_count{{{app},uri!~"/actuator.*"}}[$__rate_interval]))', "gemiddeld")],
                   "s", 12, 12),
        timeseries(9, "JVM-geheugen (heap)", "Gebruikt geheugen van de Java-heap tegenover de grens (-Xmx)",
                   [target(f'sum(jvm_memory_used_bytes{{{app},area="heap"}})', "gebruikt", "A"),
                    target(f'sum(jvm_memory_max_bytes{{{app},area="heap"}})', "grens (-Xmx)", "B")],
                   "bytes", 0, 20),
        timeseries(10, "JVM-geheugen (buiten de heap)", "Metaspace, code cache, ... (telt mee voor de geheugengrens van de pod)",
                   [target(f'sum by (id) (jvm_memory_used_bytes{{{app},area="nonheap"}})', "{{id}}")],
                   "bytes", 12, 20),
    ]
    if name == "api-gateway":
        panels.append(timeseries(
            11, "Te veel verzoeken (429)", "Verzoeken die de snelheidsgrens (rate limiting) tegenhield",
            [target(f'sum by (uri) (rate(http_server_requests_seconds_count{{{app},status="429"}}[$__rate_interval]))', "{{uri}}")],
            "reqps", 0, 28, w=24))
    return dashboard(f"stepire-{name}", f"Stepire – {label}",
                     f"Verzoeken, fouten, responstijd en JVM-geheugen van de {name}", panels,
                     ["service"])


def weather_dashboard():
    """Responstijd, fouten en het gebruik van de reserve per weerbron."""
    src = "stepire_weather_source_seconds"
    ans = "stepire_weather_answers_total"
    reserve = 'source=~"EUMETNET OPERA|OpenWeatherMap"'
    panels = [
        stat(1, "Reserve gebruikt (24 u)", "Hoe vaak OPERA of OpenWeatherMap het antwoord gaf",
             f"sum(increase({ans}{{{reserve}}}[24h])) or vector(0)", "short", 0, 0),
        stat(2, "Geen antwoord (24 u)", "Hoe vaak geen enkele bron het wist (geen bonus)",
             f'sum(increase({ans}{{source="geen"}}[24h])) or vector(0)', "short", 6, 0),
        stat(3, "Fouten bij bronnen (24 u)", "Aanvragen die mislukten (alle bronnen samen)",
             f'sum(increase({src}_count{{outcome="error"}}[24h])) or vector(0)', "short", 12, 0),
        stat(4, "Aanvragen (24 u)", "Echte aanvragen over het internet (zonder cache)",
             f"sum(increase({src}_count[24h])) or vector(0)", "short", 18, 0),
        timeseries(5, "Responstijd per bron (p95)", "95% van de aanvragen bij die bron is sneller",
                   [target(f"histogram_quantile(0.95, sum by (le, source) (rate({src}_bucket[$__rate_interval])))", "{{source}}")],
                   "s", 0, 4),
        timeseries(6, "Gemiddelde responstijd per bron", "Totale tijd gedeeld door het aantal aanvragen",
                   [target(f"sum by (source) (rate({src}_sum[$__rate_interval])) / sum by (source) (rate({src}_count[$__rate_interval]))", "{{source}}")],
                   "s", 12, 4),
        timeseries(7, "Aanvragen per bron (per uur)", "Gelukt (ok) en mislukt (error)",
                   [target(f"sum by (source, outcome) (increase({src}_count[1h]))", "{{source}} – {{outcome}}")],
                   "short", 0, 12),
        timeseries(8, "Fouten per bron (per uur)", "Mislukte aanvragen: bron plat, te traag of onleesbaar antwoord",
                   [target(f'sum by (source) (increase({src}_count{{outcome="error"}}[1h]))', "{{source}}")],
                   "short", 12, 12),
        timeseries(9, "Wie gaf het antwoord: regen (per uur)", "LibreWXR = eerste keus, EUMETNET OPERA = reserve, geen = niemand",
                   [target(f'sum by (source) (increase({ans}{{kind="rain"}}[1h]))', "{{source}}")],
                   "short", 0, 20),
        timeseries(10, "Wie gaf het antwoord: temperatuur (per uur)", "MET Norway = eerste keus, OpenWeatherMap = reserve, geen = niemand",
                   [target(f'sum by (source) (increase({ans}{{kind="temperature"}}[1h]))', "{{source}}")],
                   "short", 12, 20),
    ]
    return dashboard("stepire-weerbronnen", "Stepire – Weerbronnen",
                     "Responstijd, fouten en het gebruik van de reserve per weerbron", panels,
                     ["weer"])


def overview_dashboard():
    """Alle services samen: draait alles, hoeveel verkeer, hoeveel geheugen."""
    panels = []
    for i, (name, label) in enumerate(SERVICES.items()):
        panels.append(stat(i + 1, label, f"Draait de {name}?", f'up{{service="{name}"}}',
                           "none", (i % 4) * 6, (i // 4) * 4, mappings=UP_MAPPINGS,
                           thresholds=UP_THRESHOLDS))
    panels += [
        timeseries(20, "Verzoeken per seconde per service", "Zonder /actuator",
                   [target('sum by (application) (rate(http_server_requests_seconds_count{uri!~"/actuator.*"}[$__rate_interval]))', "{{application}}")],
                   "reqps", 0, 8),
        timeseries(21, "Fouten 5xx per seconde per service", "Serverfouten",
                   [target('sum by (application) (rate(http_server_requests_seconds_count{status=~"5.."}[$__rate_interval]))', "{{application}}")],
                   "reqps", 12, 8),
        timeseries(22, "Responstijd (p95) per service", "Zonder /actuator",
                   [target('histogram_quantile(0.95, sum by (le, application) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*"}[$__rate_interval])))', "{{application}}")],
                   "s", 0, 16),
        timeseries(23, "JVM-heap per service", "Gebruikt heapgeheugen",
                   [target('sum by (application) (jvm_memory_used_bytes{area="heap"})', "{{application}}")],
                   "bytes", 12, 16),
    ]
    return dashboard("stepire-overzicht", "Stepire – Overzicht",
                     "Alle services: draait alles, verkeer, fouten, responstijd en geheugen",
                     panels, ["overzicht"])


def main():
    OUT.mkdir(exist_ok=True)
    boards = {"stepire-overzicht": overview_dashboard(), "stepire-weerbronnen": weather_dashboard()}
    for name, label in SERVICES.items():
        boards[f"stepire-{name}"] = service_dashboard(name, label)
    for file, board in boards.items():
        path = OUT / f"{file}.json"
        path.write_text(json.dumps(board, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"{path.name}: {len(board['panels'])} panelen")


if __name__ == "__main__":
    main()
