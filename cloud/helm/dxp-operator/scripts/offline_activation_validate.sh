#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	local file_name_regex='^\.?[A-Za-z0-9_-]+(\.[A-Za-z0-9_-]+)*\.?$'

	if [[ ! "${OFFLINE_ACTIVATION_BUNDLE}" =~ ${file_name_regex} ]]
	then
		_fail "The offline activation bundle \"${OFFLINE_ACTIVATION_BUNDLE}\" is an invalid file name. Use only letters, digits, dots, hyphens and underscores, with no \"..\" anywhere and not \".\" alone."
	fi

	local offline

	if ! offline=$(kubectl get liferayenvironment "${LIFERAY_ENVIRONMENT_NAME}" --output jsonpath="{.spec.offline}")
	then
		_fail "The LiferayEnvironment ${LIFERAY_ENVIRONMENT_NAME} could not be read from this namespace."
	fi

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