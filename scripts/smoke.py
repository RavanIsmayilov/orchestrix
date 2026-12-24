#!/usr/bin/env python3
"""Run a small workflow through the API: scripts/smoke.py [URL]. Uses only the standard library."""

import json
import sys
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor

URL = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080").rstrip("/")


def call(method, path, body=None, **headers):
    request = urllib.request.Request(
        URL + path,
        method=method,
        data=None if body is None else json.dumps(body).encode(),
        headers={"Content-Type": "application/json", **{k.replace("_", "-"): v for k, v in headers.items()}},
    )
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            text = response.read()
    except urllib.error.HTTPError as error:
        sys.exit(f"FAIL  {method} {path}: {error.code} {error.read().decode()[:300]}")
    return json.loads(text) if text else None


def main():
    name = "smoke-" + uuid.uuid4().hex[:8]
    login = {"email": f"{name}@example.com", "password": uuid.uuid4().hex}
    call("POST", "/api/v1/auth/register", login | {"fullName": name})
    token = call("POST", "/api/v1/auth/login", login)["accessToken"]
    call("POST", "/api/v1/tenants", {"name": name, "slug": name}, Authorization=f"Bearer {token}")
    # The first token was issued before the tenant existed.
    user = {"Authorization": "Bearer " + call("POST", "/api/v1/auth/login", login)["accessToken"]}
    print("ok    register, log in and create a tenant")

    task = {"taskType": "demo", "queue": name}
    graph = {
        "tasks": [
            task | {"taskKey": "left"},
            task | {"taskKey": "right"},
            task | {"taskKey": "join", "dependsOn": ["left", "right"]},
        ]
    }
    workflow = call("POST", "/api/v1/workflows", {"name": name, "key": name, "graph": graph}, **user)
    path = f"/api/v1/workflows/{workflow['id']}"
    call("POST", path + "/versions/publish", **user)
    worker = call("POST", "/api/v1/workers", {"name": name, "queues": [name], "maxConcurrency": 10}, **user)
    key = call("POST", f"/api/v1/workers/{worker['id']}/api-keys", {"name": name}, **user)["rawKey"]
    execution = call("POST", path + "/executions", {"input": {}}, Idempotency_Key=name, **user)

    def finish(claimed):
        tasks = f"/api/v1/worker-protocol/tasks/{claimed['taskExecutionId']}"
        lease = {"leaseToken": claimed["leaseToken"]}
        call("POST", tasks + "/start", lease, X_Api_Key=key)
        call("POST", tasks + "/complete", lease | {"completionId": uuid.uuid4().hex, "output": {}}, X_Api_Key=key)
        return claimed["taskKey"]

    done = []
    deadline = time.time() + 30
    while len(done) < 3 and time.time() < deadline:
        claimed = call("POST", "/api/v1/worker-protocol/tasks/claim", {"queues": [name], "maxTasks": 5}, X_Api_Key=key)
        with ThreadPoolExecutor() as pool:
            done += pool.map(finish, claimed)
        time.sleep(0.2)
    status = call("GET", f"{path}/executions/{execution['id']}", **user)["status"]
    if status != "SUCCEEDED" or done[-1] != "join":
        sys.exit(f"FAIL  the workflow is {status} after {done}")
    print("ok    a worker ran the workflow: " + ", ".join(done))


main()
