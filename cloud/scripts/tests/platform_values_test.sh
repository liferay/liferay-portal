#!/usr/bin/env bash

set -o errexit
set -o nounset
set -o pipefail

SCRIPTS_DIR=$(cd "$(dirname "${0}")/.." && pwd)

readonly SCRIPTS_DIR

function main {
	local fail=0
	local pass=0

	_run_test _test_aws_converts_kubernetes_endpoint_cidrs
	_run_test _test_aws_enables_ack_prometheus_service_with_role
	_run_test _test_aws_enables_keda_with_role
	_run_test _test_aws_enables_observability_with_workspace
	_run_test _test_aws_passes_keda_prometheus_parameters_with_workspace
	_run_test _test_aws_selects_liferay_chart_from_marketplace
	_run_test _test_azure_enables_keda_with_identity
	_run_test _test_azure_enables_observability_with_workspace
	_run_test _test_defaults_the_envoy_proxy_service_annotations_by_cloud
	_run_test _test_derives_argocd_access_from_the_configuration
	_run_test _test_derives_the_gitops_repository_from_the_configuration
	_run_test _test_derives_the_operator_and_node_pool_values_from_the_outputs
	_run_test _test_gcp_admits_api_server_and_konnectivity_agent
	_run_test _test_gcp_enables_keda_with_namespace
	_run_test _test_gcp_enables_observability_from_configuration
	_run_test _test_ignores_customer_platform_components_values
	_run_test _test_names_the_cluster_secret_store_after_the_deployment

	echo ""
	echo "Results: ${pass} passed, ${fail} failed."

	if [ ${fail} -eq 0 ]
	then
		return 0
	fi

	return 1
}

function _assert {
	_assert_bootstrap_values "${1}" ".platformBaseConfig.platformComponents.values | ${2}"
}

function _assert_bootstrap_values {
	local bootstrap_values="${1}"
	local filter="${2}"

	if ! jq --exit-status "${filter}" <<< "${bootstrap_values}" > /dev/null
	then
		echo "Assertion failed: ${filter}" >&2
		echo "${bootstrap_values}" >&2

		return 1
	fi
}

function _get_aws_outputs {
	jq \
		--argjson extra_outputs "${1:-{\}}" \
		--null-input \
		'{
			cluster_secret_store_provider: {value: {aws: {region: "us-east-1", service: "SecretsManager"}}},
			deployment_context: {value: {deploymentName: "liferay-test", region: "us-east-1"}},
			external_secrets_role_arn: {value: "arn:aws:iam::111111111111:role/liferay-test-external-secrets"},
			kubernetes_endpoint_cidrs: {value: ["10.0.1.0/24", "10.0.2.0/24"]},
			marketplace_volume_handle: {value: "fs-0123456789abcdef0::fsap-0123456789abcdef0"}
		} + $extra_outputs'
}

function _get_azure_outputs {
	jq \
		--argjson extra_outputs "${1:-{\}}" \
		--null-input \
		'{
			cluster_secret_store_provider: {value: {azurekv: {vaultUrl: "https://liferay-test.vault.azure.net"}}},
			deployment_context: {value: {deploymentName: "liferay-test", region: "eastus2", resourceGroupName: "liferay-test", subscriptionId: "subscription-id", tenantId: "tenant-id"}},
			external_secrets_client_id: {value: "external-secrets-client-id"},
			system_node_pool_vm_size: {value: "Standard_D16s_v3"}
		} + $extra_outputs'
}

function _get_gcp_outputs {
	jq \
		--argjson extra_outputs "${1:-{\}}" \
		--null-input \
		'{
			cluster_secret_store_provider: {value: {gcpsm: {projectID: "liferay-test-project"}}},
			deployment_context: {value: {deploymentName: "liferay-test", projectId: "liferay-test-project", projectNumber: "123456789012", region: "us-central1", vpcName: "liferay-test-vpc"}},
			keda_service_account_namespace: {value: ""},
			kubernetes_endpoint_cidrs: {value: ["172.16.0.0/28"]},
			marketplace_filestore_ip: {value: "10.1.0.2"},
			marketplace_volume_handle: {value: "modeInstance/us-central1-a/liferay-test-marketplace/marketplace"}
		} + $extra_outputs'
}

function _render {
	local cloud="${1}"
	local outputs="${2}"
	local configuration="${3:-{\}}"

	jq \
		--arg cluster_name "liferay-test-cluster" \
		--argjson configuration "$(jq --slurp '[.[0] * {deployment_name: "liferay-test", gitops: {repository: {url: "https://github.com/example/liferay-gitops.git"}}} * .[1]]' "${SCRIPTS_DIR}/config.json.defaults" <(echo "${configuration}"))" \
		--from-file "${SCRIPTS_DIR}/_${cloud}_platform_values.jq" \
		<<< "${outputs}"
}

