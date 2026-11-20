import MembershipsCard from '../MembershipsCard';
import React from 'react';
import {
	cleanup,
	fireEvent,
	render,
	screen,
	waitFor,
} from '@testing-library/react';
import {useRequest} from 'shared/hooks/useRequest';
import {warmFrontendDataSet} from 'test/warm-frontend-data-set';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('@liferay/frontend-data-set-web', () => ({
	...jest.requireActual('@liferay/frontend-data-set-web'),
	FrontendDataSet: (props: any) => (
		<div
			data-apiurl={props.apiURL}
			data-testid="fds-component"
			id={props.id}
		/>
	),
}));

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: jest.fn(),
}));

const mockLifecycles = (data?: {id: string}[], loading = false) =>
	(useRequest as jest.Mock).mockReturnValue({data, loading});

const renderCard = () =>
	render(
		<WorkspacePage>
			<MembershipsCard campaignId="7" channelId="123" groupId="23" />
		</WorkspacePage>
	);

const getDataSet = (id: string) => document.getElementById(id) as HTMLElement;

const getSelectedPanel = () =>
	document.getElementById(
		screen
			.getByRole('tab', {selected: true})
			.getAttribute('aria-controls') as string
	);

// Clay marks the shown pane only with its active class, so the selected tab's
// pane must also have that class, or a pane that never switches would pass.

const expectActivePane = (id: string) =>
	waitFor(() => {
		const panel = getSelectedPanel();

		expect(panel).toContainElement(getDataSet(id));
		expect(panel).toHaveClass('active');
	});

beforeAll(warmFrontendDataSet);

describe('MembershipsCard', () => {
	beforeEach(() => {
		mockLifecycles([{id: '55'}]);
	});

	afterEach(cleanup);

	it('should title the card Membership', () => {
		renderCard();

		expect(screen.getByText(/^membership$/i)).toBeInTheDocument();
	});

	it('should render both tabs with Accounts Touched active', () => {
		renderCard();

		expect(
			screen.getByRole('tab', {name: /^accounts touched$/i})
		).toHaveAttribute('aria-selected', 'true');
		expect(
			screen.getByRole('tab', {name: /^individuals touched$/i})
		).toHaveAttribute('aria-selected', 'false');
	});

	// The lifecycle stage sort only applies when the endpoint knows which
	// account lifecycle the stages belong to, so the card sends the default
	// lifecycle of the channel.

	it('should ask for the default account lifecycle', () => {
		renderCard();

		expect(useRequest).toHaveBeenCalledWith(
			expect.objectContaining({
				variables: {
					channelId: '123',
					defaultAccountLifecycle: true,
					groupId: '23',
				},
			})
		);
	});

	it('should pass the default account lifecycle to the accounts table', () => {
		renderCard();

		expect(getDataSet('campaign-accounts-dataset')).toHaveAttribute(
			'data-apiurl',
			expect.stringContaining('accountLifecycleId=55')
		);
	});

	it('should hold the accounts table back while the lifecycle loads', () => {
		mockLifecycles(undefined, true);

		renderCard();

		expect(screen.getAllByTestId('fds-component')).toHaveLength(1);
		expect(getDataSet('campaign-individuals-dataset')).toBeInTheDocument();
	});

	it('should show the accounts table under Accounts Touched', async () => {
		renderCard();

		await expectActivePane('campaign-accounts-dataset');

		expect(getSelectedPanel()).not.toContainElement(
			getDataSet('campaign-individuals-dataset')
		);
	});

	it('should select the Individuals Touched tab when it is clicked', () => {
		renderCard();

		fireEvent.click(screen.getByText(/^individuals touched$/i));

		expect(
			screen.getByRole('tab', {name: /^individuals touched$/i})
		).toHaveAttribute('aria-selected', 'true');
		expect(
			screen.getByRole('tab', {name: /^accounts touched$/i})
		).toHaveAttribute('aria-selected', 'false');
	});

	it('should show the individuals table under Individuals Touched', async () => {
		renderCard();

		fireEvent.click(screen.getByText(/^individuals touched$/i));

		await expectActivePane('campaign-individuals-dataset');
	});

	// Remounting a data set sends it back to its first page and default sort.

	it('should keep both tables mounted when switching tabs', async () => {
		renderCard();

		const accountsDataSet = getDataSet('campaign-accounts-dataset');
		const individualsDataSet = getDataSet('campaign-individuals-dataset');

		fireEvent.click(screen.getByText(/^individuals touched$/i));

		await expectActivePane('campaign-individuals-dataset');

		fireEvent.click(screen.getByText(/^accounts touched$/i));

		await expectActivePane('campaign-accounts-dataset');

		expect(getDataSet('campaign-accounts-dataset')).toBe(accountsDataSet);
		expect(getDataSet('campaign-individuals-dataset')).toBe(
			individualsDataSet
		);
	});
});
