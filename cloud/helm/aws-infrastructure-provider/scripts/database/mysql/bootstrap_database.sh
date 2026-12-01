#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	_wait_until "${DATABASE_HOST} did not become ready" _ping_server

	_run_bootstrap_sql

	_wait_until "${LIFERAY_DATABASE_USERNAME} could not be authenticated" _check_login

	echo "${LIFERAY_DATABASE_USERNAME} authenticated successfully"
}

function _check_login {
	MYSQL_PWD="${LIFERAY_PASSWORD}" mysql \
		--connect-timeout 10 \
		--execute "SELECT 1" \
		--host "${DATABASE_HOST}" \
		--ssl-mode REQUIRED \
		--user "${LIFERAY_DATABASE_USERNAME}" \
		"${DATABASE_NAME}" > /dev/null 2>&1
}

function _ping_server {
	MYSQL_PWD="${DATABASE_ADMIN_PASSWORD}" mysqladmin \
		--connect-timeout 10 \
		--host "${DATABASE_HOST}" \
		--ssl-mode REQUIRED \
		--user "${DATABASE_ADMIN_USERNAME}" \
		ping
}

function _run_bootstrap_sql {
	local liferay_password

	liferay_password=$(printf '%s' "${LIFERAY_PASSWORD}" | sed --expression "s/\\\\/\\\\\\\\/g" --expression "s/'/''/g")

	MYSQL_PWD="${DATABASE_ADMIN_PASSWORD}" mysql \
		--host "${DATABASE_HOST}" \
		--init-command "SET @database_name = '${DATABASE_NAME}', @liferay_database_password = '${liferay_password}', @liferay_database_username = '${LIFERAY_DATABASE_USERNAME}'" \
		--ssl-mode REQUIRED \
		--user "${DATABASE_ADMIN_USERNAME}" \
		"${DATABASE_NAME}" < "$(dirname "${0}")/bootstrap-database.sql"
}

function _wait_until {
	local message="${1}"
	local timeout=$(($(date +%s) + 600))

	shift

	until "${@}"
	do
		if [ $(date +%s) -ge ${timeout} ]
		then
			echo "${message}" >&2

			exit 1
		fi

		sleep 2
	done
}

main