function _run_test {
	local test_function="${1}"

	local description

	description=$(echo "${test_function}" | sed "s/^_test_//; s/_/ /g")

	if "${test_function}"
	then
		echo "PASS: ${description}."

		((++pass))
	else
		echo "FAIL: ${description}."

		((++fail))
	fi
}

function _test_aws_converts_kubernetes_endpoint_cidrs {
	local platform_values

	platform_values=$(_render "aws" "$(_get_aws_outputs)")

	_assert "${platform_values}" '.networkPolicy.apiServerSources == {"kubernetes-endpoints": [{ipBlock: {cidr: "10.0.1.0/24"}}, {ipBlock: {cidr: "10.0.2.0/24"}}]}' &&
	_assert "${platform_values}" '.liferay.parameters[] | select(.name == "liferay-default.networkPolicy.cluster.kubernetesEndpointCidrs") | .value == "10.0.1.0/24,10.0.2.0/24"'
}

function _test_aws_enables_ack_prometheus_service_with_role {
	_assert "$(_render "aws" "$(_get_aws_outputs)")" 'has("ackPrometheusService") | not' &&
	_assert "$(_render "aws" "$(_get_aws_outputs '{"ack_prometheusservice_role_arn": {"value": "ack-role-arn"}}')")" '.ackPrometheusService.enabled'
}

function _test_aws_enables_keda_with_role {
	_assert "$(_render "aws" "$(_get_aws_outputs)")" '.keda | has("enabled") | not' &&
	_assert "$(_render "aws" "$(_get_aws_outputs '{"keda_role_arn": {"value": "keda-role-arn"}}')")" '.keda.enabled'
}

function _test_aws_enables_observability_with_workspace {
	_assert "$(_render "aws" "$(_get_aws_outputs)")" '.observability | has("enabled") | not' &&
	_assert "$(_render "aws" "$(_get_aws_outputs '{"prometheus_workspace_endpoint": {"value": "workspace-endpoint"}, "prometheus_workspace_id": {"value": "workspace-id"}}')")" '.observability.enabled'
}

function _test_aws_passes_keda_prometheus_parameters_with_workspace {
	_assert "$(_render "aws" "$(_get_aws_outputs)")" 'all(.liferay.parameters[]; .name | contains("autoscaling.keda") | not)' &&
	_assert "$(_render "aws" "$(_get_aws_outputs '{"prometheus_workspace_endpoint": {"value": "https://aps-workspaces.us-east-1.amazonaws.com/workspaces/ws-1/"}, "prometheus_workspace_id": {"value": "ws-1"}}')" '{"marketplace": true}')" '[.liferay.parameters[] | select(.name | contains("autoscaling.keda"))] == [{name: "liferay-aws.liferay-default.autoscaling.keda.prometheusTriggerMetadata.awsRegion", value: "us-east-1"}, {name: "liferay-aws.liferay-default.autoscaling.keda.prometheusTriggerMetadata.serverAddress", value: "https://aps-workspaces.us-east-1.amazonaws.com/workspaces/ws-1"}]'
}

function _test_aws_selects_liferay_chart_from_marketplace {
	_assert "$(_render "aws" "$(_get_aws_outputs)" '{"marketplace": false}')" '.liferay | (.repoURL | endswith("/liferay-aws")) and .valuesPrefix == "liferay-default." and all(.parameters[]; .name | startswith("liferay-default."))' &&
	_assert "$(_render "aws" "$(_get_aws_outputs)" '{"marketplace": true}')" '.liferay | (.repoURL | endswith("/liferay-aws-marketplace")) and .valuesPrefix == "liferay-aws.liferay-default." and all(.parameters[]; .name | startswith("liferay-aws.liferay-default."))'
}

function _test_azure_enables_keda_with_identity {
	_assert "$(_render "azure" "$(_get_azure_outputs)")" '.keda | has("enabled") | not' &&
	_assert "$(_render "azure" "$(_get_azure_outputs '{"keda_identity_client_id": {"value": "keda-client-id"}}')")" '.keda.enabled'
}

function _test_azure_enables_observability_with_workspace {
	_assert "$(_render "azure" "$(_get_azure_outputs)")" '(.observability | has("enabled") | not) and (.liferay | has("parameters") | not)' &&
	_assert "$(_render "azure" "$(_get_azure_outputs '{"prometheus_workspace_endpoint": {"value": "workspace-endpoint"}, "prometheus_workspace_id": {"value": "workspace-id"}}')")" '.observability.enabled and any(.observability.parameters[]; .name == "alloy.enabled" and .value == "true") and any(.observability.parameters[]; .name == "grafana-alloy.namespaceOverride" and .value == "observability") and any(.liferay.parameters[]; .name == "liferay-default.autoscaling.keda.prometheusTriggerMetadata.serverAddress" and .value == "workspace-endpoint")'
}

