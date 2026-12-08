#!/usr/bin/env bash

source "$(dirname "${BASH_SOURCE[0]}")/_common.sh"

function get_kms_key_id {
	local alias_name="${1}"
	local region="${2}"

	aws kms list-aliases \
		--output text \
		--query "Aliases[?AliasName=='${alias_name}'].TargetKeyId" \
		--region "${region}"
}

function get_remote_backend {
	local configuration_json_file="${1}"

	local bucket_name

	bucket_name=$(jq --raw-output '.tfstate.bucket_name' "${configuration_json_file}")

	local region

	region=$(jq --raw-output '.region' "${configuration_json_file}")

	cat <<EOF
	backend "s3" {
		bucket="${bucket_name}"
		encrypt=true
		region="${region}"
		use_lockfile=true
	}
EOF
}

function get_tfstate_path_setting {
	echo "key=${1}/terraform.tfstate"
}

function has_tfstate_storage {
	local configuration_json_file="${1}"

	local bucket_name

	bucket_name=$(jq --raw-output '.tfstate.bucket_name' "${configuration_json_file}")

	local region

	region=$(jq --raw-output '.region' "${configuration_json_file}")

	local head_bucket_error

	if head_bucket_error=$(aws s3api head-bucket --bucket "${bucket_name}" --region "${region}" 2>&1 > /dev/null)
	then
		return 0
	fi

	if [[ ${head_bucket_error} == *"(404)"* ]]
	then
		return 1
	fi

	echo "${head_bucket_error}" >&2

	exit 1
}

function log_in {
	local configuration_json_file="${1}"

	if aws sts get-caller-identity &> /dev/null
	then
		echo "Reusing the active AWS session."
	else
		echo "Attempting to login to your AWS account via SSO."

		aws sso login
	fi

	local account_id

	account_id=$(jq --raw-output '.account_id' "${configuration_json_file}")

	local session_account_id

	session_account_id=$(aws sts get-caller-identity --output text --query "Account")

	if [[ ${session_account_id} != "${account_id}" ]]
	then
		echo "The active AWS session is for the account ${session_account_id}, not the configured account ${account_id}. Set AWS_PROFILE to a profile for the account ${account_id} and run the script again." >&2

		exit 1
	fi

	echo "Using the AWS account ${account_id}."
}

function update_kubeconfig {
	local cluster_name="${1}"
	local cluster_terraform_stack="${2}"

	local region

	region=$(run_terraform "aws" "${cluster_terraform_stack}" output -raw region)

	aws eks update-kubeconfig \
		--name "${cluster_name}" \
		--region "${region}"
}

function validate_config_json {
	local configuration_json_file="${1}"

	local required_keys=(
		".account_id"
		".deployment_name"
		".gitops.repository.url"
		".region"
	)

	if has_remote_tfstate "${configuration_json_file}"
	then
		required_keys+=(
			".tfstate.bucket_name"
		)
	fi

	if jq --exit-status ".argocd.gateway" "${configuration_json_file}" &> /dev/null
	then
		required_keys+=(
			".argocd.gateway.hostname"
		)
	fi

	check_config_json "${configuration_json_file}" "${required_keys[@]}"
}