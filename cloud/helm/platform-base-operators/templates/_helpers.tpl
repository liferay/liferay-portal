{{- define "liferay-platform-base-operators.labels" -}}
liferay.com/project: liferay-cloud-native
{{- end -}}

{{- define "liferay-platform-base-operators.networkPolicyPeers" -}}
{{- $peers := list -}}
{{- range . -}}
{{- $peers = concat $peers . -}}
{{- end -}}
{{- with $peers }}{{ toYaml . }}{{ end -}}
{{- end -}}