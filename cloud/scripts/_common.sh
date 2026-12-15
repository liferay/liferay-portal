#!/usr/bin/env bash

SCRIPTS_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)

ROOT_CLOUD_DIR=$(cd "${SCRIPTS_DIR}/.." && pwd)

readonly ROOT_CLOUD_DIR SCRIPTS_DIR

function check_config_json {
	local configuration_json_file="${1}"

	if [[ ! -f ${configuration_json_file} ]]
	then
		echo "Configuration JSON file ${configuration_json_file} does not exist." >&2

		exit 1
	fi

	if ! jq empty "${configuration_json_file}" &> /dev/null
	then
		echo "Configuration JSON file ${configuration_json_file} is not valid JSON." >&2

		exit 1
	fi

	local required_key

	for required_key in "${@:2}"
	do
		if ! jq --exit-status "${required_key}" "${configuration_json_file}" &> /dev/null
		then
			echo "The configuration JSON file must contain a key named \"${required_key#.}\"." >&2

			exit 1
		fi
	done
}

function check_utils {
	for util in "${@}"
	do
		if (! command -v "${util}" &> /dev/null)
		then
			echo "The utility ${util} is not installed."

			exit 1
		fi
	done
}

function confirm_teardown {
	local cluster_type="${1}"

	echo "This will destroy the ${cluster_type} cluster and the Liferay platform."
	echo ""
	echo "The teardown deletes the data of every environment and overlay bucket, including backups. It stops before changing anything if any of them still has \"retainData\" or \"database.deletionProtection\" set to true."
	echo ""

	if ! is_confirmed "continue"
	then
		echo "The teardown was canceled."

		exit 1
	fi
}

function get_cluster_name {
	local cluster_terraform_stack="${1}"
	local configuration_json_file="${2}"

	echo "$(jq --raw-output '.deployment_name' "${configuration_json_file}")-${cluster_terraform_stack}"
}

function get_database_engine {
	jq --raw-output '.setup.database.engine // error("setup.database.engine is missing")' "${1}"
}

function get_tfstate_prefix {
	jq --raw-output 'if .tfstate then "\(.deployment_name)/\(.region)/" else "" end' "${1}"
}

function has_remote_tfstate {
	jq --exit-status '.tfstate | objects' "${1}" &> /dev/null
}

function is_confirmed {
	local reply

	read -p "Type \"yes\" to ${1}: " -r reply

	[[ ${reply} == yes ]]
}

function log_tfstate_setup {
	echo "[Tfstate storage configuration] ${1}"
}

function prepare_terraform_stacks {
	local cloud="${1}"
	local cluster_terraform_stack="${2}"
	local configuration_json_file="${3}"

	_generate_tfvars "${cloud}" "${configuration_json_file}" "${cluster_terraform_stack}"

	_generate_tfvars "${cloud}" "${configuration_json_file}" "platform"

	_generate_backend_overrides "${cloud}" "${configuration_json_file}" "${cluster_terraform_stack}" "platform"
}

function resolve_config_json {
	local configuration_json_file="${1}"

	local resolved_configuration_json_file

	resolved_configuration_json_file=$(mktemp)

	jq --slurp '.[0] * .[1]' "${SCRIPTS_DIR}/config.json.defaults" "${configuration_json_file}" > "${resolved_configuration_json_file}"

	echo "${resolved_configuration_json_file}"
}

function run_terraform {
	local cloud="${1}"
	local terraform_stack="${2}"

	terraform -chdir="${ROOT_CLOUD_DIR}/terraform/${cloud}/${terraform_stack}" "${@:3}"
}