function _test_defaults_the_envoy_proxy_service_annotations_by_cloud {
	_assert "$(_render "aws" "$(_get_aws_outputs)")" '.envoyProxyDefaults.serviceAnnotations == {"service.beta.kubernetes.io/aws-load-balancer-scheme": "internet-facing"} and ([.gateway, .argocd.gateway, .argoWorkflows.gateway] | all(.envoyProxy.serviceAnnotations | has("service.beta.kubernetes.io/aws-load-balancer-scheme") | not))' &&
	_assert "$(_render "azure" "$(_get_azure_outputs)")" 'has("envoyProxyDefaults") | not' &&
	_assert "$(_render "gcp" "$(_get_gcp_outputs)")" '.envoyProxyDefaults.serviceAnnotations == {"networking.gke.io/load-balancer-type": "External"} and (has("argocd") or has("argoWorkflows") | not)'
}

function _test_derives_argocd_access_from_the_configuration {
	local bootstrap_values

	bootstrap_values=$(_render "gcp" "$(_get_gcp_outputs)")

	_assert_bootstrap_values "${bootstrap_values}" '.platformBaseOperators.argocd == {adminLoginEnabled: true, sso: {enabled: false}}' &&
	_assert_bootstrap_values "${bootstrap_values}" '.platformBaseConfig.argocd.sso.credentialsSecretKey == ""' &&
	_assert "${bootstrap_values}" '.argocd.gateway | has("enabled") or has("hostname") | not' &&
	bootstrap_values=$(_render "gcp" "$(_get_gcp_outputs)" '{"argocd": {"admin_login_enabled": false, "gateway": {"hostname": "argocd.example.com", "sso_credentials_secret_key": "liferay-credentials-argocd-sso", "tls_external_secret_key": "liferay-certificates-argocd"}}}') &&
	_assert_bootstrap_values "${bootstrap_values}" '.platformBaseOperators.argocd == {adminLoginEnabled: false, sso: {enabled: true}, url: "https://argocd.example.com"}' &&
	_assert_bootstrap_values "${bootstrap_values}" '.platformBaseConfig.argocd.sso.credentialsSecretKey == "liferay-credentials-argocd-sso"' &&
	_assert "${bootstrap_values}" '.argocd.gateway | .enabled and .hostname == "argocd.example.com" and .tls.externalSecretKey == "liferay-certificates-argocd"' &&
	_assert_bootstrap_values "$(_render "gcp" "$(_get_gcp_outputs)" '{"argocd": {"gateway": {"hostname": "argocd.example.com"}}}')" '.platformBaseOperators.argocd.url == "http://argocd.example.com"' &&
	_assert_bootstrap_values "$(_render "gcp" "$(_get_gcp_outputs)" '{"argocd": {"gateway": {"hostname": "argocd.example.com", "sso_credentials_secret_key": "liferay-credentials-argocd-sso"}}}')" '.platformBaseOperators.argocd.adminLoginEnabled == false'
}

function _test_derives_the_gitops_repository_from_the_configuration {
	local bootstrap_values

	bootstrap_values=$(_render "aws" "$(_get_aws_outputs)" '{"gitops": {"repository": {"credentials_secret_name": "liferay-credentials-repo", "method": "ssh", "revision": "main", "url": "git@github.com:example/liferay-gitops.git"}}}')

	_assert_bootstrap_values "${bootstrap_values}" '.platformBaseConfig.gitops.repository == {credentialsSecretName: "liferay-credentials-repo", method: "ssh", revision: "main", url: "git@github.com:example/liferay-gitops.git"}' &&
	_assert "${bootstrap_values}" '.gitops.repository == {revision: "main", url: "git@github.com:example/liferay-gitops.git"}' &&
	_assert_bootstrap_values "$(_render "aws" "$(_get_aws_outputs)")" '.platformBaseConfig.gitops.repository == {url: "https://github.com/example/liferay-gitops.git"}'
}

