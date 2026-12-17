import sendRequest from 'shared/util/request';
import {SyncedDataSelection} from '../utils/types';

export const updateDataSourceFieldSelection = ({
	fieldSelection,
	groupId,
	id,
}: {
	fieldSelection: SyncedDataSelection;
	groupId: string;
	id: string;
}): Promise<void> =>
	sendRequest({
		data: {fieldSelection},
		method: 'PATCH',
		path: `contacts/${groupId}/data_source/${id}/field-selection`,
	});
