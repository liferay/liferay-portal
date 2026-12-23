import DataSourceTokenSection from '../DataSourceTokenSection';
import React from 'react';
import {addAlert} from 'shared/util/alerts';
import {generateConnectorToken} from 'shared/api/connector';
import {render, waitFor} from '@testing-library/react';

jest.mock('shared/api/connector', () => ({
	generateConnectorToken: jest.fn(),
}));

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

jest.mock('settings/components/CopyInputValue', () => ({
	CopyInputValue: ({displayValue, title, value}: any) => (
		<div data-testid="copy-input-value" data-value={value}>
			{`${title}: ${displayValue ?? value}`}
		</div>
	),
}));

const Section = ({canManageTokens = true}) => (
	<DataSourceTokenSection
		canManageTokens={canManageTokens}
		groupId="23"
		type="imported_accounts"
	/>
);

describe('DataSourceTokenSection', () => {
	beforeEach(() => {
		(addAlert as jest.Mock).mockClear();
		(generateConnectorToken as jest.Mock).mockReset();
		(generateConnectorToken as jest.Mock).mockResolvedValue({
			token: 'abcdef1234567c21',
		});
	});

	it('shows the token of the workspace masked and copyable for an admin', async () => {
		const {findByTestId} = render(<Section />);

		const input = await findByTestId('copy-input-value');

		expect(input.textContent).toContain('••••••••••••7c21');
		expect(input.textContent).not.toContain('abcdef1234567c21');
		expect(input.getAttribute('data-value')).toBe('abcdef1234567c21');
		expect(generateConnectorToken).toHaveBeenCalledTimes(1);
		expect(generateConnectorToken).toHaveBeenCalledWith({
			groupId: '23',
			type: 'imported_accounts',
		});
	});

	it('shows an alert and no token when the request fails', async () => {
		(generateConnectorToken as jest.Mock).mockRejectedValue(
			new Error('Request failed')
		);

		const {queryByTestId} = render(<Section />);

		await waitFor(() =>
			expect(addAlert).toHaveBeenCalledWith(
				expect.objectContaining({message: 'Request failed'})
			)
		);

		expect(queryByTestId('copy-input-value')).not.toBeInTheDocument();
	});

	it('does not request or generate tokens for a member who is not an admin', () => {
		const {getByText} = render(<Section canManageTokens={false} />);

		expect(generateConnectorToken).not.toHaveBeenCalled();
		expect(
			getByText(
				/^only workspace administrators can manage api tokens\.$/i
			)
		).toBeInTheDocument();
	});
});
