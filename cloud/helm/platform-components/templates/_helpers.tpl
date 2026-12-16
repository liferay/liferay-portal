{{- define "liferay-platform.argoWorkflowsSSOValues" -}}
{{- $argoWorkflows := .Values.argoWorkflows -}}
{{- $sso := $argoWorkflows.gateway.sso -}}
server:
    authModes:
        -   sso
    sso:
        clientId:
            key: client-id
            name: argo-workflows-sso
        clientSecret:
            key: client-secret
            name: argo-workflows-sso
        enabled: true
        issuer: {{ $sso.issuer | quote }}
        rbac:
            enabled: true
            secretWhitelist:
                -   argo-workflows-sso
                {{- range $role, $rule := $sso.rbac }}
                -   argo-workflows-sso-{{ $role }}.service-account-token
                {{- end }}
        redirectUrl: {{ include "liferay-platform.gatewayExternalURL" $argoWorkflows.gateway }}/oauth2/callback
        scopes:
            -   email
            -   groups
            -   openid
            -   profile
{{- end -}}

{{- define "liferay-platform.chartSource" -}}
{{- if hasPrefix "oci://" .repoURL -}}
path: .
{{- else if .path -}}
path: {{ .path }}
{{- else -}}
chart: {{ .chart }}
{{- end }}
repoURL: {{ .repoURL }}
targetRevision: {{ .targetRevision | quote }}
{{- end -}}

{{- define "liferay-platform.clientExtensionNamespace" -}}
{{- printf "%s-cx" . -}}
{{- end -}}

{{- define "liferay-platform.clusterSecretStoreName" -}}
{{- required "The value \"clusterSecretStoreName\" is required" .Values.clusterSecretStoreName -}}
{{- end -}}

{{- define "liferay-platform.crossplaneDeploymentRuntimeConfigAnnotations" -}}
instrumentation.opentelemetry.io/inject-dotnet: "false"
instrumentation.opentelemetry.io/inject-java: "false"
instrumentation.opentelemetry.io/inject-nodejs: "false"
instrumentation.opentelemetry.io/inject-python: "false"
sidecar.opentelemetry.io/inject: "false"
{{- end -}}

{{- define "liferay-platform.dxpOperatorServiceAccountName" -}}
{{- $values := .Values.dxpOperator.values | default dict -}}
{{- dig "serviceAccount" "name" "" $values | default (dig "fullnameOverride" "" $values) | required (printf "The value %q must not be empty when %q is true"
    "dxpOperator.values.fullnameOverride" "dxpOperator.values.clientExtensions.enabled") -}}
{{- end -}}

{{- define "liferay-platform.environmentNamespaceLabels" -}}
licensing.liferay.com/environment: "true"
liferay.com/observable: "true"
pod-security.kubernetes.io/enforce: restricted
{{- end -}}

{{- define "liferay-platform.envoyService" -}}
{{- with mergeOverwrite (dict) .root.Values.envoyProxyDefaults.serviceAnnotations .envoyProxy.serviceAnnotations -}}
annotations:
    {{- toYaml . | nindent 4 }}
{{ end -}}
externalTrafficPolicy: Local
type: LoadBalancer
{{- end -}}

{{- define "liferay-platform.gatewayExternalURL" -}}
{{- if .enabled -}}
{{- $scheme := ternary "https" "http" (or .tls.externalSecretKey .tls.secretName | empty | not) -}}
{{- printf "%s://%s" $scheme .hostname -}}
{{- end -}}
{{- end -}}

{{- define "liferay-platform.infrastructureRepositoryRevision" -}}
{{- .Values.gitops.infrastructureRepository.revision | default .Values.gitops.repository.revision -}}
{{- end -}}

{{- define "liferay-platform.infrastructureRepositoryURL" -}}
{{- .Values.gitops.infrastructureRepository.url | default .Values.gitops.repository.url -}}
{{- end -}}

{{- define "liferay-platform.labels" -}}
liferay.com/project: liferay-cloud-native
{{- end -}}

{{- define "liferay-platform.networkPolicyPeers" -}}
{{- $peers := list -}}
{{- range . -}}
{{- $peers = concat $peers . -}}
{{- end -}}
{{- with $peers }}{{ toYaml . }}{{ end -}}
{{- end -}}

{{- define "liferay-platform.operatorApplication" -}}
{{- $config := index .context.Values .key -}}
{{- $operator := index (include "liferay-platform.operators" .context | fromYaml) .key -}}
apiVersion: argoproj.io/v1alpha1
kind: Application
metadata:
    annotations:
        argocd.argoproj.io/sync-wave: "-100"
    finalizers:
        -   resources-finalizer.argocd.argoproj.io
    labels:
        {{- include "liferay-platform.labels" .context | nindent 8 }}
        app.kubernetes.io/name: {{ $operator.name }}
    name: {{ $operator.name }}
    namespace: {{ .context.Release.Namespace }}
spec:
    destination:
        namespace: {{ $config.namespace }}
        server: https://kubernetes.default.svc
    project: liferay-operator
    source:
        {{- include "liferay-platform.chartSource" (dict "chart" $operator.chart "repoURL" $config.repoURL "targetRevision" $config.targetRevision) | nindent 8 }}
        {{- with .values }}
        helm:
            valuesObject:
                {{- toYaml . | nindent 16 }}
        {{- end }}
    syncPolicy:
        automated:
            prune: true
            selfHeal: true
        {{- with $operator.namespaceLabels }}
        managedNamespaceMetadata:
            labels:
                {{- toYaml . | nindent 16 }}
        {{- end }}
        retry:
            backoff:
                duration: 30s
                factor: 2
                maxDuration: 10m
            limit: 10
        syncOptions:
            -   CreateNamespace=true
            -   ServerSideApply=true
{{- end -}}

{{- define "liferay-platform.operators" -}}
ackPrometheusService:
    name: ack-prometheusservice
argoWorkflows:
    chart: argo-workflows
    name: argo-workflows
crossplane:
    chart: crossplane
    name: crossplane
    namespaceLabels:
        pod-security.kubernetes.io/enforce: restricted
dxpOperator:
    name: dxp-operator
    namespaceLabels:
        pod-security.kubernetes.io/enforce: restricted
eckOperator:
    chart: eck-operator
    name: eck-operator
    namespaceLabels:
        pod-security.kubernetes.io/enforce: restricted
envoyGateway:
    name: envoy-gateway
keda:
    chart: keda
    extraDestinationNamespaces:
        -   kube-system
    name: keda
{{- end -}}

{{- define "liferay-platform.sourceRepoBase" -}}
{{- if hasPrefix "oci://" . -}}
{{- $parts := splitList "/" (trimPrefix "oci://" .) -}}
{{- if gt (len $parts) 3 -}}
{{- printf "oci://%s" (join "/" (slice $parts 0 3)) -}}
{{- else -}}
{{- . -}}
{{- end -}}
{{- else -}}
{{- . -}}
{{- end -}}
{{- end -}}

{{- define "liferay-platform.sourceRepos" -}}
{{- $sourceRepos := list -}}
{{- range $url := . -}}
{{- if $url -}}
{{- $base := include "liferay-platform.sourceRepoBase" $url -}}
{{- $sourceRepos = append $sourceRepos $base -}}
{{- $sourceRepos = append $sourceRepos (printf "%s/**" $base) -}}
{{- end -}}
{{- end -}}
{{- toYaml (uniq $sourceRepos) -}}
{{- end -}}