# DevOps
## What DevOps is
Development and operations share responsibility, using automation to release often and safely.
- Fast feedback loops
- Infrastructure and process kept as code
- Measure: deploy frequency, lead time, failure rate, recovery time

## CI vs CD
Continuous integration builds and tests every change; delivery keeps it releasable; deployment releases it automatically.
- Small merges reduce conflicts
- A pipeline stops on the first failure
- Build once, promote the same artifact

## Git: merge vs rebase
Merge keeps history as it happened; rebase replays commits to make it linear.
- Do not rebase commits others already use
- revert adds an undoing commit; reset moves the branch
- cherry-pick copies one commit

## Containers vs virtual machines
Containers share the host kernel and are light; VMs each run a full guest OS and isolate more strongly.
- Namespaces isolate, cgroups limit resources
- Containers start in seconds or less
- VMs can run a different operating system

## Docker image, container, Dockerfile
A Dockerfile builds a layered image; a container is a running instance of it.
- Layers are cached, so order steps from stable to changing
- Multi-stage builds shrink images
- Volumes keep data beyond the container

## Kubernetes core objects
A Pod runs containers, a Deployment manages replicas, a Service gives them a stable address.
- ConfigMap and Secret hold configuration
- Ingress routes external HTTP
- Controllers drive actual state toward desired state

## Kubernetes health probes
Liveness restarts a stuck container; readiness holds traffic until it can serve.
- Startup probe protects slow starters
- Requests guide scheduling, limits cap usage
- Autoscaling adds pods under load

## Deployment strategies
Rolling replaces gradually, blue-green switches environments, canary exposes a few users first.
- Blue-green gives quick rollback but doubles resources
- Canary needs good metrics
- Feature flags separate deploy from release

## Infrastructure as code
Describe infrastructure in files so it is repeatable and reviewable.
- Declarative tools like Terraform plan changes before applying
- State must be stored safely
- Manual edits cause drift

## Monitoring, logging and tracing
Metrics show that something is wrong, logs show what happened, traces show where across services.
- Latency, traffic, errors, saturation are the golden signals
- Alert on symptoms users feel
- Define SLIs and SLOs

## Linux commands to know
Be able to inspect processes, files, ports and logs from a shell.
- ps, top, kill
- grep, find, tail -f
- chmod, chown
- ss, curl, df, du

## Linux permissions
Read, write and execute for owner, group and others, often written as octal.
- 755: owner all, others read and execute
- 644: owner read and write, others read
- Run services with the least privilege

## Secrets management
Never commit credentials; inject them at run time from a protected store.
- Rotate regularly and revoke on leak
- Removing from the latest commit does not remove from history
- Give each service only the access it needs
