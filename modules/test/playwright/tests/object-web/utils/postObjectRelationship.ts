/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	ObjectDefinition,
	ObjectRelationship,
	ObjectRelationshipAPI,
} from '@liferay/object-admin-rest-client-js/v1_0';

import {DataApiHelpers} from '../../../helpers/ApiHelpers';
import {getFreshObjectRelationshipName} from './getFreshObjectRelationshipName';

export async function postObjectRelationship({
	apiHelpers,
	deletionType,
	label,
	objectDefinition1,
	objectDefinition2,
	type,
}: {
	apiHelpers: DataApiHelpers;
	deletionType?: ObjectRelationship['deletionType'];
	label?: string;
	objectDefinition1: ObjectDefinition;
	objectDefinition2: ObjectDefinition;
	type: ObjectRelationship['type'];
}): Promise<ObjectRelationship> {
	const name = await getFreshObjectRelationshipName(apiHelpers, [
		objectDefinition1.externalReferenceCode!,
		objectDefinition2.externalReferenceCode!,
	]);

	const objectRelationshipAPIClient = await apiHelpers.buildRestClient(
		ObjectRelationshipAPI
	);

	const {body: objectRelationship} =
		await objectRelationshipAPIClient.postObjectDefinitionByExternalReferenceCodeObjectRelationship(
			objectDefinition1.externalReferenceCode!,
			{
				deletionType,
				label: {en_US: label ?? name},
				name,
				objectDefinitionExternalReferenceCode1:
					objectDefinition1.externalReferenceCode,
				objectDefinitionExternalReferenceCode2:
					objectDefinition2.externalReferenceCode,
				objectDefinitionId1: objectDefinition1.id,
				objectDefinitionId2: objectDefinition2.id,
				objectDefinitionName2: objectDefinition2.name,
				type,
			}
		);

	apiHelpers.data.push({
		id: objectRelationship.id,
		type: 'objectRelationship',
	});

	return objectRelationship;
}
