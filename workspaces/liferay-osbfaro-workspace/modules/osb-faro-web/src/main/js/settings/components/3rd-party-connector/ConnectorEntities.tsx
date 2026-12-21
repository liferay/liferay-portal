import ClayIcon from 'shared/components/Icon';
import ClayList from '@clayui/list';
import ClaySticker from '@clayui/sticker';
import Label from '@clayui/label';
import React from 'react';
import {
	ConnectorEntityCount,
	ConnectorEntityDescriptor,
	ConnectorStatus,
} from './types';
import {getEntityDisplay} from './getEntityDisplay';
import {NO_DATA_VALUE} from 'shared/util/constants';
import {sub} from 'shared/util/lang';
import {toLocale} from 'shared/util/numbers';

interface IConnectorEntitiesProps {
	connectorStatus?: ConnectorStatus;
	entities: ConnectorEntityDescriptor[];
	labelledCounts?: {[entity: string]: ConnectorEntityCount[] | null};
	showActiveEntityStatus?: boolean;
	syncedCounts: {[entity: string]: number | undefined};
}

const getStatusLabel = (configured: boolean, showActive: boolean) => {
	if (showActive) {
		return configured
			? Liferay.Language.get('active')
			: Liferay.Language.get('inactive');
	}

	return configured
		? Liferay.Language.get('configured')
		: Liferay.Language.get('unconfigured');
};

const ConnectorEntities: React.FC<IConnectorEntitiesProps> = ({
	connectorStatus,
	entities,
	labelledCounts = {},
	showActiveEntityStatus = false,
	syncedCounts,
}) => (
	<ClayList className="mb-0">
		{entities.map(
			({description, entity, fetchCounts, label: customLabel}) => {
				const {icon, label: defaultLabel} = getEntityDisplay(entity);
				const label = customLabel ?? defaultLabel;
				const labelled = labelledCounts[entity];
				const count = labelled
					? labelled.reduce((total, {value}) => total + value, 0)
					: syncedCounts[entity];
				const connected =
					connectorStatus !== ConnectorStatus.Disconnected;
				const configured = showActiveEntityStatus
					? connected
					: connected && typeof count === 'number' && count > 0;

				return (
					<ClayList.Item flex key={entity}>
						<ClayList.ItemField>
							<ClaySticker displayType="unstyled">
								<ClayIcon
									className="text-secondary"
									symbol={icon}
								/>
							</ClaySticker>
						</ClayList.ItemField>

						<ClayList.ItemField expand>
							<ClayList.ItemTitle>{label}</ClayList.ItemTitle>

							{description && (
								<ClayList.ItemText>
									{description}
								</ClayList.ItemText>
							)}

							{fetchCounts && (
								<ClayList.ItemText>
									{labelled
										? labelled
												.map(
													({label: countLabel}) =>
														countLabel
												)
												.join(' | ')
										: NO_DATA_VALUE}
								</ClayList.ItemText>
							)}

							{!fetchCounts &&
								typeof count === 'number' &&
								count >= 0 && (
									<ClayList.ItemText>
										{sub(
											Liferay.Language.get(
												'x-items-synced'
											),
											[toLocale(count)]
										)}
									</ClayList.ItemText>
								)}
						</ClayList.ItemField>

						<ClayList.ItemField className="justify-content-center">
							<Label
								displayType={
									configured ? 'success' : 'secondary'
								}
								inverse
							>
								{getStatusLabel(
									configured,
									showActiveEntityStatus
								)}
							</Label>
						</ClayList.ItemField>
					</ClayList.Item>
				);
			}
		)}
	</ClayList>
);

export default ConnectorEntities;
