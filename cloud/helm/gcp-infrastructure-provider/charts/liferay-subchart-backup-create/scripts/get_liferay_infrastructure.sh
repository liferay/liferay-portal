#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	local liferay_infrastructure_json

	liferay_infrastructure_json=$( \
		kubectl \
			get \
			liferayinfrastructure \
			--output json \
			| jq ".items[0]")

	echo "${liferay_infrastructure_json}" | jq --raw-output ".spec.environmentId" > /tmp/environment-id.txt
	echo "${liferay_infrastructure_json}" | jq --raw-output ".metadata.name" > /tmp/liferay-infrastructure-name.txt
	echo "${liferay_infrastructure_json}" | jq --raw-output ".metadata.uid" > /tmp/liferay-infrastructure-uid.txt
	echo "${liferay_infrastructure_json}" | jq --raw-output ".spec.projectId" > /tmp/project-id.txt
	echo "${liferay_infrastructure_json}" | jq --raw-output ".spec.retainData != false" > /tmp/retain-data.txt
}

main