#!/usr/bin/env python3
"""Say why pods of a namespace do not work: scripts/diagnose.py NAMESPACE [--context NAME]

It only reads. The exit code is 1 when it finds a problem. docs/kubernetes.md explains each cause.
"""

import argparse
import json
import re
import subprocess
import sys

NEXT_STEP = {
    "IMAGE": "check the tag in deploy/environments, that the image was published, and the access to the registry",
    "CONFIG": "create the missing secret or key, or fix secretName",
    "SCHEDULING": "lower the requests, or add a node",
    "MEMORY": "raise the memory limit. If memory grows again, take a heap dump before the next restart",
    "CRASH": "fix the cause above. If it began with a release, revert that commit",
    "PROBE": "read the events and the log: the app runs, but its probe fails",
}


def kubectl(*args):
    result = subprocess.run(["kubectl", *BASE, *args], capture_output=True, text=True, timeout=30)
    return result.stdout if result.returncode == 0 else ""


def root_cause(pod, container):
    """The last 'Caused by' or 'Reason' of a Java error, or else the last line of the log."""
    log = kubectl("logs", pod, "-c", container, "--previous", "--tail=400") or kubectl(
        "logs", pod, "-c", container, "--tail=400"
    )
    causes = re.findall(r"^(?:Caused by| *Reason): (.+)", log, re.MULTILINE)
    lines = [line for line in log.splitlines() if line.strip()]
    return (causes or lines or ["the log is not available"])[-1].strip()[:300]


def check(pod):
    """Return (cause, detail) for a pod that does not work, or None."""
    name, status = pod["metadata"]["name"], pod["status"]
    if status["phase"] == "Succeeded" or "deletionTimestamp" in pod["metadata"]:
        return None
    for condition in status.get("conditions", []):
        if condition["type"] == "PodScheduled" and condition["status"] == "False":
            return "SCHEDULING", condition.get("message", "")
    for container in status.get("initContainerStatuses", []) + status.get("containerStatuses", []):
        waiting = container["state"].get("waiting", {})
        reason = waiting.get("reason", "")
        ended = container["state"].get("terminated") or container.get("lastState", {}).get("terminated") or {}
        if reason in ("ErrImagePull", "ImagePullBackOff", "InvalidImageName"):
            return "IMAGE", f"cannot pull {container['image']}"
        if reason == "CreateContainerConfigError":
            return "CONFIG", waiting.get("message", "")
        if container["ready"]:
            continue
        if ended.get("reason") == "OOMKilled":
            limits = next(c for c in pod["spec"]["containers"] if c["name"] == container["name"])["resources"]
            return "MEMORY", f"killed at the limit of {limits.get('limits', {}).get('memory')}"
        if ended.get("exitCode"):
            count, code = container["restartCount"], ended["exitCode"]
            return "CRASH", f"exit code {code}, {count} restarts: {root_cause(name, container['name'])}"
        if container["state"].get("running"):
            return "PROBE", "the container runs but is not ready"
    return None


parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("namespace")
parser.add_argument("--context")
options = parser.parse_args()
BASE = ["--namespace", options.namespace] + (["--context", options.context] if options.context else [])

pods = json.loads(kubectl("get", "pods", "-o", "json") or sys.exit("cannot read the pods: check the context and access"))
problems = 0
for item in pods["items"]:
    if found := check(item):
        problems += 1
        cause, detail = found
        print(f"{cause:<11}{item['metadata']['name']}\n    {detail}\n    next: {NEXT_STEP[cause]}")
print(f"{len(pods['items'])} pods, {problems} with a problem")
sys.exit(1 if problems else 0)
