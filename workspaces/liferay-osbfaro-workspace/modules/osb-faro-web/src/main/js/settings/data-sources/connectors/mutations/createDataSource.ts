import sendRequest from 'shared/util/request';

export const createDataSource = ({
	authScheme,
	groupId,
	inputs,
	name,
	providerType,
}: {
	authScheme: string;
	groupId: string;
	inputs: {[key: string]: string};
	name: string;
	providerType: string;
}): Promise<{id: string}> =>
	sendRequest({
		data: {authScheme, inputs, name, providerType},
		method: 'POST',
		path: `contacts/${groupId}/data_source`,
	});
