#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	mkdir -p /helm-plugins/cxdescriptor/bin

	cp /cxdescriptor/plugin.yaml /helm-plugins/cxdescriptor

	cp /cxdescriptor/cxdescriptor.sh /ko-app/crane /helm-plugins/cxdescriptor/bin

	chmod 755 /helm-plugins/cxdescriptor/bin/*

	cp /busybox/busybox /cxdescriptor-busybox
}

main "${@}"