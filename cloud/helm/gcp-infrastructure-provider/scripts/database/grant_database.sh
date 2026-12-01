#!/bin/sh

set -o errexit
set -o nounset
set -o pipefail

function main {
	local scripts_dir

	scripts_dir=$(dirname "${0}")

	sh "${scripts_dir}/check_database_login.sh"

	if [[ ${DATABASE_ENGINE} == mysql ]]
	then
		mysql \
			--host 127.0.0.1 \
			--init-command "SET @database_name = '${DATABASE_NAME}', @liferay_database_username = '${LIFERAY_DATABASE_USERNAME}'" \
			--user "${DATABASE_USERNAME}" < "${scripts_dir}/grant-database.sql"
	elif [[ ${DATABASE_ENGINE} == postgresql ]]
	then
		PGPASSWORD=iam psql \
			--dbname "${DATABASE_NAME}" \
			--file "${scripts_dir}/grant-database.sql" \
			--host 127.0.0.1 \
			--set ON_ERROR_STOP=1 \
			--set database_name="${DATABASE_NAME}" \
			--set liferay_database_username="${LIFERAY_DATABASE_USERNAME}" \
			--username "${DATABASE_USERNAME}"
	fi
}

main