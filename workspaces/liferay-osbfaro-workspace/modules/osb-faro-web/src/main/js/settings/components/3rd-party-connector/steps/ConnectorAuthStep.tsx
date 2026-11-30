import ConnectorAuth from '../ConnectorAuth';
import React from 'react';
import {ConnectorConfig} from '../types';
import {Routes, toRoute} from 'shared/util/router';
import {updateSearchParams} from 'settings/components/base-page/utis';
import {useHistoryAdapter} from 'shared/hooks/useHistoryAdapter';
import {useWizardPage} from '../../base-page/WizardPageContext';

interface IConnectorAuthStepProps {
	config: ConnectorConfig;
	groupId: string;
	onNext: () => void;
}

const ConnectorAuthStep = ({
	config,
	groupId,
	onNext,
}: IConnectorAuthStepProps) => {
	const {dataSource} = useWizardPage();
	const history = useHistoryAdapter();

	const handleCancel = () => {
		history.push(
			toRoute(Routes.SETTINGS_DATA_SOURCE_LIST, {
				groupId,
			})
		);
	};

	if (!dataSource) {
		return (
			<ConnectorAuth
				buttonProps={{block: true}}
				config={config}
				groupId={groupId}
				onCancel={handleCancel}
				onSubmit={(createdDataSource) => {
					updateSearchParams(
						history,
						'dataSourceId',
						createdDataSource.id
					);
					onNext();
				}}
			/>
		);
	}

	return (
		<ConnectorAuth
			buttonProps={{block: true}}
			config={config}
			dataSource={dataSource}
			groupId={groupId}
			onCancel={handleCancel}
			onSubmit={onNext}
		/>
	);
};

export {ConnectorAuthStep};
