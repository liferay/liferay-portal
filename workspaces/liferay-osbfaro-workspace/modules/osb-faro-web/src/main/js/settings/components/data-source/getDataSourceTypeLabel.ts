import {getDataSourceDescriptor} from './getDataSourceDescriptor';
import {IntegrationType} from './types';

const INTEGRATION_TYPE_LABELS: Record<IntegrationType, string> = {
	[IntegrationType.AppConnector]: Liferay.Language.get('app-connector'),
	[IntegrationType.Csv]: Liferay.Language.get('csv'),
	[IntegrationType.Native]: Liferay.Language.get('native'),
	[IntegrationType.Webhook]: Liferay.Language.get('webhook'),
};

export function getDataSourceTypeLabel(providerType?: string): string {
	const descriptor = getDataSourceDescriptor(providerType);

	return descriptor
		? INTEGRATION_TYPE_LABELS[descriptor.integrationType]
		: '';
}
