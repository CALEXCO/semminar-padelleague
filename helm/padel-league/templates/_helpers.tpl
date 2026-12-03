{{/* Call with (dict "root" $ "component" "backend"). */}}
{{- define "padel.name" -}}
{{ printf "%s-%s" .root.Release.Name .component | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "padel.selector" -}}
app.kubernetes.io/name: padel-league
app.kubernetes.io/instance: {{ .root.Release.Name }}
app.kubernetes.io/component: {{ .component }}
{{- end }}

{{- define "padel.labels" -}}
{{ include "padel.selector" . }}
app.kubernetes.io/managed-by: {{ .root.Release.Service }}
helm.sh/chart: {{ .root.Chart.Name }}-{{ .root.Chart.Version }}
{{- end }}

{{- define "padel.podSecurity" -}}
automountServiceAccountToken: false
enableServiceLinks: false
securityContext:
  runAsNonRoot: true
  runAsUser: {{ . }}
  runAsGroup: {{ . }}
  fsGroup: {{ . }}
  seccompProfile:
    type: RuntimeDefault
{{- end }}

{{- define "padel.containerSecurity" -}}
securityContext:
  readOnlyRootFilesystem: true
  allowPrivilegeEscalation: false
  capabilities:
    drop: [ALL]
{{- end }}

{{- define "padel.dbPassword" -}}
valueFrom:
  secretKeyRef:
    name: {{ required "database.existingSecret is required: create a Secret with the database password and set its name" .Values.database.existingSecret }}
    key: {{ .Values.database.secretKey }}
{{- end }}
