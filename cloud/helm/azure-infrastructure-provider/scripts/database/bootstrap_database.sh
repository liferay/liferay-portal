#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	_wait_until "${DATABASE_HOST} did not become ready" _ping_server

	_run_bootstrap_sql

	_wait_until "${LIFERAY_DATABASE_USERNAME} could not be authenticated" _check_login

	echo "${LIFERAY_DATABASE_USERNAME} was authenticated successfully"
}

function _check_login {
	if [[ ${DATABASE_ENGINE} == mysql ]]
	then
		MYSQL_PWD="${LIFERAY_PASSWORD}" mysql \
			--connect-timeout 10 \
			--execute "SELECT 1" \
			--host "${DATABASE_HOST}" \
			--ssl-mode REQUIRED \
			--user "${LIFERAY_DATABASE_USERNAME}" \
			"${DATABASE_NAME}" > /dev/null 2>&1
	elif [[ ${DATABASE_ENGINE} == postgresql ]]
	then
		PGCONNECT_TIMEOUT=10 PGPASSWORD="${LIFERAY_PASSWORD}" PGSSLMODE=require psql \
			--command "SELECT 1" \
			--dbname "${DATABASE_NAME}" \
			--host "${DATABASE_HOST}" \
			--username "${LIFERAY_DATABASE_USERNAME}" > /dev/null 2>&1
	fi
}

function _ping_server {
	if [[ ${DATABASE_ENGINE} == mysql ]]
	then
		MYSQL_PWD="${DATABASE_ADMIN_PASSWORD}" mysqladmin \
			--connect-timeout 10 \
			--host "${DATABASE_HOST}" \
			--ssl-mode REQUIRED \
			--user "${DATABASE_ADMIN_USERNAME}" \
			ping
	elif [[ ${DATABASE_ENGINE} == postgresql ]]
	then
		pg_isready \
			--host "${DATABASE_HOST}" \
			--username "${DATABASE_ADMIN_USERNAME}"
	fi
}

function _run_bootstrap_sql {
	if [[ ${DATABASE_ENGINE} == mysql ]]
	then
		local liferay_password

		liferay_password=$(printf '%s' "${LIFERAY_PASSWORD}" | sed -e "s/\\\\/\\\\\\\\/g" -e "s/'/''/g")

		MYSQL_PWD="${DATABASE_ADMIN_PASSWORD}" mysql \
			--host "${DATABASE_HOST}" \
			--init-command "SET @database_name = '${DATABASE_NAME}', @liferay_database_password = '${liferay_password}', @liferay_database_username = '${LIFERAY_DATABASE_USERNAME}'" \
			--ssl-mode REQUIRED \
			--user "${DATABASE_ADMIN_USERNAME}" < "$(dirname "${0}")/bootstrap-database.sql"
	elif [[ ${DATABASE_ENGINE} == postgresql ]]
	then
		PGPASSWORD=$(cat /entra/token) PGSSLMODE=require psql \
			--dbname "${DATABASE_NAME}" \
			--file "$(dirname "${0}")/bootstrap-database.sql" \
			--host "${DATABASE_HOST}" \
			--set ON_ERROR_STOP=1 \
			--set bootstrap_username="${DATABASE_ADMIN_USERNAME}" \
			--set database_name="${DATABASE_NAME}" \
			--set liferay_database_password="${LIFERAY_PASSWORD}" \
			--set liferay_database_username="${LIFERAY_DATABASE_USERNAME}" \
			--username "${DATABASE_ADMIN_USERNAME}"
	fi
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