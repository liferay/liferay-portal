import sendRequest from 'shared/util/request';

export const updateDataSourceEntities = ({
	entities,
	groupId,
	id,
}: {
	entities: {
		enabled: boolean;
		entityType: string;
		filterValues?: string[];
	}[];
	groupId: string;
	id: string;
}): Promise<void> =>
	sendRequest({
		data: {entities},
		method: 'PATCH',
		path: `contacts/${groupId}/data_source/${id}/entities`,
	});
