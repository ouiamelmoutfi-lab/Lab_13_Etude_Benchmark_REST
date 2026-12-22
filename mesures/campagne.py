#!/usr/bin/env python3
from argparse import ArgumentParser
from collections import defaultdict
from pathlib import Path
from urllib.request import urlopen, Request
from urllib.error import URLError
import csv
import json
import math
import os
import signal
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
MESURES = ROOT / "mesures"
VARIANTES = {"A": "variante-a-jersey", "C": "variante-c-mvc", "D": "variante-d-data-rest"}
SCENARIOS = {
    "read-heavy": ((50, 100, 200), 600),
    "join-filter": ((60, 120), 480),
    "mixed": ((50, 100), 600),
    "heavy-body": ((30, 60), 480),
}
PORT = 8093
METRICS_PORT = 8193
ENV = os.environ.copy()

def stop(process):
    if process.poll() is None:
        process.terminate()
        try:
            process.wait(timeout=12)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()

def health(process):
    for _ in range(70):
        if process.poll() is not None:
            raise RuntimeError("La variante s’est arrêtée. Consulter son journal.")
        try:
            with urlopen(f"http://127.0.0.1:{METRICS_PORT}/actuator/health", timeout=1) as response:
                if json.load(response)["status"] == "UP":
                    return
        except (URLError, TimeoutError):
            pass
        time.sleep(0.5)
    raise RuntimeError("La variante n’est pas prête sur son port de gestion.")

def request(path, verb="GET", payload=None):
    req = Request(f"http://127.0.0.1:{PORT}{path}", method=verb,
                  data=json.dumps(payload).encode() if payload else None,
                  headers={"Content-Type": "application/json"})
    with urlopen(req, timeout=12) as result:
        return result.status, result.read()

def preflight():
    for path in ("/items?page=0&size=50&sort=id", "/items?categoryId=1&page=0&size=50",
                 "/categories/1/items?page=0&size=50", "/categories?page=0&size=50", "/items/1"):
        status, data = request(path)
        assert status == 200 and data, path
    form = {"sku": "PREFLIGHT-LAB", "name": "Test API", "stock": 1, "price": 35,
            "category": f"http://127.0.0.1:{PORT}/categories/1"}
    status, data = request("/items", "POST", form)
    assert status == 201, (status, data)
    new_id = json.loads(data)["id"]
    form["price"] = 36
    assert request(f"/items/{new_id}", "PUT", form)[0] == 200
    assert request(f"/items/{new_id}", "DELETE")[0] == 204

def seed():
    with (ROOT / "donnees" / "jeu.sql").open("rb") as data:
        subprocess.run(["podman", "exec", "-i", "mliaedu-etudes-postgres", "psql",
                        "-q", "-v", "ON_ERROR_STOP=1", "-U", "lab", "-d", "benchmark"],
                       stdin=data, check=True)

def summary(jtl, seconds):
    groups = defaultdict(lambda: ([], []))
    with jtl.open() as file:
        for row in csv.DictReader(file):
            label = row["label"]
            for key in ("TOTAL", label):
                times, errors = groups[key]
                times.append(int(row["elapsed"]))
                if row["success"] != "true":
                    errors.append(row["responseCode"])
    if not groups:
        raise RuntimeError(f"Aucun échantillon JMeter dans {jtl.name}")
    for label, (times, errors) in groups.items():
        samples = sorted(times)
        index = lambda share: max(0, math.ceil(share * len(samples)) - 1)
        yield (label, len(samples), round(len(samples) / seconds, 2),
               *(samples[index(p)] for p in (0.5, 0.95, 0.99)),
               round(100 * len(errors) / len(samples), 2),
               ",".join(f"{code}:{errors.count(code)}" for code in sorted(set(errors))))