function set_up {
	local cloud="${1}"
	local cluster_terraform_stack="${2}"
	local configuration_json_file="${3}"

	_export_terraform_options "${configuration_json_file}"

	local tfstate_prefix

	tfstate_prefix=$(get_tfstate_prefix "${configuration_json_file}")

	echo "Setting up the Kubernetes cluster."

	_init_terraform "${cloud}" "${cluster_terraform_stack}" "${tfstate_prefix}"

	run_terraform "${cloud}" "${cluster_terraform_stack}" apply

	echo "Kubernetes cluster setup complete."

	local cluster_name

	cluster_name=$(get_cluster_name "${cluster_terraform_stack}" "${configuration_json_file}")

	_connect_to_cluster "${cluster_name}" "${cluster_terraform_stack}"

	echo "Setting up the Liferay platform."

	_init_terraform "${cloud}" "platform" "${tfstate_prefix}"

	run_terraform "${cloud}" "platform" apply

	local bootstrap_values

	bootstrap_values=$(run_terraform "${cloud}" "platform" output -json | jq --arg cluster_name "${cluster_name}" --from-file "${SCRIPTS_DIR}/_${cloud}_platform_values.jq" --slurpfile configuration "${configuration_json_file}")

	_create_argocd_namespace

	_install_liferay_platform_node_pools_chart "${cloud}" "${bootstrap_values}"

	_install_liferay_platform_base_operators_chart "${bootstrap_values}"

	_install_liferay_platform_base_config_chart "${bootstrap_values}"

	echo "Liferay platform setup is complete. Argo CD is now syncing the platform from the GitOps repository. Follow the \"liferay-platform-root-app\" application in Argo CD."
}

function tear_down {
	local cloud="${1}"
	local cluster_terraform_stack="${2}"
	local configuration_json_file="${3}"

	_export_terraform_options "${configuration_json_file}"

	if has_remote_tfstate "${configuration_json_file}" && ! has_tfstate_storage "${configuration_json_file}"
	then
		echo "The Terraform state storage does not exist. Skipping the Liferay platform and Kubernetes cluster teardown." >&2
		echo "If the storage was deleted before they were destroyed, delete their cloud resources by hand." >&2

		return
	fi

	local tfstate_prefix

	tfstate_prefix=$(get_tfstate_prefix "${configuration_json_file}")

	_init_terraform "${cloud}" "${cluster_terraform_stack}" "${tfstate_prefix}"

	local cluster_outputs_json

	cluster_outputs_json=$(run_terraform "${cloud}" "${cluster_terraform_stack}" output -json)

	if jq --exit-status '.cluster_name' <<< "${cluster_outputs_json}" > /dev/null
	then
		_connect_to_cluster "$(get_cluster_name "${cluster_terraform_stack}" "${configuration_json_file}")" "${cluster_terraform_stack}"

		_check_teardown_ready

		_uninstall_liferay_platform_base_config_chart

		_delete_persistent_volumes

		_uninstall_liferay_platform_base_operators_chart

		_uninstall_liferay_platform_node_pools_chart "${cloud}"
	else
		echo "There is no Kubernetes cluster in the Terraform state. Skipping the Liferay platform chart uninstalls and the persistent volume deletion."
	fi

	echo "Destroying the Liferay platform."

	_init_terraform "${cloud}" "platform" "${tfstate_prefix}"

	run_terraform "${cloud}" "platform" destroy

	echo "Liferay platform teardown complete."

	echo "Destroying the Kubernetes cluster."

	run_terraform "${cloud}" "${cluster_terraform_stack}" destroy

	echo "Kubernetes cluster teardown complete."
}

function _check_teardown_ready {
	if [[ -z $(kubectl get customresourcedefinitions liferayinfrastructures.liferay.com --ignore-not-found --output name) ]]
	then
		return
	fi

	local objects_json

	objects_json=$(
		kubectl \
			get \
			liferayinfrastructures.liferay.com,liferayoverlays.liferay.com \
			--all-namespaces \
			--output json)

	local kept_data_objects

	kept_data_objects=$(jq --raw-output '.items[] | select(.spec.retainData != false or .spec.database.deletionProtection == true) | "\(.kind) \(.metadata.namespace)/\(.metadata.name)"' <<< "${objects_json}")

	if [[ -n ${kept_data_objects} ]]
	then
		echo "The teardown stopped because these objects would keep or protect their data:" >&2
		echo "${kept_data_objects}" >&2
		echo "Set \"retainData\" and \"database.deletionProtection\" to false on each, sync, then run this script again." >&2

		exit 1
	fi

	local unsynced_objects

	unsynced_objects=$(jq --raw-output '.items[] | select(((.status.conditions // []) | map(select(.type == "Synced"))[0].observedGeneration // 0) < .metadata.generation) | "\(.kind) \(.metadata.namespace)/\(.metadata.name)"' <<< "${objects_json}")

	if [[ -n ${unsynced_objects} ]]
	then
		echo "The teardown stopped because these objects have not applied their latest settings yet:" >&2
		echo "${unsynced_objects}" >&2
		echo "Wait for Crossplane to sync each, then run this script again." >&2

		exit 1
	fi
}

