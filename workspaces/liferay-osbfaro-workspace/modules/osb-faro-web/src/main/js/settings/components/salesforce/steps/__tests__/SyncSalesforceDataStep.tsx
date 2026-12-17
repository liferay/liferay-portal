import React from 'react';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {fromJS} from 'immutable';
import {SyncSalesforceDataStep} from '../SyncSalesforceDataStep';
import {updateSalesforce} from 'shared/api/data-source';
import {WorkspacePage} from 'test/mock-page-context';

const mockSalesforceProvider = (
	enableAllContacts: boolean,
	enableAllLeads: boolean
) =>
	fromJS({
		accountsConfiguration: {enableAllAccounts: true},
		contactsConfiguration: {enableAllContacts, enableAllLeads},
	});

let mockProvider = mockSalesforceProvider(true, true);

jest.mock('settings/components/base-page/WizardPageContext', () => ({
	useWizardPage: () => ({
		dataSource: {
			id: '42',
			provider: mockProvider,
		},
	}),
}));

jest.mock('shared/api/data-source', () => ({
	updateSalesforce: jest.fn(() => Promise.resolve()),
}));

const getCheckboxes = () =>
	document.querySelectorAll<HTMLInputElement>('input[type="checkbox"]');

describe('SyncSalesforceDataStep', () => {
	beforeEach(() => {
		mockProvider = mockSalesforceProvider(true, true);
	});

	it('renders the campaigns item checked and disabled without a synced count', () => {
		render(
			<SyncSalesforceDataStep onNext={jest.fn()} onPrev={jest.fn()} />,
			{wrapper: WorkspacePage}
		);

		expect(screen.getByText(/^campaigns$/i)).toBeInTheDocument();
		expect(
			screen.getByText(
				/^represents fields from the campaign and campaign members objects within salesforce\.$/i
			)
		).toBeInTheDocument();
		expect(screen.queryByText(/items synced/i)).toBeNull();

		const checkboxes = getCheckboxes();

		expect(checkboxes).toHaveLength(3);
		expect(checkboxes[2].checked).toBe(true);
		expect(checkboxes[2].disabled).toBe(true);
	});

	it('keeps saving the accounts and individuals selection', async () => {
		const onNext = jest.fn();

		render(<SyncSalesforceDataStep onNext={onNext} onPrev={jest.fn()} />, {
			wrapper: WorkspacePage,
		});

		const checkboxes = getCheckboxes();

		expect(checkboxes[0].checked).toBe(true);
		expect(checkboxes[0].disabled).toBe(false);

		fireEvent.click(checkboxes[0]);

		expect(checkboxes[0].checked).toBe(false);
		expect(checkboxes[2].checked).toBe(true);

		fireEvent.click(screen.getByText(/^continue$/i));

		await waitFor(() => expect(onNext).toHaveBeenCalled());

		expect(updateSalesforce).toHaveBeenCalledWith({
			accountsConfiguration: {enableAllAccounts: false},
			contactsConfiguration: {
				enableAllContacts: true,
				enableAllLeads: true,
			},
			groupId: '23',
			id: '42',
		});
	});

	it.each([
		[true, false],
		[false, true],
		[true, true],
	])(
		'checks individuals when contacts is %p and leads is %p',
		(enableAllContacts, enableAllLeads) => {
			mockProvider = mockSalesforceProvider(
				enableAllContacts,
				enableAllLeads
			);

			render(
				<SyncSalesforceDataStep
					onNext={jest.fn()}
					onPrev={jest.fn()}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(getCheckboxes()[1].checked).toBe(true);
		}
	);

	it('leaves individuals unchecked when neither contacts nor leads is enabled', () => {
		mockProvider = mockSalesforceProvider(false, false);

		render(
			<SyncSalesforceDataStep onNext={jest.fn()} onPrev={jest.fn()} />,
			{wrapper: WorkspacePage}
		);

		expect(getCheckboxes()[1].checked).toBe(false);
	});
});
