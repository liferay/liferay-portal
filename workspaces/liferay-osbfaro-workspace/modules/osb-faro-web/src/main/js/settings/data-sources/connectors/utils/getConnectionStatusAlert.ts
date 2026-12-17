import {DataSource} from 'shared/util/records';
import {DataSourceStates, DataSourceStatuses} from 'shared/util/constants';

export interface ConnectionStatusAlert {
	displayType: 'danger' | 'warning';
	message: string;
	title: string;
}

export const getConnectionStatusAlert = (
	dataSource: DataSource
): ConnectionStatusAlert | undefined => {
	if (dataSource.state === DataSourceStates.CredentialsInvalid) {
		return {
			displayType: 'danger',
			message: Liferay.Language.get(
				'the-credentials-are-invalid-or-have-expired.-verify-your-credentials-and-try-again'
			),
			title: Liferay.Language.get('error'),
		};
	}

	if (dataSource.status !== DataSourceStatuses.Active) {
		return {
			displayType: 'warning',
			message: Liferay.Language.get(
				'data-is-no-longer-being-received-reconnect-to-resume-syncing'
			),
			title: Liferay.Language.get('warning'),
		};
	}

	return undefined;
};