def run(args):
    java = str(Path(ENV["JAVA_HOME"]) / "bin" / "java") if "JAVA_HOME" in ENV else "java"
    jmeter = ENV.get("JMETER", "jmeter")
    report = MESURES / "resultats" / args.nom
    report.mkdir(parents=True, exist_ok=False)
    with (report / "synthese.csv").open("w", newline="", buffering=1) as outf:
        writer = csv.writer(outf)
        writer.writerow(("variante", "scenario", "threads", "ramp_up_s", "mesure_s", "operation",
                         "requêtes", "rps", "p50_ms", "p95_ms", "p99_ms", "erreurs_pct", "statuts"))
        for key in args.variantes:
            module = VARIANTES[key]
            seed()
            with (report / f"{key}.log").open("w") as log:
                process = subprocess.Popen([java, "-Xms256m", "-Xmx1g", "-XX:ActiveProcessorCount=4",
                    "-jar", str(ROOT / module / "target" / f"{module}-1.0.0.jar"),
                    f"--server.port={PORT}", f"--management.server.port={METRICS_PORT}"],
                    stdout=log, stderr=subprocess.STDOUT, env=ENV)
                try:
                    health(process)
                    preflight()
                    print(f"{key} {module} — contrat CRUD vérifié", flush=True)
                    for scenario, (levels, full_seconds) in SCENARIOS.items():
                        if scenario not in args.scenarios:
                            continue
                        if args.complet:
                            combos = [(level, 60, full_seconds) for level in levels]
                        elif args.paliers_locaux:
                            combos = [(level, 3, 8) for level in levels]
                        else:
                            combos = [(10, 2, 10)]
                        for concurrency, ramp, seconds in combos:
                            if scenario in {"mixed", "heavy-body"}:
                                seed()
                            basename = f"{key}-{scenario}-{concurrency}"
                            jtl = report / f"{basename}.jtl"
                            command = [jmeter, "-n", "-t", str(MESURES / f"{scenario}.jmx"), "-l", str(jtl),
                                "-j", str(report / f"{basename}-jmeter.log"), f"-Jport={PORT}", f"-Jthreads={concurrency}",
                                f"-Jramp={ramp}", f"-Jduration={seconds + ramp}", f"-Jids={MESURES / 'identifiants.csv'}",
                                f"-Japplication=rest-{key}", f"-Jrun={basename}",
                                f"-Jinflux_token={ENV.get('INFLUX_TOKEN', '')}"]
                            subprocess.run(command, check=True, cwd=MESURES, env=ENV)
                            # JMeter stocke le démarrage de chaque requête en millisecondes.
                            with jtl.open() as file:
                                reader = csv.DictReader(file)
                                begin = int(next(reader)["timeStamp"])
                            trimmed = jtl.with_name(basename + "-palier.csv")
                            with jtl.open() as source, trimmed.open("w", newline="") as target:
                                reader = csv.DictReader(source)
                                data = csv.DictWriter(target, fieldnames=reader.fieldnames)
                                data.writeheader()
                                data.writerows(sample for sample in reader if int(sample["timeStamp"]) >= begin + 1000 * ramp)
                            for line in summary(trimmed, seconds):
                                writer.writerow((key, scenario, concurrency, ramp, seconds, *line))
                            with urlopen(f"http://127.0.0.1:{METRICS_PORT}/actuator/prometheus", timeout=8) as metrics:
                                (report / f"{basename}-jvm.prom").write_bytes(metrics.read())
                finally:
                    stop(process)
    print(report / "synthese.csv", flush=True)

if __name__ == "__main__":
    parser = ArgumentParser()
    parser.add_argument("nom")
    parser.add_argument("--complet", action="store_true", help="paliers, ramp-up et durées du sujet")
    parser.add_argument("--paliers-locaux", action="store_true", help="Tous les paliers, avec des mesures locales courtes")
    parser.add_argument("--variantes", nargs="+", choices=tuple(VARIANTES), default=tuple(VARIANTES))
    parser.add_argument("--scenarios", nargs="+", choices=tuple(SCENARIOS), default=tuple(SCENARIOS))
    args = parser.parse_args()
    signal.signal(signal.SIGTERM, lambda signum, frame: (_ for _ in ()).throw(KeyboardInterrupt()))
    run(args)
