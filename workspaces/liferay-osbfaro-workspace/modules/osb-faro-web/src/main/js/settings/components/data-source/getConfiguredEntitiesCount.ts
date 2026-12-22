import {DataSource} from 'shared/util/records';
import {getDataSourceDescriptor} from './getDataSourceDescriptor';
import {getDataSourceStatusDisplay} from './getDataSourceStatusDisplay';

export function getConfiguredEntitiesCount(
	dataSource: DataSource
): number | null {
	const descriptor = getDataSourceDescriptor(dataSource.providerType);

	const getConfiguredEntities = descriptor?.getConfiguredEntities;

	if (
		!getConfiguredEntities ||
		descriptor?.hasLegacyConfiguration?.(dataSource) === false
	) {
		return null;
	}

	if (!getDataSourceStatusDisplay(dataSource).active) {
		return 0;
	}

	return Object.values(getConfiguredEntities(dataSource)).filter(Boolean)
		.length;
}