function _connect_to_cluster {
	local cluster_name="${1}"
	local cluster_terraform_stack="${2}"

	echo "Connecting to the Kubernetes cluster."

	export KUBE_CONFIG_PATH="${KUBECONFIG:-${HOME}/.kube/config}"

	update_kubeconfig "${cluster_name}" "${cluster_terraform_stack}"
}

function _create_argocd_namespace {
	echo "Creating the Argo CD namespace."

	kubectl \
		create \
		namespace \
		argocd-system \
		--dry-run=client \
		--output yaml \
		| kubectl \
			label \
			--filename - \
			--local \
			--output yaml \
			pod-security.kubernetes.io/enforce=restricted \
		| kubectl \
			apply \
			--filename -
}

function _delete_persistent_volumes {
	echo "Deleting the persistent volume claims."

	kubectl \
		delete \
		persistentvolumeclaims \
		--all \
		--all-namespaces \
		--timeout 10m0s \
		--wait

	echo "Waiting for the persistent volumes to be deleted."

	kubectl \
		wait \
		persistentvolumes \
		--all \
		--for delete \
		--timeout 10m0s
}

function _export_terraform_options {
	local configuration_json_file="${1}"

	export TF_INPUT=0

	local terraform_args=()

	local auto_approve

	auto_approve=$(jq --raw-output '.options.auto_approve // false' "${configuration_json_file}")

	if [[ ${auto_approve} == true ]]
	then
		terraform_args+=("-auto-approve")
	fi

	local parallelism

	parallelism=$(jq --raw-output '.options.parallelism | numbers' "${configuration_json_file}")

	if [[ -n ${parallelism} ]]
	then
		terraform_args+=("-parallelism=${parallelism}")
	fi

	export TF_CLI_ARGS_apply="${terraform_args[*]}"
	export TF_CLI_ARGS_destroy="${terraform_args[*]}"
}

function _generate_backend_overrides {
	local cloud="${1}"
	local configuration_json_file="${2}"

	local backend=$'\tbackend "local" {}'

	if has_remote_tfstate "${configuration_json_file}"
	then
		backend=$(get_remote_backend "${configuration_json_file}")
	fi

	local terraform_stack

	for terraform_stack in "${@:3}"
	do
		cat > "${ROOT_CLOUD_DIR}/terraform/${cloud}/${terraform_stack}/backend_override.tf" <<EOF
terraform {
${backend}
}
EOF
	done
}

function _generate_tfvars {
	local cloud="${1}"
	local configuration_json_file="${2}"
	local terraform_stack="${3}"

	local tfvars_file="${ROOT_CLOUD_DIR}/terraform/${cloud}/${terraform_stack}/config.auto.tfvars.json"

	echo "Generating ${tfvars_file} from ${configuration_json_file}."

	jq --arg terraform_stack "${terraform_stack}" '(.terraform.common // {}) * (.terraform[$terraform_stack] // {}) * {deployment_name, region}' "${configuration_json_file}" > "${tfvars_file}"

	echo "${tfvars_file} was generated successfully."
}

function _init_terraform {
	local cloud="${1}"
	local terraform_stack="${2}"
	local tfstate_prefix="${3}"

	local init_args=()

	if [[ -n ${tfstate_prefix} ]]
	then
		init_args+=("-backend-config=$(get_tfstate_path_setting "${tfstate_prefix}${terraform_stack}")")
	fi

	run_terraform "${cloud}" "${terraform_stack}" init "${init_args[@]}"
}

function _install_liferay_platform_base_config_chart {
	local bootstrap_values="${1}"

	echo "Applying the Liferay platform root application."

	helm \
		upgrade \
		liferay-platform-base-config \
		"${ROOT_CLOUD_DIR}/helm/platform-base-config" \
		--install \
		--namespace argocd-system \
		--values <(jq '.platformBaseConfig' <<< "${bootstrap_values}")

	echo "Waiting for External Secrets to create the GitOps repository credentials. If this times out, run \"kubectl describe externalsecret git-repo-gitops-credentials --namespace argocd-system\" to see why."

	kubectl \
		wait \
		externalsecrets.external-secrets.io/git-repo-gitops-credentials \
		--for condition=Ready \
		--namespace argocd-system \
		--timeout 5m0s

	echo "Refreshing the Liferay platform root application."

	kubectl \
		annotate \
		applications.argoproj.io \
		liferay-platform-root-app \
		argocd.argoproj.io/refresh=normal \
		--namespace argocd-system \
		--overwrite
}

