import {DataSource} from 'shared/util/records';
import {getDataSourceDescriptor} from './getDataSourceDescriptor';
import {getDataSourceStatusDisplay} from './getDataSourceStatusDisplay';

export function getConfiguredEntitiesCount(
	dataSource: DataSource
): number | null {
	const getConfiguredEntities = getDataSourceDescriptor(
		dataSource.providerType
	)?.getConfiguredEntities;

	if (!getConfiguredEntities) {
		return null;
	}

	if (!getDataSourceStatusDisplay(dataSource).active) {
		return 0;
	}

	return Object.values(getConfiguredEntities(dataSource)).filter(Boolean)
		.length;
}
