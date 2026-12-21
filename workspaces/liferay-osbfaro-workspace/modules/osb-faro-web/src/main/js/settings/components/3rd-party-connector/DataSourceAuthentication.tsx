import {Card} from 'shared/components/revamping/Card';
import ClayForm, {ClayInput} from '@clayui/form';
import ClayLayout from '@clayui/layout';
import DataSourceTokenSection from './DataSourceTokenSection';
import LearnMore from './LearnMore';
import React from 'react';
import {ConnectorConfig} from './types';
import {CopyInputValue} from '../CopyInputValue';
import {DataSource} from 'shared/util/records';
import {getConnectorEndpointURL} from './getConnectorEndpointURL';

interface IReadOnlyFieldProps {
	id: string;
	label: string;
	value: string;
}

const ReadOnlyField: React.FC<IReadOnlyFieldProps> = ({id, label, value}) => (
	<ClayForm.Group>
		<label htmlFor={id}>{label}</label>

		<ClayInput id={id} readOnly value={value} />
	</ClayForm.Group>
);

interface IDataSourceAuthenticationProps {
	canManageTokens: boolean;
	config: ConnectorConfig;
	dataSource: DataSource;
	groupId: string;
}

const DataSourceAuthentication: React.FC<IDataSourceAuthenticationProps> = ({
	canManageTokens,
	config,
	dataSource,
	groupId,
}) => {
	const dataSourceId = dataSource.id ?? '';

	return (
		<>
			<LearnMore>
				{Liferay.Language.get(
					'manage-how-liferay-data-platform-connects-to-this-data-source'
				)}
			</LearnMore>

			<Card.SubHeader
				title={Liferay.Language.get('data-source-details')}
			/>

			<ClayLayout.Row className="mt-3">
				<ClayLayout.Col size={6}>
					<CopyInputValue
						disabled={false}
						title={Liferay.Language.get('endpoint-url')}
						value={getConnectorEndpointURL(config, dataSourceId)}
					/>
				</ClayLayout.Col>

				<ClayLayout.Col size={6}>
					<DataSourceTokenSection
						canManageTokens={canManageTokens}
						dataSourceId={dataSourceId}
						groupId={groupId}
						type={config.slug}
					/>
				</ClayLayout.Col>
			</ClayLayout.Row>

			<ClayLayout.Row>
				<ClayLayout.Col size={6}>
					<ReadOnlyField
						id="data-source-source"
						label={Liferay.Language.get('source')}
						value={config.displayName}
					/>
				</ClayLayout.Col>

				<ClayLayout.Col size={6}>
					<ReadOnlyField
						id="data-source-id"
						label={Liferay.Language.get('data-source-id')}
						value={dataSourceId}
					/>
				</ClayLayout.Col>
			</ClayLayout.Row>
		</>
	);
};

export default DataSourceAuthentication;
