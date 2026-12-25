{{- /* Um Deployment e um Service com o que todos têm em comum. Recebe: raiz, nome, porta, recursos, replicas, env, saude. */ -}}
{{- define "porcia.pod" -}}
metadata:
  labels: {app: {{ .nome }}}
  {{- if .saude }}
  annotations: {porcia/metricas: "9000"}
  {{- end }}
spec:
  automountServiceAccountToken: false
  enableServiceLinks: false
  # Espera do preStop + 20 s para terminar o que já chegou + folga.
  terminationGracePeriodSeconds: 55
  securityContext: {runAsNonRoot: true, runAsUser: 10001, seccompProfile: {type: RuntimeDefault}}
  topologySpreadConstraints:
    - {maxSkew: 1, topologyKey: kubernetes.io/hostname, whenUnsatisfiable: ScheduleAnyway, labelSelector: {matchLabels: {app: {{ .nome }}}}}
  containers:
    - name: {{ .nome }}
      image: {{ .raiz.Values.imagem.registro }}/{{ .nome }}:{{ .raiz.Values.imagem.tag }}
      imagePullPolicy: {{ .raiz.Values.imagem.politica }}
      securityContext: {allowPrivilegeEscalation: false, readOnlyRootFilesystem: true, capabilities: {drop: [ALL]}}
      ports: [{name: http, containerPort: {{ .porta }}}]
      # O pod sai da lista do balanceador antes de parar de aceitar conexão.
      lifecycle: {preStop: {sleep: {seconds: 15}}}
      {{- if .saude }}
      startupProbe: {httpGet: {path: /q/health/started, port: 9000}, periodSeconds: 1, failureThreshold: 90}
      readinessProbe: {httpGet: {path: /q/health/ready, port: 9000}, periodSeconds: 3, timeoutSeconds: 3}
      livenessProbe: {httpGet: {path: /q/health/live, port: 9000}, periodSeconds: 10, timeoutSeconds: 5, failureThreshold: 6}
      {{- else }}
      readinessProbe: {httpGet: {path: /, port: http}, periodSeconds: 3}
      {{- end }}
      resources: {{ toYaml .recursos | nindent 8 }}
      {{- with .env }}
      env: {{ . | nindent 8 }}
      {{- end }}
      volumeMounts: [{name: tmp, mountPath: /tmp}]
  volumes: [{name: tmp, emptyDir: {}}]
{{- end -}}

{{- define "porcia.servico" -}}
apiVersion: apps/v1
kind: Deployment
metadata: {name: {{ .nome }}, labels: {app: {{ .nome }}}}
spec:
  {{- if .replicas }}
  replicas: {{ .replicas }}
  {{- end }}
  revisionHistoryLimit: 3
  strategy: {rollingUpdate: {maxSurge: 1, maxUnavailable: 0}}
  selector: {matchLabels: {app: {{ .nome }}}}
  template: {{ include "porcia.pod" . | nindent 4 }}
{{ include "porcia.endereco" . }}
{{- end -}}

{{- define "porcia.endereco" }}
---
apiVersion: v1
kind: Service
metadata: {name: {{ .nome }}, labels: {app: {{ .nome }}}}
spec:
  selector: {app: {{ .nome }}}
  ports: [{name: http, port: 80, targetPort: http}]
{{- end -}}

{{- define "porcia.segredo" -}}
valueFrom: {secretKeyRef: {name: {{ index . 0 }}, key: {{ index . 1 }}}}
{{- end -}}

{{- define "porcia.banco" -}}
- {name: PORCIA_BANCO_URL, value: "jdbc:postgresql://postgres.{{ .raiz.Values.apoio }}:5432/porcia"}
# Num pod novo, a política de rede pode demorar um instante para liberar o banco.
- {name: QUARKUS_FLYWAY_CONNECT_RETRIES, value: "10"}
- {name: PORCIA_BANCO_USUARIO, value: {{ .nome }}}
- name: PORCIA_BANCO_SENHA
  {{ include "porcia.segredo" (list "porcia-senhas-do-banco" .nome) }}
{{- end -}}

{{- define "porcia.aws" -}}
- {name: PORCIA_AWS_ENDERECO, value: "http://floci.{{ .raiz.Values.apoio }}:4566"}
- name: AWS_ACCESS_KEY_ID
  {{ include "porcia.segredo" (list (printf "porcia-aws-%s" .nome) "id") }}
- name: AWS_SECRET_ACCESS_KEY
  {{ include "porcia.segredo" (list (printf "porcia-aws-%s" .nome) "segredo") }}
- name: PORCIA_ADMIN_TOKEN
  {{ include "porcia.segredo" (list "porcia-administracao" "token") }}
{{- end -}}
