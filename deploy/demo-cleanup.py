#!/usr/bin/env python3
"""Alle dummydata weg, en de punten van één speler opnieuw berekend uit zijn echte wandelingen.

`demo-data.py --remove` wist de nep-spelers en de demowandelingen, maar laat de punten van die
demowandelingen staan. Dit script doet ook dat stuk. Draait op de VM (k3s):

    sudo python3 demo-cleanup.py --email jij@example.com                 # enkel tonen
    sudo python3 demo-cleanup.py --email jij@example.com --apply         # wissen
    sudo python3 demo-cleanup.py --email jij@example.com --walks a1b2c3d4,... --apply

Zonder `--apply` verandert er niets. `--walks` geeft extra dummywandelingen mee (het begin van de
sleutel volstaat), bv. testwandelingen in de emulator die een gewone naam kregen.

Met `--apply`: reservekopie in /opt/stepire/backup/, dan `demo-data.py --remove` (moet in dezelfde
map staan), de extra wandelingen weg, en in één transactie de punten, eigenaars, dagtotalen, badges
en het schild opnieuw. De 1%-regel wordt dag per dag nagespeeld (`DailyRulesService`). Niet na te
rekenen: de bonus "eerste keer" (x2) van een echte wandeling in een straat waar eerst een
demowandeling liep; die blijft zoals hij gescoord is.
"""

import argparse
import importlib.util
import json
import os
import re
import subprocess
import sys
from collections import defaultdict
from datetime import date, datetime, timedelta, timezone
from zoneinfo import ZoneInfo

HERE = os.path.dirname(os.path.abspath(__file__))
KUBECTL = ["k3s", "kubectl", "-n", "stepire"]
SCORE_DB = "stepire_score"
BRUSSELS = ZoneInfo("Europe/Brussels")
ACTIVE_METERS, DECAY_PERCENT, SHIELD_DAYS = 500, 1, 7  # zoals application.yml van score-service


