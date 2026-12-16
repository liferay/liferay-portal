#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	case "${OFFLINE_ACTIVATION_BUNDLE}" in
		"" | *..* | *[!A-Za-z0-9._-]*)
			_fail "The offline activation bundle \"${OFFLINE_ACTIVATION_BUNDLE}\" is not a file name. Use only letters, digits, dots, hyphens and underscores, and no \"..\"."
			;;
	esac

	local offline

	offline=$(kubectl get liferayenvironment "${LIFERAY_ENVIRONMENT_NAME}" --output jsonpath="{.spec.offline}")

	if [ "${offline}" != "true" ]
	then
		_fail "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} does not activate offline."
	fi
}

function _fail {
	echo "${1}" >&2

	echo "${1}" > /dev/termination-log

	exit 1
}

main