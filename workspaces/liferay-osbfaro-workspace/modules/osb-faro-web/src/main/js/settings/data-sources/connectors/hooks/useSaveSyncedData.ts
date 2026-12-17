import {SyncedDataSelection} from '../utils/types';
import {updateDataSourceEntities} from '../mutations/updateDataSourceEntities';
import {updateDataSourceFieldSelection} from '../mutations/updateDataSourceFieldSelection';
import {useState} from 'react';

export const useSaveSyncedData = ({groupId}: {groupId: string}) => {
	const [hasSaveSyncedDataError, setHasSaveSyncedDataError] = useState(false);
	const [isSavingSyncedData, setIsSavingSyncedData] = useState(false);

	const saveSyncedData = async ({
		id,
		selection,
	}: {
		id: string;
		selection: SyncedDataSelection;
	}) => {
		setIsSavingSyncedData(true);

		try {
			await updateDataSourceEntities({
				entities: Object.keys(selection).map((entityType) => ({
					enabled: true,
					entityType,
				})),
				groupId,
				id,
			});
			await updateDataSourceFieldSelection({
				fieldSelection: selection,
				groupId,
				id,
			});

			return true;
		}
		catch {
			setHasSaveSyncedDataError(true);
			setIsSavingSyncedData(false);

			return false;
		}
	};

	return {hasSaveSyncedDataError, isSavingSyncedData, saveSyncedData};
};