def load_demo():
    spec = importlib.util.spec_from_file_location("demo_data", os.path.join(HERE, "demo-data.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def mongo(script):
    out = subprocess.run(
        KUBECTL + ["exec", "mongo-0", "--", "mongosh", "stepire_walks", "--quiet", "--eval", script],
        capture_output=True, text=True, check=True).stdout
    return [json.loads(line) for line in out.splitlines() if line.startswith("{")]


def moment(value):
    text = value["$date"] if isinstance(value, dict) else value
    return datetime.fromisoformat(text.replace("Z", "+00:00"))


def walks_of(player):
    rows = mongo(f"db.walk.find({{playerId: '{player}'}}, {{points: 0}}).sort({{startedAt: 1}})"
                 ".forEach(w => print(EJSON.stringify(w, {relaxed: true})))")
    for walk in rows:
        walk["start"], walk["end"] = moment(walk["startedAt"]), moment(walk["endedAt"])
        walk["day"] = walk["start"].astimezone(BRUSSELS).date()
        walk["streets"] = walk.get("streets") or []
    return rows


def replay(real, meters, last_day):
    """Punten per straat, schild en reeks na het naspelen van alle dagen tot en met last_day."""
    points, reached = defaultdict(int), {}
    streak, shield, earned = 0, False, 0
    day = min((w["day"] for w in real), default=last_day)
    end = max([last_day] + [w["day"] for w in real])
    while day <= end:
        for walk in (w for w in real if w["day"] == day):
            for street in walk["streets"]:
                points[street["streetId"]] += street["points"]
                reached[street["streetId"]] = walk["end"]
        if day <= last_day:
            if meters.get(day, 0) >= ACTIVE_METERS:
                streak += 1
                if not shield and streak % SHIELD_DAYS == 0:
                    shield, earned = True, earned + 1
            else:
                streak = 0
                if shield:
                    shield = False
                elif day >= FIRST_DECAY_DAY:
                    for key, value in points.items():
                        if value > 0:
                            points[key] = value - max(1, value * DECAY_PERCENT // 100)
        day += timedelta(days=1)
    return points, reached, streak, shield, earned


FIRST_DECAY_DAY = date(2026, 12, 15)  # de 1%-regel ging online op 15 december


def backup():
    folder = datetime.now(timezone.utc).strftime("/opt/stepire/backup/demo-cleanup-%Y%m%d-%H%M%S")
    os.makedirs(folder, mode=0o700)
    dump = ('MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --single-transaction --databases '
            "stepire_auth stepire_score stepire_group")
    jobs = {"mysql.sql": ["mysql-0", "--", "sh", "-c", dump],
            "mongo.archive": ["mongo-0", "--", "mongodump", "--quiet", "--archive", "--db",
                              "stepire_walks"]}
    for name, command in jobs.items():
        with open(f"{folder}/{name}", "wb") as file:
            subprocess.run(KUBECTL + ["exec"] + command, stdout=file, check=True)
        size = os.path.getsize(f"{folder}/{name}")
        if size < 1000:
            sys.exit(f"reservekopie {name} is te klein ({size} bytes): gestopt, niets gewist")
        print(f"   {folder}/{name}: {size // 1024} kB")
    return folder


def sql_time(value):
    return value.astimezone(timezone.utc).strftime("%Y-%m-%d %H:%M:%S.%f")


def rebuild_sql(me, real, dummy, demo, rivals):
    """Alle SQL om de stand van de speler gelijk te zetten met zijn echte wandelingen."""
    dummy_days = {w["day"] for w in dummy}
    rows = demo.sql(f"SELECT day, meters, COALESCE(points, 0) FROM player_day "
                    f"WHERE player_id = '{me}';", SCORE_DB)
    meters = {date.fromisoformat(r[0]): int(r[1]) for r in rows}
    out = []
    for day in dummy_days:
        same_day = [w for w in real if w["day"] == day]
        meters[day] = sum(w["distanceMeters"] for w in same_day)
        if same_day:
            total = sum(w["totalPoints"] for w in same_day)
            out.append(f"UPDATE player_day SET meters = {meters[day]}, points = {total} "
                       f"WHERE player_id = '{me}' AND day = '{day}';")
        else:
            out.append(f"DELETE FROM player_day WHERE player_id = '{me}' AND day = '{day}';")
    checked = demo.sql(f"SELECT checked_day FROM player_shield WHERE player_id = '{me}';", SCORE_DB)
    yesterday = datetime.now(BRUSSELS).date() - timedelta(days=1)
    known = checked and checked[0][0] != "NULL"
    last_day = date.fromisoformat(checked[0][0]) if known else yesterday
    points, reached, streak, shield, earned = replay(real, meters, last_day)

    current = {r[0]: int(r[1]) for r in demo.sql(
        f"SELECT street_id, points FROM street_score WHERE player_id = '{me}';", SCORE_DB)}
    for street, now in current.items():
        if street not in points:
            out.append(f"DELETE FROM street_score WHERE player_id = '{me}' "
                       f"AND street_id = '{street}';")
        elif points[street] < now:  # nooit méér geven dan er staat
            out.append(f"UPDATE street_score SET points = {points[street]}, reached_at = "
                       f"'{sql_time(reached[street])}' WHERE player_id = '{me}' "
                       f"AND street_id = '{street}';")
    ids = ",".join(f"'{s}'" for s in current)
    if ids:
        best = (f"SELECT s.*, ROW_NUMBER() OVER (PARTITION BY street_id ORDER BY points DESC, "
                f"reached_at) AS place FROM street_score s WHERE points > 0 "
                f"AND street_id IN ({ids})")
        out += [
            f"DELETE FROM street_owner WHERE street_id IN ({ids}) AND street_id NOT IN "
            f"(SELECT street_id FROM street_score WHERE points > 0);",
            f"UPDATE street_owner o JOIN ({best}) b ON b.street_id = o.street_id AND b.place = 1 "
            f"SET o.since = IF(o.player_id = b.player_id, o.since, UTC_TIMESTAMP(6)), "
            f"o.points = b.points, o.player_id = b.player_id;",
        ]

    gone = ",".join(f"'{w['walkId']}'" for w in dummy) or "''"
    out.append(f"DELETE FROM scored_walk WHERE player_id = '{me}' AND walk_id IN ({gone});")
    found = {(r[0], r[1]) for r in demo.sql(
        f"SELECT day, street_id FROM treasure WHERE player_id = '{me}' "
        f"AND found_at IS NOT NULL;", SCORE_DB)}
    walked = {(str(w["day"]), s["streetId"]) for w in real for s in w["streets"]}
    for day, street in found - walked:
        out.append(f"DELETE FROM treasure WHERE player_id = '{me}' AND day = '{day}' "
                   f"AND street_id = '{street}';")
    weather = [w.get("weatherBonus") for w in real if w["streets"]]
    full = sum(1 for w in real for s in w["streets"] if (s.get("coveragePercent") or 0) >= 90)
    group = sum(1 for w in real if w["streets"] and (w.get("groupMultiplier") or 1) > 1)
    golden = sum(1 for w in real if (w.get("breakdown") or {}).get("goldenPoints"))
    out += [
        f"UPDATE player_stats SET rain_walks = {weather.count('RAIN')}, "
        f"frost_walks = {weather.count('FROST')}, group_walks = {group}, full_streets = {full}, "
        f"treasures = {len(found & walked)}, golden_streets = LEAST(golden_streets, {golden}), "
        f"shields_earned = {earned} WHERE player_id = '{me}';",
        f"INSERT INTO player_shield (player_id, streak_days, has_shield, checked_day) VALUES "
        f"('{me}', {streak}, {int(shield)}, '{last_day}') ON DUPLICATE KEY UPDATE "
        f"streak_days = {streak}, has_shield = {int(shield)};",
    ]
    if not earned:
        out.append(f"DELETE FROM game_event WHERE player_id = '{me}' "
                   f"AND type IN ('SHIELD_EARNED', 'SHIELD_USED');")
    if rivals:
        out.append("DELETE FROM game_event WHERE other_player_id IN ("
                   + ",".join(f"'{r}'" for r in rivals) + ");")
    print(f"   punten nu {sum(current.values())} in {len(current)} straten; "
          f"echt {sum(min(points[s], current[s]) for s in current if s in points)} "
          f"in {sum(s in points for s in current)} straten")
    missing = sorted(set(points) - set(current))
    if missing:
        print(f"   let op: niet in street_score (blijft zo): {', '.join(missing)}")
    return out


def show(walks, dummy_ids):
    for w in walks:
        track = (w.get("track") or {}).get("coordinates") or [["?", "?"]]
        names = ", ".join(s["name"] for s in w["streets"][:3])
        print(f"{'DUMMY' if w['walkId'] in dummy_ids else 'echt?'} {w['walkId'][:8]} "
              f"{w['start'].astimezone(BRUSSELS):%d/%m %H:%M}-{w['end'].astimezone(BRUSSELS):%H:%M} "
              f"{w['distanceMeters']:5} m {w['totalPoints']:4} p raw {w.get('rawPointCount')} "
              f"{track[0][1]},{track[0][0]} | {w['name'][:28]} | {names[:60]}")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--email", required=True)
    parser.add_argument("--walks", default="", help="extra dummywandelingen (begin van de sleutel)")
    parser.add_argument("--apply", action="store_true", help="echt wissen")
    args = parser.parse_args()
    if not re.fullmatch(r"[^'\"\\\s]+@[^'\"\\\s]+", args.email):
        sys.exit("ongeldig e-mailadres")
    extra = [w for w in args.walks.split(",") if w]
    if any(not re.fullmatch(r"[0-9a-f-]{8,36}", w) for w in extra):
        sys.exit("ongeldige --walks (minstens 8 tekens van de sleutel)")
    demo = load_demo()
    row = demo.player_by_email(args.email)
    if not row:
        sys.exit("geen speler met dat e-mailadres")
    me = row[0]
    rivals = [r[0] for r in (demo.player_by_email(f"demo-{n.lower()}@example.com")
                             for n, _ in demo.RIVALS) if r]

    print("== Spelers ==")
    counts = {c["_id"]: c["n"] for c in mongo(
        "db.walk.aggregate([{$group: {_id: '$playerId', n: {$sum: 1}}}])"
        ".forEach(r => print(JSON.stringify(r)))")}
    for player, name, created in demo.sql("SELECT player_id, player_name, email FROM player;"):
        kind = "NEP" if player in rivals else "speler"
        print(f"{kind:6} {name}: {counts.get(player, 0)} wandelingen"
              + ("  <- deze speler" if player == me else "")
              + ("  (example.com)" if created.endswith("@example.com") else ""))
    print("== Groepen ==")
    for name, owner in demo.sql("SELECT name, owner_id FROM walk_group;", "stepire_group"):
        print(f"{'NEP' if owner in rivals else 'echt?':6} {name}")

    names = {w[3] for w in demo.MY_WALKS} | {demo.WEATHER_WALK[0], demo.STORY_WALK[0]}
    walks = walks_of(me)
    for key in extra:
        if sum(w["walkId"].startswith(key) for w in walks) != 1:
            sys.exit(f"--walks {key}: niet precies één wandeling")
    dummy = [w for w in walks
             if w["name"] in names or any(w["walkId"].startswith(k) for k in extra)]
    dummy_ids = {w["walkId"] for w in dummy}
    real = [w for w in walks if w["walkId"] not in dummy_ids]
    print(f"== Wandelingen: {len(real)} blijven, {len(dummy)} weg ==")
    show(walks, dummy_ids)
    print("== Punten ==")
    statements = rebuild_sql(me, real, dummy, demo, rivals)
    if not args.apply:
        print("Enkel getoond, niets gewijzigd.")
        return

    print("== Reservekopie ==")
    folder = backup()
    with open(f"{folder}/punten.sql", "w", encoding="utf-8") as file:
        file.write("\n".join(statements))  # loopt er iets mis, dan is dit met de hand te draaien
    print("== Wissen ==")
    urls = {s: demo.base_url(s) for s in ("auth-service", "walk-service")}
    demo.remove(urls, me)
    demo.remove_demo_birthday()
    for walk in dummy:
        if walk["name"] not in names:
            status, _ = demo.call(
                "DELETE", f"{urls['walk-service']}/api/walks/{walk['walkId']}", player=me)
            print(f"   {walk['walkId'][:8]} {walk['name']}: {status}")
    demo.sql("START TRANSACTION;\n" + "\n".join(statements) + "\nCOMMIT;", SCORE_DB)
    subprocess.run(KUBECTL + ["exec", "deploy/redis", "--", "sh", "-c",
                              "redis-cli --scan --pattern 'ranking:*' | xargs -r redis-cli del"],
                   capture_output=True, check=True)
    print("== Na het opkuisen ==")
    show(walks_of(me), set())
    print(demo.sql(f"SELECT COUNT(*), SUM(points) FROM street_score WHERE player_id = '{me}';",
                   SCORE_DB),
          demo.sql(f"SELECT COUNT(*) FROM street_owner WHERE player_id = '{me}';", SCORE_DB))


if __name__ == "__main__":
    main()
