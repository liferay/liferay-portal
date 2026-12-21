import ClayButton from '@clayui/button';
import ClayIcon from 'shared/components/Icon';
import EditSyncedDataModal from './EditSyncedDataModal';
import ErrorAlert from './ErrorAlert';
import Loading from 'shared/components/Loading';
import React from 'react';
import {Card} from 'shared/components/revamping/Card';
import {countSelectedItems} from '../utils/syncedDataSelection';
import {getPluralMessage} from 'shared/util/lang';
import {SyncedDataFilterValues, SyncedDataSelection} from '../utils/types';
import {useModal} from '@clayui/modal';
import {useSyncedData} from '../hooks/useSyncedData';

interface ISyncedDataCardProps {
	dataSourceId: string;
	filterValues: SyncedDataFilterValues;
	groupId: string;
	onSelectionChange: (
		selection: SyncedDataSelection,
		filterValues: SyncedDataFilterValues
	) => void;
	selection: SyncedDataSelection;
}

export const SyncedDataCard: React.FC<ISyncedDataCardProps> = ({
	dataSourceId,
	filterValues,
	groupId,
	onSelectionChange,
	selection,
}) => {
	const {hasSyncedDataError, isLoadingSyncedData, syncedDataEntities} =
		useSyncedData({groupId, id: dataSourceId});
	const {observer, onOpenChange, open} = useModal();

	const handleSelect = (
		newSelection: SyncedDataSelection,
		newFilterValues: SyncedDataFilterValues
	) => {
		onSelectionChange(newSelection, newFilterValues);

		onOpenChange(false);
	};

	if (isLoadingSyncedData) {
		return <Loading />;
	}

	if (hasSyncedDataError || !syncedDataEntities) {
		return (
			<Card title={Liferay.Language.get('synced-data')}>
				<ErrorAlert
					message={Liferay.Language.get(
						'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
					)}
				/>
			</Card>
		);
	}

	return (
		<Card innerPadding={false} title={Liferay.Language.get('synced-data')}>
			<div className="pb-4 pt-2 px-4">
				<p className="text-secondary">
					{Liferay.Language.get(
						'select-the-entities-and-fields-you-would-like-to-sync-to-liferay-data-platform'
					)}
				</p>

				<div className="align-items-center border d-flex p-3 rounded">
					<ClayIcon className="mr-3 text-secondary" symbol="cards2" />

					<span className="flex-grow-1 text-dark text-weight-semi-bold">
						{getPluralMessage(
							Liferay.Language.get('x-item-selected'),
							Liferay.Language.get('x-items-selected'),
							countSelectedItems(selection)
						)}
					</span>

					<ClayButton
						displayType="secondary"
						onClick={() => onOpenChange(true)}
						size="sm"
					>
						{Liferay.Language.get('select')}
					</ClayButton>
				</div>
			</div>

			{open && (
				<EditSyncedDataModal
					dataSourceId={dataSourceId}
					entities={syncedDataEntities}
					groupId={groupId}
					initialFilterValues={filterValues}
					initialSelection={selection}
					observer={observer}
					onCancel={() => onOpenChange(false)}
					onSelect={handleSelect}
				/>
			)}
		</Card>
	);
};

export default SyncedDataCard;
