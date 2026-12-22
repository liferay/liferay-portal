#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	local last_activation_workflow_name
	local liferay_environment_status
	local timeout=$(($(date +%s) + WAIT_TIMEOUT_SECONDS))

	while true
	do
		if liferay_environment_status=$(timeout 10 kubectl get liferayenvironment "${LIFERAY_ENVIRONMENT_NAME}" --output jsonpath='{.status.lastActivationWorkflowName}|{.status.conditions[?(@.type=="Activated")].reason}|{.status.conditions[?(@.type=="Activated")].message}')
		then
			last_activation_workflow_name="${liferay_environment_status%%|*}"

			if [[ "${last_activation_workflow_name}" == "${WORKFLOW_NAME}" ]]
			then
				break
			fi
		fi

		if [ $(date +%s) -ge ${timeout} ]
		then
			_revert_and_fail "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} did not report an outcome for the offline activation bundle ${OFFLINE_ACTIVATION_BUNDLE} within ${WAIT_TIMEOUT_SECONDS} seconds"
		fi

		sleep 5
	done

	liferay_environment_status="${liferay_environment_status#*|}"

	local activated_message="${liferay_environment_status#*|}"
	local activated_reason="${liferay_environment_status%%|*}"

	if [[ "${activated_reason}" == Activated ]]
	then
		echo "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} was activated from the offline activation bundle ${OFFLINE_ACTIVATION_BUNDLE}"

		return
	fi

	if [[ "${activated_reason}" == AwaitingOfflineActivationBundle ]]
	then
		_revert_and_fail "The offline activation bundle ${OFFLINE_ACTIVATION_BUNDLE} does not exist in the marketplace directory of this namespace"
	fi

	_revert_and_fail "${activated_message}"
}

function _fail {
	printf "%s\n" "${@}" >&2

	printf "%s\n" "${@}" > /dev/termination-log

	exit 1
}

function _get_revert_patch {
	jq \
		--arg activation_requested_at "${PREVIOUS_ACTIVATION_REQUESTED_AT}" \
		--arg activation_requested_by "${PREVIOUS_ACTIVATION_REQUESTED_BY}" \
		--arg offline_activation_bundle "${PREVIOUS_OFFLINE_ACTIVATION_BUNDLE}" \
		--arg workflow_name "${WORKFLOW_NAME}" \
		--compact-output \
		--null-input \
		'
		def restore_annotation($name; $value):
			("/metadata/annotations/licensing.liferay.com~1" + $name) as $path |
			if $value == "" then {op: "remove", path: $path} else {op: "replace", path: $path, value: $value} end;

		[
			{op: "test", path: "/metadata/annotations/licensing.liferay.com~1activation-requested-by", value: $workflow_name},
			{op: "replace", path: "/spec/offlineActivationBundle", value: $offline_activation_bundle},
			restore_annotation("activation-requested-at"; $activation_requested_at),
			restore_annotation("activation-requested-by"; $activation_requested_by)
		]'
}

function _revert_and_fail {
	if [[ -z "${PREVIOUS_OFFLINE_ACTIVATION_BUNDLE}" ]] ||
	   [[ "${PREVIOUS_OFFLINE_ACTIVATION_BUNDLE}" == "${OFFLINE_ACTIVATION_BUNDLE}" ]]
	then
		_fail "${1}"
	fi

	if ! timeout \
			10 \
			kubectl \
			patch \
			liferayenvironment \
			"${LIFERAY_ENVIRONMENT_NAME}" \
			--patch "$(_get_revert_patch)" \
			--type json
	then
		_fail "${1}" "The previous offline activation bundle ${PREVIOUS_OFFLINE_ACTIVATION_BUNDLE} was not restored, because a newer activation request superseded this one or the LiferayEnvironment could not be patched"
	fi

	_fail "${1}" "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} was pointed back at the previous offline activation bundle ${PREVIOUS_OFFLINE_ACTIVATION_BUNDLE}"
}

main