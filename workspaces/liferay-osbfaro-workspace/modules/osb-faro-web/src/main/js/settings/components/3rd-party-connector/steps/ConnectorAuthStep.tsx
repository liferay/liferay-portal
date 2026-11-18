import ConnectorAuth from '../ConnectorAuth';
import React from 'react';
import {ConnectorConfig} from '../types';
import {updateSearchParams} from 'settings/components/base-page/utis';
import {useWizardPage} from '../../base-page/WizardPageContext';
import {usePageConfig} from 'shared/context/pageConfig';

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
	const {dataSourcesURL} = usePageConfig();

	const handleCancel = () => {
		Liferay.Util.navigate(dataSourcesURL);
	};

	if (!dataSource) {
		return (
			<ConnectorAuth
				buttonProps={{block: true}}
				config={config}
				groupId={groupId}
				onCancel={handleCancel}
				onSubmit={(createdDataSource) => {
					updateSearchParams('dataSourceId', createdDataSource.id);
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
