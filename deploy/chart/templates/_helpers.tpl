{{- define "labels" -}}
app.kubernetes.io/name: orchestrix
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}
