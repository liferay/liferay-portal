import ClayIcon from 'shared/components/Icon';
import ClayLabel from '@clayui/label';
import ClayList from '@clayui/list';
import ClaySticker from '@clayui/sticker';
import React from 'react';
import {getEntityIcon} from '../utils/getEntityIcon';

interface ISyncedDataEntityItemProps {
	entityType: string;
	isSyncing: boolean;
	label: string;
}

export const SyncedDataEntityItem: React.FC<ISyncedDataEntityItemProps> = ({
	entityType,
	isSyncing,
	label,
}) => (
	<ClayList.Item flex>
		<ClayList.ItemField>
			<ClaySticker displayType="unstyled">
				<ClayIcon
					className="text-secondary"
					symbol={getEntityIcon(entityType)}
				/>
			</ClaySticker>
		</ClayList.ItemField>

		<ClayList.ItemField className="justify-content-center" expand>
			<ClayList.ItemTitle>{label}</ClayList.ItemTitle>
		</ClayList.ItemField>

		<ClayList.ItemField className="justify-content-center">
			<ClayLabel
				displayType={isSyncing ? 'success' : 'secondary'}
				inverse
			>
				{isSyncing
					? Liferay.Language.get('syncing')
					: Liferay.Language.get('not-synced')}
			</ClayLabel>
		</ClayList.ItemField>
	</ClayList.Item>
);

export default SyncedDataEntityItem;
