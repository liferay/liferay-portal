import {ConnectorAuthStep} from '../../steps/ConnectorAuthStep';
import {ConnectorConfig} from '../../types';
import {IntegrationType} from 'settings/components/data-source/types';
import {render} from '@testing-library/react';
import {updateSearchParams} from 'settings/components/base-page/utis';
import {WorkspacePage} from 'test/mock-page-context';

const useWizardPageMock = jest.fn();

jest.mock('settings/components/base-page/WizardPageContext', () => ({
	useWizardPage: () => useWizardPageMock(),
}));

jest.mock('settings/components/base-page/utis', () => ({
	updateSearchParams: jest.fn(),
}));

const connectorAuthSpy = jest.fn();

jest.mock('settings/components/3rd-party-connector/ConnectorAuth', () => ({
	__esModule: true,
	default: (props: any) => {
		connectorAuthSpy(props);
		return null;
	},
}));

const buildConfig = (
	overrides: Partial<ConnectorConfig> = {}
): ConnectorConfig => ({
	columns: [],
	displayName: 'Acme',
	endpointPath: '/api/acme',
	entities: [],
	integrationType: IntegrationType.Webhook,
	languages: {
		connectDescription: 'connectDescription',
		connectTitle: 'connectTitle',
		endpointHelper: 'endpointHelper',
		endpointLabel: 'endpointLabel',
		tokenLabel: 'tokenLabel',
	},
	singleton: false,
	slug: 'acme',
	type: 'ACME',
	...overrides,
});

const originalLocation = window.location;

const navigate = Liferay.Util.navigate as jest.Mock;

describe('ConnectorAuthStep', () => {
	beforeAll(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: {...originalLocation},
		});
	});

	afterAll(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: originalLocation,
		});
	});

	beforeEach(() => {
		navigate.mockClear();
		connectorAuthSpy.mockClear();
		(updateSearchParams as jest.Mock).mockClear();

		useWizardPageMock.mockReturnValue({dataSource: undefined});
	});

	it('renders ConnectorAuth without a dataSource when the wizard has none', () => {
		render(
			<WorkspacePage>
				<ConnectorAuthStep
					config={buildConfig()}
					groupId="23"
					onNext={jest.fn()}
				/>
			</WorkspacePage>
		);

		const props = connectorAuthSpy.mock.calls[0][0];

		expect(props.dataSource).toBeUndefined();
		expect(props.config.slug).toBe('acme');
		expect(props.groupId).toBe('23');
	});

	it('updates the dataSourceId search param and advances after creating a data source', () => {
		const onNext = jest.fn();

		render(
			<WorkspacePage>
				<ConnectorAuthStep
					config={buildConfig()}
					groupId="23"
					onNext={onNext}
				/>
			</WorkspacePage>
		);

		const props = connectorAuthSpy.mock.calls[0][0];

		props.onSubmit({id: 'new-id'});

		expect(updateSearchParams).toHaveBeenCalledWith(
			'dataSourceId',
			'new-id'
		);
		expect(onNext).toHaveBeenCalled();
	});

	it('passes the wizard data source through and uses onNext as onSubmit when present', () => {
		const onNext = jest.fn();
		const dataSource = {id: 'existing'};

		useWizardPageMock.mockReturnValue({dataSource});

		render(
			<WorkspacePage>
				<ConnectorAuthStep
					config={buildConfig()}
					groupId="23"
					onNext={onNext}
				/>
			</WorkspacePage>
		);

		const props = connectorAuthSpy.mock.calls[0][0];

		expect(props.dataSource).toBe(dataSource);
		expect(props.onSubmit).toBe(onNext);
	});

	it('navigates to the data source list when canceling', () => {
		render(
			<WorkspacePage>
				<ConnectorAuthStep
					config={buildConfig()}
					groupId="23"
					onNext={jest.fn()}
				/>
			</WorkspacePage>
		);

		const props = connectorAuthSpy.mock.calls[0][0];

		props.onCancel();

		expect(navigate).toHaveBeenCalledTimes(1);
		expect(navigate).toHaveBeenCalledWith('/data-sources');
	});
});
