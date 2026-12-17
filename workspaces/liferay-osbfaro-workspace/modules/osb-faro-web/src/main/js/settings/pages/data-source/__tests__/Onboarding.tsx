jest.mock('settings/data-sources/connectors/queries/fetchConnector', () => ({
	fetchConnector: jest.fn(),
}));

jest.mock('settings/data-sources/connectors/queries/fetchConnectors', () => ({
	fetchConnectors: jest.fn(),
}));

import DataSourceOnboarding from '../Onboarding';
import React from 'react';
import {DataSourceTypes} from 'shared/util/constants';
import {fetchConnector} from 'settings/data-sources/connectors/queries/fetchConnector';
import {fetchConnectors} from 'settings/data-sources/connectors/queries/fetchConnectors';
import {ORACLE} from 'settings/data-sources/connectors/__fixtures__/connectors';
import {render, screen} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

describe('DataSourceOnboarding', () => {
	afterEach(() => jest.clearAllMocks());

	it('the user gets the sign-in form for a connector listed by the backend', async () => {
		(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
		(fetchConnectors as jest.Mock).mockResolvedValue([ORACLE]);

		render(
			<WorkspacePage params={{id: ORACLE.providerType}}>
				<DataSourceOnboarding />
			</WorkspacePage>
		);

		expect(
			await screen.findByRole('button', {name: 'Connect'})
		).toBeInTheDocument();
	});

	it.each([
		['HubSpot', DataSourceTypes.Hubspot],
		['Salesforce', DataSourceTypes.Salesforce],
	])(
		'the user still gets the existing %s screen when the backend lists it too',
		async (name, providerType) => {
			const connector = {...ORACLE, name, providerType};

			(fetchConnector as jest.Mock).mockResolvedValue(connector);
			(fetchConnectors as jest.Mock).mockResolvedValue([connector]);

			render(
				<WorkspacePage params={{id: providerType}}>
					<DataSourceOnboarding />
				</WorkspacePage>
			);

			expect(
				await screen.findByRole('heading', {
					name: `Connect ${name}`,
				})
			).toBeInTheDocument();
			expect(fetchConnectors).not.toHaveBeenCalled();
		}
	);
});
