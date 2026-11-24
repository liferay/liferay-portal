#!/usr/bin/env bash

set -o errexit
set -o nounset
set -o pipefail

function main {
	local requested_chart="${1:-}"

	local script_dir

	script_dir=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)

	local cloud_dir

	cloud_dir=$(cd "${script_dir}/../.." && pwd)

	local charts=(
		aws
		aws-infrastructure-provider
		aws-marketplace
		aws-platform-node-pools
		azure
		azure-infrastructure-provider
		azure-platform-node-pools
		client-extension
		default
		dxp-operator
		gcp
		gcp-infrastructure-provider
		infrastructure
		observability
		observability-paas
		platform-base-config
		platform-base-operators
		platform-components
	)

	if [[ -n ${requested_chart} ]]
	then
		if [[ ! -d ${cloud_dir}/helm/${requested_chart} ]]
		then
			echo "Unable to find chart ${requested_chart}"

			exit 1
		fi

		charts=("${requested_chart}")
	fi

	for chart in "${charts[@]}"
	do
		"${cloud_dir}/scripts/update_helm_dependencies.sh" "${cloud_dir}/helm/${chart}"

		local helm_template_args=()

		if [[ -f ${script_dir}/render-values/${chart}.yaml ]]
		then
			helm_template_args=("--values" "${script_dir}/render-values/${chart}.yaml")
		fi

		helm template liferay "${cloud_dir}/helm/${chart}" "${helm_template_args[@]}" | kubeconform \
			--schema-location default \
			--schema-location 'https://raw.githubusercontent.com/datreeio/CRDs-catalog/main/{{.Group}}/{{.ResourceKind}}_{{.ResourceAPIVersion}}.json' \
			--skip ClientExtension,ClusterProviderConfig,CustomResourceDefinition,LiferayEnvironment,LiferayInfrastructure,LiferayOverlay,PrivateDNSZone,PrivateDNSZoneVirtualNetworkLink,Subnet \
			--strict \
			--summary
	done
}

main "${@}"