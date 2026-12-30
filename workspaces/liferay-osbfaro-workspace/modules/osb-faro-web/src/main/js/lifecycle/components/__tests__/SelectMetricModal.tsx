import * as API from 'shared/api';
import React from 'react';
import SelectMetricModal from '../SelectMetricModal';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {useModal} from '@clayui/modal';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('shared/api');

jest.mock('shared/hooks/useTimeZone', () => ({
	useTimeZone: () => ({timeZoneId: 'UTC'}),
}));

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

const SUGGESTED: IOverviewMetricDefinition[] = [
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-total',
		key: 'total-accounts',
		name: '',
	},
	{
		accountLifecycleMetricSource: OverviewMetricSource.Suggested,
		accountLifecycles: [],
		description: '',
		id: 'suggested-new',
		key: 'new-accounts',
		name: '',
	},
];

const CUSTOM: IOverviewMetricDefinition[] = [
	{
		accountLifecycleMetricSource: OverviewMetricSource.Custom,
		accountLifecycles: [],
		authorId: 'author-1',
		authorName: 'Anneta Smith',
		createDate: Date.parse('2026-10-28T16:12:00.000Z'),
		description: 'Enterprise customers',
		id: 'custom-1',
		name: 'Enterprise Accounts',
	},
];

const fetchMock = API.overviewMetrics
	.fetchOverviewMetrics as unknown as jest.Mock;

const OpenSelectMetricModal = (
	props: Omit<React.ComponentProps<typeof SelectMetricModal>, 'observer'>
) => {
	const {observer} = useModal({defaultOpen: true});

	return <SelectMetricModal {...props} observer={observer} />;
};

const renderModal = (
	props: Partial<React.ComponentProps<typeof OpenSelectMetricModal>> = {}
) => {
	const onClose = jest.fn();
	const onSelect = jest.fn();

	render(
		<WorkspacePage groupId="123">
			<OpenSelectMetricModal
				cardNumber={2}
				currentMetricId="suggested-total"
				onClose={onClose}
				onSelect={onSelect}
				{...props}
			/>
		</WorkspacePage>
	);

	return {onClose, onSelect};
};

