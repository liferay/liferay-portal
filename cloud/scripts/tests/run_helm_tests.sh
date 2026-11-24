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

	local test_reports_dir="${cloud_dir}/scripts/tests/test-results"

	mkdir --parents "${test_reports_dir}"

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
			echo "Unable to find chart ${requested_chart}."

			exit 1
		fi

		charts=("${requested_chart}")
	fi

	for chart in "${charts[@]}"
	do
		local test_files

		test_files=$(ls "${cloud_dir}/helm/${chart}/tests/"*_test.yaml 2>/dev/null || echo "")

		if [[ ${test_files} ]]
		then
			"${cloud_dir}/scripts/update_helm_dependencies.sh" "${cloud_dir}/helm/${chart}"

			helm unittest \
				--output-file "${test_reports_dir}/helm-unittest-${chart}.xml" \
				--output-type JUnit \
				"${cloud_dir}/helm/${chart}"
		fi

		if [[ ${chart} == platform-components ]]
		then
			"${cloud_dir}/scripts/tests/client_extension_applicationset_test.sh"
		fi

		if [[ ${chart} == infrastructure ]] || [[ ${chart} == platform-components ]]
		then
			"${cloud_dir}/scripts/tests/infrastructure_values_schema_test.sh"
		fi
	done
}

main "${@}"