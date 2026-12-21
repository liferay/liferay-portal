import DataSourceTokenSection from '../DataSourceTokenSection';
import React from 'react';
import {
	fetchDataSourceTokens,
	generateDataSourceToken,
} from 'shared/api/connector';
import {render} from '@testing-library/react';

jest.mock('shared/api/connector', () => ({
	fetchDataSourceTokens: jest.fn(),
	generateDataSourceToken: jest.fn(),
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

const FUTURE = '2099-12-18T19:00:00.000Z';

const buildToken = (overrides = {}) => ({
	createDate: '2026-12-18T19:00:00.000Z',
	expirationDate: FUTURE,
	lastAccessDate: null,
	ownerName: 'Jane Doe',
	token: 'abcdef1234567c21',
	...overrides,
});

const Section = ({canManageTokens = true}) => (
	<DataSourceTokenSection
		canManageTokens={canManageTokens}
		dataSourceId="ds-1"
		groupId="23"
		type="starred_accounts"
	/>
);

describe('DataSourceTokenSection', () => {
	beforeEach(() => {
		(fetchDataSourceTokens as jest.Mock).mockReset();
		(generateDataSourceToken as jest.Mock).mockReset();

		(fetchDataSourceTokens as jest.Mock).mockResolvedValue([]);
		(generateDataSourceToken as jest.Mock).mockResolvedValue({});
	});

	it('generates a token of 1 year for an admin who has none, then shows it masked and copyable', async () => {
		(fetchDataSourceTokens as jest.Mock)
			.mockResolvedValueOnce([])
			.mockResolvedValueOnce([buildToken()]);

		const {findByTestId} = render(<Section />);

		const input = await findByTestId('copy-input-value');

		expect(input.textContent).toContain('••••••••••••7c21');
		expect(input.textContent).not.toContain('abcdef1234567c21');
		expect(input.getAttribute('data-value')).toBe('abcdef1234567c21');
		expect(fetchDataSourceTokens).toHaveBeenCalledWith({
			dataSourceId: 'ds-1',
			groupId: '23',
			type: 'starred_accounts',
		});
		expect(generateDataSourceToken).toHaveBeenCalledTimes(1);
		expect(generateDataSourceToken).toHaveBeenCalledWith({
			dataSourceId: 'ds-1',
			expiresIn: '31557600',
			groupId: '23',
			type: 'starred_accounts',
		});
	});

	it('does not request or generate tokens for a member who is not an admin', () => {
		const {getByText} = render(<Section canManageTokens={false} />);

		expect(fetchDataSourceTokens).not.toHaveBeenCalled();
		expect(generateDataSourceToken).not.toHaveBeenCalled();
		expect(
			getByText(
				/^only workspace administrators can manage api tokens\.$/i
			)
		).toBeInTheDocument();
	});
});
