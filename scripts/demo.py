#!/usr/bin/env python3

import json
import random
import sys
import threading
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor

URL = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080").rstrip("/")
ACCOUNT = {"email": "demo@orchestrix.dev", "password": "orchestrix-demo"}
WORKERS = {
    "orders-1": ["orders"],
    "payments-1": ["payments"],
    "warehouse-1": ["warehouse"],
    "warehouse-2": ["warehouse"],
    "shipping-1": ["shipping"],
}
COURIER_FAILURE_RATE = 0.65
CONFLICT_RETRIES = 4
SECONDS_BETWEEN_EXECUTIONS = 45


def call(method, path, body=None, **headers):
    request = urllib.request.Request(
        URL + "/api/v1" + path,
        method=method,
        data=None if body is None else json.dumps(body).encode(),
        headers={"Content-Type": "application/json", **{k.replace("_", "-"): v for k, v in headers.items()}},
    )
    for remaining in reversed(range(CONFLICT_RETRIES + 1)):
        try:
            with urllib.request.urlopen(request, timeout=20) as response:
                text = response.read()
            return json.loads(text) if text else None
        except urllib.error.HTTPError as error:
            if error.code != 409 or not remaining:
                raise
            time.sleep(0.2)


def task(key, queue, *depends_on, attempts=3, delay=4, **options):
    retry = {
        "maxAttempts": attempts,
        "initialDelaySeconds": delay,
        "multiplier": 1.5,
        "maximumDelaySeconds": 60,
        "jitterFactor": 0.2,
    }
    return {"taskKey": key, "taskType": "demo", "queue": queue, "dependsOn": depends_on, "retryPolicy": retry} | options


WORKFLOWS = {
    "Order fulfilment": (
        "From a paid order to a parcel at the door",
        [
            task("validate-order", "orders"),
            task("reserve-stock", "warehouse", "validate-order"),
            task("charge-card", "payments", "validate-order"),
            task("pack-order", "warehouse", "reserve-stock"),
            task("send-invoice", "orders", "charge-card"),
            task("book-courier", "shipping", "charge-card", attempts=3),
            task("notify-customer", "orders", "pack-order", "book-courier"),
        ],
    ),
    "Refund payment": (
        "Gives the money back and takes the stock in again",
        [
            task("check-refund", "orders"),
            task("return-stock", "warehouse", "check-refund"),
            task("refund-card", "payments", "check-refund"),
            task("mail-receipt", "orders", "refund-card", "return-stock"),
        ],
    ),
    "Nightly report": (
        "Collects the sales of the day for the finance team",
        [
            task("export-orders", "orders"),
            task("export-payments", "payments"),
            task("render-report", "orders", "export-orders", "export-payments"),
            task("mail-report", "orders", "render-report"),
        ],
    ),
}


def log_in():
    session = call("POST", "/auth/login", ACCOUNT)
    return {"Authorization": "Bearer " + session["accessToken"]}


def create_account():
    call("POST", "/auth/register", ACCOUNT | {"fullName": "Demo"})
    call("POST", "/tenants", {"name": "Northwind Shop", "slug": "northwind-" + uuid.uuid4().hex[:6]}, **log_in())


def create_workflows(user):
    created = {workflow["name"]: workflow["id"] for workflow in call("GET", "/workflows", **user)["content"]}
    for name, (description, tasks) in WORKFLOWS.items():
        if name in created:
            continue
        body = {"name": name, "key": name.lower().replace(" ", "-"), "description": description, "graph": {"tasks": tasks}}
        created[name] = call("POST", "/workflows", body, **user)["id"]
        call("POST", f"/workflows/{created[name]}/versions/publish", **user)
        if name == "Nightly report":
            schedule = {"name": "Every night", "workflowDefinitionId": created[name], "scheduleType": "CRON"}
            call("POST", "/schedules", schedule | {"cronExpression": "0 2 * * *", "timezone": "Asia/Baku"}, **user)
    return created


def connect_worker(user, name, queues):
    known = {worker["name"]: worker["id"] for worker in call("GET", "/workers", **user)}
    registration = {"name": name, "queues": queues, "maxConcurrency": 4}
    worker_id = known.get(name) or call("POST", "/workers", registration, **user)["id"]
    return call("POST", f"/workers/{worker_id}/api-keys", {"name": name}, **user)["rawKey"]


def run_task(key, claimed):
    path = f"/worker-protocol/tasks/{claimed['taskExecutionId']}"
    lease = {"leaseToken": claimed["leaseToken"]}
    completion = lease | {"completionId": uuid.uuid4().hex}
    call("POST", path + "/start", lease, X_Api_Key=key)
    time.sleep(random.uniform(8, 14) if claimed["taskKey"] == "pack-order" else random.uniform(0.6, 3))
    if claimed["taskKey"] == "book-courier" and random.random() < COURIER_FAILURE_RATE:
        failure = {"errorCode": "COURIER_TIMEOUT", "errorMessage": "Courier API timed out"}
        call("POST", path + "/fail", completion | failure, X_Api_Key=key)
    else:
        call("POST", path + "/complete", completion | {"output": {"ok": True}}, X_Api_Key=key)


def run_worker(key, queues):
    with ThreadPoolExecutor(4) as pool:
        while True:
            try:
                call("POST", "/worker-protocol/heartbeat", X_Api_Key=key)
                for claimed in call("POST", "/worker-protocol/tasks/claim", {"queues": queues, "maxTasks": 4}, X_Api_Key=key):
                    pool.submit(run_task, key, claimed)
            except urllib.error.URLError as error:
                print("retry", error)
            time.sleep(1.5)


def start_execution(workflow_id):
    order = {"input": {"orderId": random.randint(10_000, 99_999)}}
    call("POST", f"/workflows/{workflow_id}/executions", order, Idempotency_Key=uuid.uuid4().hex, **log_in())


def main():
    try:
        user = log_in()
    except urllib.error.HTTPError:
        create_account()
        user = log_in()
    workflows = create_workflows(user)
    for name, queues in WORKERS.items():
        key = connect_worker(user, name, queues)
        threading.Thread(target=run_worker, args=(key, queues), daemon=True).start()
    print(f"Sign in with {ACCOUNT['email']} and {ACCOUNT['password']}. Stop with Ctrl+C.", flush=True)
    while True:
        start_execution(workflows["Order fulfilment"])
        if random.random() < 0.4:
            start_execution(workflows[random.choice(["Refund payment", "Nightly report"])])
        time.sleep(SECONDS_BETWEEN_EXECUTIONS)


try:
    main()
except KeyboardInterrupt:
    print()
