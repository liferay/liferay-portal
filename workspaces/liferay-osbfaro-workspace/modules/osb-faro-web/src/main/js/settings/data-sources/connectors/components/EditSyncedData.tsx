import ClayButton from '@clayui/button';
import EditSyncedDataModal from './EditSyncedDataModal';
import React from 'react';
import {SyncedDataFilterValues, SyncedDataSelection} from '../utils/types';
import {useModal} from '@clayui/modal';
import {useSaveSyncedData} from '../hooks/useSaveSyncedData';
import {useSyncedData} from '../hooks/useSyncedData';

interface IEditSyncedDataProps {
	dataSourceId: string;
	fieldSelectionEnabled: boolean;
	groupId: string;
	onSave: () => void;
}

export const EditSyncedData: React.FC<IEditSyncedDataProps> = ({
	dataSourceId,
	fieldSelectionEnabled,
	groupId,
	onSave,
}) => {
	const {savedFilterValues, savedSelection, syncedDataEntities} =
		useSyncedData({groupId, id: dataSourceId});
	const {hasSaveSyncedDataError, isSavingSyncedData, saveSyncedData} =
		useSaveSyncedData({groupId});
	const {observer, onOpenChange, open} = useModal();

	const handleSelect = async (
		selection: SyncedDataSelection,
		filterValues: SyncedDataFilterValues
	) => {
		if (
			await saveSyncedData({
				fieldSelectionEnabled,
				filterValues,
				id: dataSourceId,
				savedSelection,
				selection,
			})
		) {
			onOpenChange(false);
			onSave();
		}
	};

	return (
		<>
			<ClayButton
				disabled={!syncedDataEntities}
				displayType="secondary"
				onClick={() => onOpenChange(true)}
				size="sm"
			>
				{Liferay.Language.get('edit-synced-data')}
			</ClayButton>

			{open && syncedDataEntities && (
				<EditSyncedDataModal
					dataSourceId={dataSourceId}
					entities={syncedDataEntities}
					errorMessage={
						hasSaveSyncedDataError
							? Liferay.Language.get(
									'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
								)
							: undefined
					}
					groupId={groupId}
					initialFilterValues={savedFilterValues}
					initialSelection={savedSelection}
					isSaving={isSavingSyncedData}
					observer={observer}
					onCancel={() => onOpenChange(false)}
					onSelect={handleSelect}
				/>
			)}
		</>
	);
};

export default EditSyncedData;