function _install_liferay_platform_base_operators_chart {
	local bootstrap_values="${1}"

	local chart_dir="${ROOT_CLOUD_DIR}/helm/platform-base-operators"

	if [[ ! -d ${chart_dir}/charts ]]
	then
		echo "Downloading the Argo CD and External Secrets charts."

		helm dependency update "${chart_dir}"
	fi

	echo "Installing Argo CD and External Secrets."

	helm \
		upgrade \
		liferay-platform-base-operators \
		"${chart_dir}" \
		--install \
		--namespace argocd-system \
		--timeout 15m0s \
		--values <(jq '.platformBaseOperators' <<< "${bootstrap_values}") \
		--wait
}

function _install_liferay_platform_node_pools_chart {
	local cloud="${1}"
	local bootstrap_values="${2}"

	local chart_dir="${ROOT_CLOUD_DIR}/helm/${cloud}-platform-node-pools"

	if [[ ! -d ${chart_dir} ]]
	then
		return
	fi

	echo "Installing the Karpenter node pools."

	helm \
		upgrade \
		liferay-platform-node-pools \
		"${chart_dir}" \
		--install \
		--namespace argocd-system \
		--values <(jq '.platformNodePools' <<< "${bootstrap_values}") \
		--wait
}

function _terminate_argocd_operations {
	local application_names

	application_names=$(
		kubectl \
			get \
			applications.argoproj.io \
			--namespace argocd-system \
			--output json \
			| jq --raw-output '.items[] | select(.status.operationState.phase == "Running") | .metadata.name')

	local application_name

	for application_name in ${application_names}
	do
		echo "Terminating the sync operation of the Argo CD application ${application_name}."

		kubectl \
			patch \
			applications.argoproj.io \
			"${application_name}" \
			--namespace argocd-system \
			--patch '{"status": {"operationState": {"phase": "Terminating"}}}' \
			--type merge
	done
}

function _uninstall_liferay_platform_base_config_chart {
	if [[ -z $(kubectl get customresourcedefinitions applications.argoproj.io --ignore-not-found --output name) ]]
	then
		echo "Argo CD is not installed. Skipping the Liferay platform root application uninstall."

		return
	fi

	echo "Uninstalling the Liferay platform root application."

	helm \
		uninstall \
		liferay-platform-base-config \
		--ignore-not-found \
		--namespace argocd-system

	local timeout_minutes=30
	local timeout

	timeout=$(($(date +%s) + timeout_minutes * 60))

	while [[ -n $(kubectl get applications.argoproj.io liferay-platform-root-app --ignore-not-found --namespace argocd-system --output name) ]]
	do
		if [ $(date +%s) -ge ${timeout} ]
		then
			echo "Argo CD did not delete the Liferay platform root application within ${timeout_minutes} minutes." >&2
			echo "The teardown stopped before destroying the Kubernetes cluster, so nothing was orphaned." >&2
			echo "Resolve what blocks the deletion, then run this script again to resume." >&2

			return 1
		fi

		_terminate_argocd_operations

		echo "Waiting for Argo CD to delete the Liferay platform applications."

		sleep 10
	done
}

function _uninstall_liferay_platform_base_operators_chart {
	echo "Uninstalling Argo CD and External Secrets."

	helm \
		uninstall \
		liferay-platform-base-operators \
		--ignore-not-found \
		--namespace argocd-system \
		--timeout 15m0s \
		--wait
}

function _uninstall_liferay_platform_node_pools_chart {
	local cloud="${1}"

	local chart_dir="${ROOT_CLOUD_DIR}/helm/${cloud}-platform-node-pools"

	if [[ ! -d ${chart_dir} ]]
	then
		return
	fi

	echo "Uninstalling the Karpenter node pools."

	helm \
		uninstall \
		liferay-platform-node-pools \
		--ignore-not-found \
		--namespace argocd-system \
		--timeout 15m0s \
		--wait
}