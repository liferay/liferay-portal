#!/usr/bin/env bash

set -o errexit
set -o nounset
set -o pipefail

source "$(dirname "${BASH_SOURCE[0]}")/_azure_common.sh"

function main {
	if [ ${#} -eq 0 ]
	then
		echo "Usage: ${0} <configuration-json-file>" >&2
		echo "" >&2
		echo "See cloud/scripts/config.json.example_azure for a sample." >&2

		exit 1
	fi

	check_utils az helm jq kubectl terraform

	validate_config_json "${1}"

	local configuration_json_file

	configuration_json_file=$(resolve_config_json "${1}")

	TF_VAR_database_engine=$(get_database_engine "${configuration_json_file}")

	export TF_VAR_database_engine

	confirm_teardown "AKS"

	prepare_terraform_stacks "azure" "aks" "${configuration_json_file}"

	log_in "${configuration_json_file}"

	tear_down "azure" "aks" "${configuration_json_file}"

	if ! has_remote_tfstate "${configuration_json_file}"
	then
		return
	fi

	local resource_group_name

	resource_group_name=$(jq --raw-output '.tfstate.resource_group_name' "${configuration_json_file}")

	local storage_account_name

	storage_account_name=$(jq --raw-output '.tfstate.storage_account_name' "${configuration_json_file}")

	if has_tfstate_storage "${configuration_json_file}"
	then
		local container_name

		container_name=$(jq --raw-output '.tfstate.container_name' "${configuration_json_file}")

		local tfstate_prefix

		tfstate_prefix=$(get_tfstate_prefix "${configuration_json_file}")

		_delete_deployment_tfstate "${container_name}" "${storage_account_name}" "${tfstate_prefix}"

		if _has_other_deployment_tfstate "${container_name}" "${resource_group_name}" "${storage_account_name}"
		then
			echo "Storage account ${storage_account_name} was kept because it still holds the Terraform state of other deployments."

			return
		fi

		if ! is_confirmed "delete the Terraform state storage account ${storage_account_name}"
		then
			echo "Storage account ${storage_account_name} was kept."

			return
		fi

		_delete_tfstate_storage_account "${resource_group_name}" "${storage_account_name}"
	else
		echo "Storage account ${storage_account_name} does not exist."
	fi

	_delete_tfstate_resource_group "${resource_group_name}"
}

function _delete_deployment_tfstate {
	local container_name="${1}"
	local storage_account_name="${2}"
	local tfstate_prefix="${3}"

	echo "Deleting the Terraform state of this deployment from storage account ${storage_account_name}."

	az storage blob delete-batch \
		--account-name "${storage_account_name}" \
		--auth-mode login \
		--output none \
		--pattern "${tfstate_prefix}*" \
		--source "${container_name}"
}

function _delete_tfstate_resource_group {
	local resource_group_name="${1}"

	if [[ $(az group exists --name "${resource_group_name}") != true ]]
	then
		return
	fi

	local resources_count

	resources_count=$(az resource list --output tsv --query "length(@)" --resource-group "${resource_group_name}")

	if [ ${resources_count} -eq 0 ]
	then
		echo "Deleting resource group ${resource_group_name}."

		az group delete --name "${resource_group_name}" --yes

		echo "Resource group ${resource_group_name} was deleted successfully."
	else
		echo "Resource group ${resource_group_name} was kept because it still holds other resources."
	fi
}

function _delete_tfstate_storage_account {
	local resource_group_name="${1}"
	local storage_account_name="${2}"

	echo "Deleting storage account ${storage_account_name}."

	az storage account delete \
		--name "${storage_account_name}" \
		--resource-group "${resource_group_name}" \
		--yes

	echo "Storage account ${storage_account_name} was deleted successfully."
}

function _has_other_deployment_tfstate {
	local container_name="${1}"
	local resource_group_name="${2}"
	local storage_account_name="${3}"

	local foreign_containers_count

	foreign_containers_count=$( \
		az storage container-rm list \
			--output tsv \
			--query "length([?name != '${container_name}'])" \
			--resource-group "${resource_group_name}" \
			--storage-account "${storage_account_name}")

	local foreign_blobs_count

	foreign_blobs_count=$( \
		az storage blob list \
			--account-name "${storage_account_name}" \
			--auth-mode login \
			--container-name "${container_name}" \
			--num-results "*" \
			--output tsv \
			--query "length(@)")

	[ ${foreign_containers_count} -gt 0 ] || [ ${foreign_blobs_count} -gt 0 ]
}

main "${@}"