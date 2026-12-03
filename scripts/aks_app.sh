#!/bin/bash
# Runs inside AKS with "az aks command invoke": installs the application. Usage: aks_app.sh OWNER TAG
# Needs ghcr.yaml, a pull Secret named ghcr, next to the helm directory.
set -eo pipefail
kubectl -n padel-league apply -f ghcr.yaml >/dev/null
kubectl -n padel-league patch serviceaccount default -p '{"imagePullSecrets":[{"name":"ghcr"}]}' >/dev/null
helm upgrade --install padel helm/padel-league -n padel-league --set database.existingSecret=padel-db \
  --set backend.image=ghcr.io/$1/padel-league-backend:$2 --set frontend.image=ghcr.io/$1/padel-league-frontend:$2 \
  --set telemetry.enabled=true --set telemetry.endpoint=http://observability-collector.observability.svc:4318 \
  --atomic --timeout 8m | grep STATUS
kubectl -n padel-league get pods
kubectl -n traefik get svc traefik
