# Kubernetes guide

## Environments

| | Test | Production |
| --- | --- | --- |
| Settings | [test.yaml](../deploy/environments/test.yaml) | [prod.yaml](../deploy/environments/prod.yaml) |
| Deployed by Argo CD | On every change in `main`; manual changes are undone | When a person syncs `orchestrix-prod` |
| Pods | 1 | 2 to 5, by CPU use |

Each namespace needs a secret named `orchestrix` with `DB_PASSWORD`, `RABBITMQ_PASSWORD`, `REDIS_PASSWORD` and `JWT_SECRET`. It is not in Git. `scripts/lab.sh` creates random ones for the local cluster.

## Release

1. Set the version in `pom.xml`, merge it, and push the tag: `git tag v1.2.0 && git push origin v1.2.0`. The release workflow publishes the image. After the first release, make the package public in its GitHub settings, or give the cluster a pull secret.
2. Set the tag in `deploy/environments/test.yaml` in a pull request. Argo CD deploys it to test.
3. Run `python3 scripts/smoke.py` against test.
4. Run `scripts/promote.sh`, merge the change, and sync `orchestrix-prod`.

To roll back, revert the commit from step 4 and sync again. A rollback does not undo a database migration, so a migration must also work with the previous version: add a column in one release, and remove the old one in a later release.

## Why a rollout loses no requests

- A new pod gets traffic only after `/readyz` answers, and no old pod stops before that.
- An old pod waits 5 seconds before it stops, until the ingress no longer uses it. Then it finishes open requests.
- Scheduled jobs hold a lock in PostgreSQL, so two pods never run the same one at once.

`scripts/lab.sh rollout` sends requests during a restart and fails if one of them fails.

## When a pod fails

```bash
scripts/diagnose.py orchestrix-prod
```

It reads the pods and logs, and prints a cause:

| Cause | What Kubernetes shows | Usual reason |
| --- | --- | --- |
| `IMAGE` | `ImagePullBackOff` | The tag was not published, or the cluster may not read the registry |
| `CONFIG` | `CreateContainerConfigError` | The secret is missing in this namespace |
| `SCHEDULING` | `Pending` | The requests are larger than the free space on any node |
| `MEMORY` | `OOMKilled`, exit code 137 | The limit is too low, or memory leaks |
| `CRASH` | `CrashLoopBackOff` | The database refuses the password, or a migration fails |
| `PROBE` | `Running`, `0/1` ready | The app hangs or starts too slowly |

`scripts/lab.sh failures` creates the first five on purpose, to practise.

The next commands to try:

```bash
kubectl describe pod POD                      # events, newest last
kubectl logs POD --previous                   # the log from before the restart
kubectl get events --sort-by=.lastTimestamp
kubectl rollout history deployment/orchestrix
```

All pods run, but requests fail:

| Check | Command |
| --- | --- |
| Does the service have pods? | `kubectl get endpointslices -l kubernetes.io/service-name=orchestrix` |
| Does the app answer without the ingress? | `kubectl port-forward service/orchestrix 8080:80`, then `curl localhost:8080/readyz` |
| Do the database, Redis and RabbitMQ work? | `kubectl port-forward service/orchestrix 8081`, then `curl localhost:8081/actuator/health` |

## Metrics to watch

| Metric on port 8081 | Meaning when it grows |
| --- | --- |
| `orchestrix_outbox_backlog` | Events do not reach RabbitMQ |
| `orchestrix_queue_ready_depth` | Too few workers for the tasks |
| `orchestrix_tasks_lease_expirations_total` | Workers die or hang during tasks |
| `orchestrix_tasks_dead_lettered_total` | Tasks fail for good and need a person |

Every pod reports the first two for the whole database, so use `max()`, not `sum()`.
