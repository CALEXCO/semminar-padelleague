#!/bin/bash
# Runs inside AKS with "az aks command invoke": installs Traefik and observability.
set -eo pipefail
helm upgrade --install traefik traefik --repo https://traefik.github.io/charts --version 43.0.0 -n traefik --create-namespace --set ingressClass.isDefaultClass=false --wait --timeout 5m | grep STATUS
for n in padel-league observability; do kubectl create namespace $n --dry-run=client -o yaml | kubectl apply -f - >/dev/null; kubectl label namespace $n pod-security.kubernetes.io/enforce=restricted --overwrite >/dev/null; done
kubectl -n padel-league get secret padel-db >/dev/null 2>&1 || head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n' | kubectl -n padel-league create secret generic padel-db --from-file=password=/dev/stdin
kubectl -n observability get secret grafana-admin >/dev/null 2>&1 || head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n' | kubectl -n observability create secret generic grafana-admin --from-file=password=/dev/stdin
helm upgrade --install observability helm/observability -n observability --set grafana.existingSecret=grafana-admin --atomic --timeout 8m | grep STATUS
kubectl get pods -A --no-headers | grep -E 'traefik|observability ' | awk '{print $1,$2,$3,$4,$5}'
kubectl get pvc -A --no-headers | awk '{print $2,$3,$6}'; kubectl -n traefik get svc traefik --no-headers | awk '{print $2,$4}'
