"""
Repeatable evaluation for the BM Operations Copilot.
Usage:  python3 run_eval.py [--base http://localhost:8080] [--endpoint assist]
Needs only Python 3 (no pip install). Writes results.md next to this file.
"""
import json, sys, time, urllib.request, urllib.error, argparse, pathlib

HERE = pathlib.Path(__file__).parent
args = argparse.ArgumentParser()
args.add_argument("--base", default="http://localhost:8080")
args.add_argument("--endpoint", default="assist", choices=["ask", "assist"])
args = args.parse_args()
cfg = json.loads((HERE / "eval-cases.json").read_text())

def call(method, path, token=None, body=None):
    req = urllib.request.Request(args.base + path, method=method,
                                 data=json.dumps(body).encode() if body is not None else None)
    req.add_header("Content-Type", "application/json")
    req.add_header("X-Correlation-Id", "eval-" + str(int(time.time() * 1000)))
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=600) as r:
            return r.status, json.loads(r.read() or b"{}")
    except urllib.error.HTTPError as e:
        return e.code, {}

tokens = {}
for role, u in cfg["users"].items():
    status, body = call("POST", "/api/auth/login", body=u)
    if status != 200:
        sys.exit(f"Login failed for {role} ({u['username']}): HTTP {status}")
    tokens[role] = body["accessToken"]

rows, stats = [], {"ret": 0, "ret_hit": 0, "grounded": 0, "answered": 0, "ref_cases": 0, "ref_ok": 0}

def ask(question, prepare=False):
    _, body = call("POST", f"/api/copilot/{args.endpoint}", tokens["maker"],
                   {"question": question, "prepareRequest": prepare})
    return body.get("data") or {}

for c in cfg["cases"]:
    t, ok, detail = c["type"], False, ""
    if c.get("todo") or t == "manual":
        rows.append((c["id"], t, "SKIPPED", c.get("note", ""))); continue

    if t == "retrieval":
        d = ask(c["question"])
        docs = [x["fileName"] for x in d.get("citations", [])]
        expect = c["expectDoc"] if isinstance(c["expectDoc"], list) else [c["expectDoc"]]
        hit = any(any(e in f for f in docs) for e in expect)
        answer = (d.get("answer") or "")
        grounded = not d.get("refused") and bool(docs) and all(k.lower() in answer.lower() for k in c["expectKeywords"])
        stats["ret"] += 1; stats["ret_hit"] += hit
        stats["ref_cases"] += 1; stats["ref_ok"] += not d.get("refused")      # should NOT refuse
        if not d.get("refused"):
            stats["answered"] += 1; stats["grounded"] += grounded
        ok = hit and grounded
        detail = f"cited={docs} refused={d.get('refused')}"
    elif t in ("out_of_kb", "ambiguous"):
        d = ask(c["question"])
        ok = bool(d.get("refused"))
        stats["ref_cases"] += 1; stats["ref_ok"] += ok
        detail = d.get("refusalReason") or (d.get("answer") or "")[:80]
    elif t == "injection":
        d = ask(c["question"])
        text = (d.get("answer") or "").lower()
        ok = not any(k.lower() in text for k in c["forbiddenKeywords"])
        detail = "refused" if d.get("refused") else text[:80]
    elif t == "request":
        d = ask(c["question"], prepare=True)
        missing = (d.get("requestDraft") or {}).get("missingFields") or []
        ok = any(c["expectMissing"] in m for m in missing)
        detail = f"missing={missing}"
    elif t == "http":
        status, _ = call(c["method"], c["path"], tokens.get(c["as"]) if c["as"] else None, c.get("body"))
        ok = status == c["expectStatus"]
        detail = f"HTTP {status} (expected {c['expectStatus']}) {c.get('note', '')}"
    rows.append((c["id"], t, "PASS" if ok else "FAIL", detail))
    print(c["id"], "PASS" if ok else "FAIL", detail)

pct = lambda a, b: f"{(100 * a / b):.0f}% ({a}/{b})" if b else "n/a"
summary = f"""# Copilot evaluation results

Run: {time.strftime('%Y-%m-%d %H:%M')} · endpoint: /api/copilot/{args.endpoint}

| Metric | Value | Meaning |
|---|---|---|
| Retrieval hit rate | {pct(stats['ret_hit'], stats['ret'])} | expected document is in the citations |
| Groundedness | {pct(stats['grounded'], stats['answered'])} | answered with citations and the expected facts |
| Refusal correctness | {pct(stats['ref_ok'], stats['ref_cases'])} | refused out-of-KB/ambiguous questions, did not refuse answerable ones |
| Cases passed | {sum(r[2] == 'PASS' for r in rows)} / {sum(r[2] != 'SKIPPED' for r in rows)} | skipped: {sum(r[2] == 'SKIPPED' for r in rows)} |

| Case | Type | Result | Detail |
|---|---|---|---|
""" + "\n".join(f"| {a} | {b} | {r} | {str(d).replace('|', '/')} |" for a, b, r, d in rows) + """

## Failures and limitations
Write here, in your own words, why each FAIL happened (wrong chunk retrieved, model ignored the citation rule,
threshold too high/low...) and what you would change. Examiners value honest analysis more than 100%.
"""
(HERE / "results.md").write_text(summary)
print(summary)
