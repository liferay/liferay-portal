#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	kubectl \
		create \
		secret \
		generic \
		"${SECRET_NAME}" \
		--dry-run=client \
		--from-literal="${SECRET_KEY}=${ACTIVATION_CODE}" \
		--output yaml | \
		kubectl \
			apply \
			--field-manager online-activation-workflow \
			--filename - \
			--force-conflicts \
			--server-side

	echo "The activation code was written to the secret ${SECRET_NAME}."
}

main