jest.mock('settings/data-sources/connectors/queries', () => ({
	fetchConnector: jest.fn(() =>
		Promise.resolve({
			authSchemes: [
				{
					inputs: [],
					key: 'OAUTH',
					label: 'OAuth',
					type: 'OAUTH_AUTHORIZATION_CODE',
				},
			],
			entities: [],
			fieldSelectionEnabled: true,
			name: 'Zoho CRM',
			providerType: 'ZOHO_CRM',
		})
	),
	fetchConnectors: jest.fn(() =>
		Promise.resolve([
			{
				authSchemes: [
					{
						key: 'OAUTH',
						label: 'OAuth',
						type: 'OAUTH_AUTHORIZATION_CODE',
					},
				],
				fieldSelectionEnabled: true,
				name: 'Zoho CRM',
				providerType: 'ZOHO_CRM',
			},
		])
	),
}));

import DataSourceOnboarding from '../Onboarding';
import React from 'react';
import {render, screen} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';

describe('DataSourceOnboarding', () => {
	it('opens the sign-in form for a connector listed by the backend', async () => {
		render(
			<WorkspacePage params={{id: 'ZOHO_CRM'}}>
				<DataSourceOnboarding />
			</WorkspacePage>
		);

		expect(
			await screen.findByRole('button', {name: 'Connect'})
		).toBeInTheDocument();
	});
});
