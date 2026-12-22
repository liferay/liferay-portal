import {SyncedDataFilterValues, SyncedDataSelection} from '../utils/types';
import {updateDataSourceEntities} from '../mutations/updateDataSourceEntities';
import {updateDataSourceFieldSelection} from '../mutations/updateDataSourceFieldSelection';
import {useState} from 'react';

export const useSaveSyncedData = ({groupId}: {groupId: string}) => {
	const [hasSaveSyncedDataError, setHasSaveSyncedDataError] = useState(false);
	const [isSavingSyncedData, setIsSavingSyncedData] = useState(false);

	const saveSyncedData = async ({
		fieldSelectionEnabled,
		filterValues,
		id,
		savedSelection = {},
		selection,
	}: {
		fieldSelectionEnabled: boolean;
		filterValues: SyncedDataFilterValues;
		id: string;
		savedSelection?: SyncedDataSelection;
		selection: SyncedDataSelection;
	}) => {
		setHasSaveSyncedDataError(false);
		setIsSavingSyncedData(true);

		const deselectedEntityTypes = Object.keys(savedSelection).filter(
			(entityType) => !selection[entityType]
		);

		try {
			await updateDataSourceEntities({
				entities: [
					...Object.keys(selection).map((entityType) => ({
						enabled: true,
						entityType,
						filterValues: filterValues[entityType],
					})),
					...deselectedEntityTypes.map((entityType) => ({
						enabled: false,
						entityType,
					})),
				],
				groupId,
				id,
			});

			if (fieldSelectionEnabled) {
				await updateDataSourceFieldSelection({
					fieldSelection: selection,
					groupId,
					id,
				});
			}

			return true;
		}
		catch {
			setHasSaveSyncedDataError(true);

			return false;
		}
		finally {
			setIsSavingSyncedData(false);
		}
	};

	return {hasSaveSyncedDataError, isSavingSyncedData, saveSyncedData};
};
