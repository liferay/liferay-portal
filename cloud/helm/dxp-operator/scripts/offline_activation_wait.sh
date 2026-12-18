#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	local activated
	local last_activation_request

	while true
	do
		if activated=$(kubectl get liferayenvironment "${LIFERAY_ENVIRONMENT_NAME}" --output jsonpath='{.status.lastActivationRequest}|{.status.conditions[?(@.type=="Activated")].reason}|{.status.conditions[?(@.type=="Activated")].message}')
		then
			last_activation_request="${activated%%|*}"

			if [ "${last_activation_request}" = "${WORKFLOW_NAME}" ]
			then
				break
			fi
		fi

		sleep 5
	done

	activated="${activated#*|}"

	local activated_message="${activated#*|}"
	local activated_reason="${activated%%|*}"

	if [ "${activated_reason}" = "Activated" ]
	then
		echo "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} was activated from the offline activation bundle ${OFFLINE_ACTIVATION_BUNDLE}."

		return
	fi

	if [ "${activated_reason}" = "AwaitingOfflineActivationBundle" ]
	then
		_fail "The offline activation bundle ${OFFLINE_ACTIVATION_BUNDLE} does not exist in the marketplace directory of this namespace."
	fi

	_fail "${activated_message}"
}

function _fail {
	echo "${1}" >&2

	echo "${1}" > /dev/termination-log

	exit 1
}

main