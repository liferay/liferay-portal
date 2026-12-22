#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	if ! _is_file_name "${OFFLINE_ACTIVATION_BUNDLE}"
	then
		_fail "The offline activation bundle \"${OFFLINE_ACTIVATION_BUNDLE}\" is an invalid file name. Use only letters, digits, dots, hyphens and underscores, with no \"..\" anywhere and not \".\" alone."
	fi

	local liferay_environment_json

	if ! liferay_environment_json=$(kubectl get liferayenvironment "${LIFERAY_ENVIRONMENT_NAME}" --output json)
	then
		_fail "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} could not be read from this namespace."
	fi

	if [[ "$(printf "%s" "${liferay_environment_json}" | jq ".spec.offline")" != true ]]
	then
		_fail "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} does not activate offline."
	fi

	printf "%s" "${liferay_environment_json}" | jq --join-output '.metadata.annotations["licensing.liferay.com/activation-requested-at"] // ""' > /tmp/previous-activation-requested-at

	printf "%s" "${liferay_environment_json}" | jq --join-output '.metadata.annotations["licensing.liferay.com/activation-requested-by"] // ""' > /tmp/previous-activation-requested-by

	local previous_offline_activation_bundle

	previous_offline_activation_bundle=$(printf "%s" "${liferay_environment_json}" | jq --join-output '.spec.offlineActivationBundle // ""')

	if ! _is_file_name "${previous_offline_activation_bundle}"
	then
		previous_offline_activation_bundle=""
	fi

	printf "%s" "${previous_offline_activation_bundle}" > /tmp/previous-offline-activation-bundle
}

function _fail {
	echo "${1}" >&2

	echo "${1}" > /dev/termination-log

	exit 1
}

function _is_file_name {
	local file_name_regex='^\.?[A-Za-z0-9_-]+(\.[A-Za-z0-9_-]+)*\.?$'

	if [[ "${1}" =~ ${file_name_regex} ]]
	then
		return 0
	fi

	return 1
}

main