describe('SelectMetricModal', () => {
	beforeEach(() => {
		fetchMock.mockResolvedValue([...SUGGESTED, ...CUSTOM]);
	});

	afterEach(() => {
		fetchMock.mockReset();
	});

	it('shows the suggested and the custom metrics in one list and tags the current one', async () => {
		renderModal();

		expect(await screen.findByText(/^total accounts$/i)).toBeTruthy();
		expect(screen.getByText(/^new accounts$/i)).toBeTruthy();
		expect(screen.getByText(/^enterprise accounts$/i)).toBeTruthy();
		expect(screen.getByText(/^current$/i)).toBeTruthy();
		expect(screen.getAllByText(/provided by liferay/i)).toHaveLength(2);
		expect(screen.queryByRole('tab')).toBeNull();
		expect(
			screen.getByText(/select a metric for metric card 2/i)
		).toBeTruthy();
	});

	it('labels the suggested metrics as default and the others as custom', async () => {
		renderModal();

		await screen.findByText(/^enterprise accounts$/i);

		expect(screen.getAllByText(/^custom$/i)).toHaveLength(1);
		expect(screen.getByText(/^custom$/i).closest('.label')).toHaveClass(
			'label-info'
		);

		const defaultLabels = screen.getAllByText(/^default$/i);

		expect(defaultLabels).toHaveLength(2);

		defaultLabels.forEach((label) =>
			expect(label.closest('.label')).toHaveClass('label-secondary')
		);
		expect(
			screen.getByText(
				/[A-Z][a-z]{2} \d{1,2}, 2026, \d{2}:\d{2} [ap]\.m\. by Anneta Smith/
			)
		).toBeTruthy();
		expect(fetchMock).toHaveBeenCalledTimes(1);
	});

	it('searches by name or author', async () => {
		renderModal();

		await screen.findByText(/^total accounts$/i);

		fireEvent.change(screen.getByPlaceholderText(/^search$/i), {
			target: {value: 'anneta'},
		});

		await waitFor(() =>
			expect(screen.queryByText(/^total accounts$/i)).toBeNull()
		);

		expect(screen.getByText(/^enterprise accounts$/i)).toBeTruthy();

		fireEvent.change(screen.getByPlaceholderText(/^search$/i), {
			target: {value: 'nobody'},
		});

		expect(
			await screen.findByText(/^no results were found$/i)
		).toBeTruthy();
		expect(fetchMock).toHaveBeenCalledTimes(1);
	});

	it('selects a metric and closes with a click on its row', async () => {
		const {onClose, onSelect} = renderModal();

		fireEvent.click(await screen.findByText(/^new accounts$/i));

		expect(onSelect).toHaveBeenCalledWith(SUGGESTED[1]);
		await waitFor(() => expect(onClose).toHaveBeenCalled());
	});

	it('selects a metric with the keyboard', async () => {
		const {onClose, onSelect} = renderModal();

		await screen.findByText(/^total accounts$/i);

		const options = screen.getAllByRole('option');

		fireEvent.keyDown(options[0], {key: 'ArrowDown'});

		expect(document.activeElement).toBe(options[1]);

		expect(options[1]).toHaveTextContent(/^total accounts/i);

		fireEvent.keyDown(options[1], {key: 'Enter'});

		expect(onSelect).toHaveBeenCalledWith(SUGGESTED[0]);
		await waitFor(() => expect(onClose).toHaveBeenCalled());
	});

	it('offers Delete only on custom metrics', async () => {
		renderModal();

		await screen.findByText(/^total accounts$/i);

		expect(screen.getAllByRole('button', {name: /menu/i})).toHaveLength(1);

		fireEvent.click(screen.getByRole('button', {name: /menu/i}));
		fireEvent.click(await screen.findByText(/^delete$/i));

		expect(
			await screen.findByText(/delete .*enterprise accounts.*\?/i)
		).toBeTruthy();
		expect(screen.getByLabelText(/replacement metric/i)).toBeTruthy();
	});

	it('closes after a delete and reports the replacement', async () => {
		const onMetricDeleted = jest.fn();

		const {onClose, onSelect} = renderModal({
			currentMetricId: 'custom-1',
			onMetricDeleted,
		});

		await screen.findByText(/^enterprise accounts$/i);

		fireEvent.click(screen.getByRole('button', {name: /menu/i}));
		fireEvent.click(await screen.findByText(/^delete$/i));

		await screen.findByLabelText(/replacement metric/i);

		fireEvent.click(screen.getByRole('button', {name: /^delete$/i}));

		await waitFor(() =>
			expect(onMetricDeleted).toHaveBeenCalledWith(
				'custom-1',
				SUGGESTED[0]
			)
		);

		await waitFor(() => expect(onClose).toHaveBeenCalled());
		expect(onSelect).not.toHaveBeenCalled();
	});

	it('lists the suggested metrics first and the custom ones after, each sorted by name', async () => {
		fetchMock.mockResolvedValue([
			...Array.from({length: 25}, (_, index) => ({
				accountLifecycleMetricSource: OverviewMetricSource.Suggested,
				accountLifecycles: [],
				description: '',
				id: `suggested-${index}`,
				name: `Metric ${String(index + 1).padStart(2, '0')}`,
			})),
			...CUSTOM,
		]);

		renderModal();

		await screen.findByText(/^metric 01$/i);

		expect(screen.getByText(/^metric 25$/i)).toBeTruthy();
		expect(screen.queryByLabelText('Go to page, 2')).toBeNull();

		const names = screen
			.getAllByRole('option')
			.map((option) => option.textContent ?? '');

		expect(names[0]).toMatch(/^metric 01/i);
		expect(names[24]).toMatch(/^metric 25/i);
		expect(names[25]).toMatch(/^enterprise accounts/i);
		expect(names).toHaveLength(26);
	});

	it('shows an error with a reload action', async () => {
		fetchMock.mockImplementation(() => Promise.reject(new Error('fail')));

		renderModal();

		expect(
			await screen.findByText(/unexpected error occurred/i)
		).toBeTruthy();
	});
});