function _test_derives_the_operator_and_node_pool_values_from_the_outputs {
	_assert_bootstrap_values "$(_render "aws" "$(_get_aws_outputs)")" '.platformBaseConfig | (has("platformBaseOperators") | not) and (has("platformNodePools") | not) and (.platformComponents.values | has("externalSecrets") | not)' &&
	_assert_bootstrap_values "$(_render "aws" "$(_get_aws_outputs)")" '.platformNodePools == {} and (.platformBaseOperators | ."external-secrets".serviceAccount.annotations."eks.amazonaws.com/role-arn" == "arn:aws:iam::111111111111:role/liferay-test-external-secrets" and .networkPolicy.apiServerSources == {"kubernetes-endpoints": [{ipBlock: {cidr: "10.0.1.0/24"}}, {ipBlock: {cidr: "10.0.2.0/24"}}]})' &&
	_assert_bootstrap_values "$(_render "azure" "$(_get_azure_outputs)" '{"setup": {"database": {"engine": "mysql"}}}')" '.platformBaseConfig.platformComponents.values.database.engine == "mysql"' &&
	_assert_bootstrap_values "$(_render "azure" "$(_get_azure_outputs)")" '.platformNodePools == {systemNodePoolVMSize: "Standard_D16s_v3"} and (.platformBaseOperators | ."external-secrets".serviceAccount.annotations."azure.workload.identity/client-id" == "external-secrets-client-id")' &&
	_assert_bootstrap_values "$(_render "gcp" "$(_get_gcp_outputs)" '{"setup": {"database": {"engine": "mysql"}}}')" '.platformBaseConfig.platformComponents.values.database.engine == "mysql"' &&
	_assert_bootstrap_values "$(_render "gcp" "$(_get_gcp_outputs)" '{"terraform": {"platform": {"observability_config": {"enabled": true}}}}')" '.platformNodePools == {} and (.platformBaseOperators | has("external-secrets") | not)' &&
	_assert_bootstrap_values "$(_render "gcp" "$(_get_gcp_outputs)")" 'has("platform") | not'
}

function _test_gcp_admits_api_server_and_konnectivity_agent {
	_assert "$(_render "gcp" "$(_get_gcp_outputs)")" '.networkPolicy.apiServerSources | (."kubernetes-endpoints" == [{ipBlock: {cidr: "172.16.0.0/28"}}]) and (."konnectivity-agent"[0].podSelector.matchLabels."k8s-app" == "konnectivity-agent")'
}

function _test_gcp_enables_keda_with_namespace {
	_assert "$(_render "gcp" "$(_get_gcp_outputs)")" '(.keda | has("enabled") | not) and all(.liferay.parameters[]; .name | contains("autoscaling.keda") | not)' &&
	_assert "$(_render "gcp" "$(_get_gcp_outputs '{"keda_service_account_namespace": {"value": "keda-system"}}')")" '.keda.enabled and any(.liferay.parameters[]; .name == "liferay-default.autoscaling.keda.prometheusTriggerMetadata.serverAddress")'
}

function _test_gcp_enables_observability_from_configuration {
	_assert "$(_render "gcp" "$(_get_gcp_outputs)")" '.observability | has("enabled") | not' &&
	_assert "$(_render "gcp" "$(_get_gcp_outputs)" '{"terraform": {"platform": {"observability_config": {"enabled": true}}}}')" '.observability.enabled and any(.observability.parameters[]; .name == "gcp.clusterName" and .value == "liferay-test-cluster")'
}

function _test_ignores_customer_platform_components_values {
	_assert "$(_render "aws" "$(_get_aws_outputs)" '{"platformComponents": {"values": {"networkPolicy": {"apiServerSources": [{"ipBlock": {"cidr": "192.0.2.0/24"}}]}}}}')" '.networkPolicy.apiServerSources == {"kubernetes-endpoints": [{ipBlock: {cidr: "10.0.1.0/24"}}, {ipBlock: {cidr: "10.0.2.0/24"}}]}'
}

function _test_names_the_cluster_secret_store_after_the_deployment {
	_assert_bootstrap_values "$(_render "aws" "$(_get_aws_outputs)")" '.platformBaseConfig.clusterSecretStore == {name: "liferay-test-secret-store", provider: {aws: {region: "us-east-1", service: "SecretsManager"}}} and .platformBaseConfig.platformComponents.values.clusterSecretStoreName == "liferay-test-secret-store"' &&
	_assert_bootstrap_values "$(_render "azure" "$(_get_azure_outputs)")" '.platformBaseConfig.clusterSecretStore == {name: "liferay-test-secret-store", provider: {azurekv: {vaultUrl: "https://liferay-test.vault.azure.net"}}}' &&
	_assert_bootstrap_values "$(_render "gcp" "$(_get_gcp_outputs)")" '.platformBaseConfig.clusterSecretStore == {name: "liferay-test-secret-store", provider: {gcpsm: {projectID: "liferay-test-project"}}}'
}

main "${@}"