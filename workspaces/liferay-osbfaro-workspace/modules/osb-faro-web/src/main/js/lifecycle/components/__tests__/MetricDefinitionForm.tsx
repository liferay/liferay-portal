import * as API from 'shared/api';
import MetricDefinitionForm from '../MetricDefinitionForm';
import React from 'react';
import {createOverviewMetricDraft} from 'lifecycle/utils/overviewMetrics';
import {MetricFormValue, withCriteria} from 'lifecycle/utils/metricForm';
import {fireEvent, render, screen, waitFor} from '@testing-library/react';
import {MatchLogic} from 'lifecycle/utils/stageConfiguration';
import {WorkspacePage} from 'test/mock-page-context';
import {OverviewMetricSource} from 'lifecycle/utils/types';

jest.mock('shared/api');

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

const fetchMock = API.overviewMetrics
	.fetchOverviewMetrics as unknown as jest.Mock;

const renderForm = (
	metric: MetricFormValue = createOverviewMetricDraft(),
	props: Partial<React.ComponentProps<typeof MetricDefinitionForm>> = {}
) => {
	const onChange = jest.fn();
	const onCompletenessChange = jest.fn();

	render(
		<WorkspacePage groupId="123">
			<MetricDefinitionForm
				metric={metric}
				onChange={onChange}
				onCompletenessChange={onCompletenessChange}
				{...props}
			/>
		</WorkspacePage>
	);

	return {onChange, onCompletenessChange};
};

describe('MetricDefinitionForm', () => {
	beforeEach(() => {
		fetchMock.mockImplementation(() => Promise.resolve([]));
	});

	afterEach(() => {
		fetchMock.mockReset();
	});

	it('reports an incomplete metric', () => {
		const {onCompletenessChange} = renderForm();

		expect(onCompletenessChange).toHaveBeenCalledWith(false);
	});

	it('updates the description', () => {
		const {onChange} = renderForm();

		fireEvent.change(screen.getByRole('textbox', {name: /description/i}), {
			target: {value: 'Text'},
		});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({description: 'Text'})
		);
	});

	it('shows the name error from the server', () => {
		renderForm(createOverviewMetricDraft(), {
			nameError: 'Name already taken',
		});

		expect(screen.getByText(/name already taken/i)).toBeTruthy();
	});

	it('shows required errors once the field is visited', () => {
		renderForm(createOverviewMetricDraft(), {
			isFieldErrorVisible: () => true,
		});

		expect(screen.getByText(/description field is required/i)).toBeTruthy();
	});

	it('adds a criterion and writes the filter into the metric', () => {
		const {onChange} = renderForm();

		fireEvent.click(screen.getByRole('button', {name: /add criterion/i}));

		const {filterMetadata} = onChange.mock.calls[0][0];

		expect(JSON.parse(filterMetadata).conditions).toHaveLength(2);
	});

	it('starts from empty criteria when another new draft replaces the metric', () => {
		const onChange = jest.fn();

		const renderWith = (metric: MetricFormValue) => (
			<WorkspacePage groupId="123">
				<MetricDefinitionForm
					key={metric.draftKey}
					metric={metric}
					onChange={onChange}
				/>
			</WorkspacePage>
		);

		const {rerender} = render(
			renderWith({...createOverviewMetricDraft(), draftKey: 'first'})
		);

		fireEvent.click(screen.getByRole('button', {name: /add criterion/i}));

		rerender(
			renderWith({...createOverviewMetricDraft(), draftKey: 'second'})
		);

		fireEvent.click(screen.getByRole('button', {name: /add criterion/i}));

		const {filterMetadata} = onChange.mock.calls[1][0];

		expect(JSON.parse(filterMetadata).conditions).toHaveLength(2);
	});

	it('reports a taken name as an incomplete metric', async () => {
		fetchMock.mockImplementation(() =>
			Promise.resolve([
				{
					description: 'Existing',
					id: 'custom-2',
					lifecycles: [],
					name: 'Enterprise',
					source: OverviewMetricSource.Custom,
				},
			])
		);

		renderForm({
			...createOverviewMetricDraft(),
			id: 'custom-1',
			name: 'enterprise',
		});

		expect(
			await screen.findByText(/a metric already exists with that name/i)
		).toBeTruthy();
	});

	it('waits for the metric list before reporting a complete metric', async () => {
		let resolveCheck: (metrics: unknown) => void = () => {};

		fetchMock.mockImplementation(
			() =>
				new Promise((resolve) => {
					resolveCheck = resolve;
				})
		);

		const {onCompletenessChange} = renderForm(
			withCriteria(
				{
					...createOverviewMetricDraft(),
					description: 'Description',
					name: 'Metric',
				},
				{
					conditions: [
						{
							conditionValue: 'Acme',
							field: 'name',
							fieldDataCategory: 'Text',
							fieldDataType: 'STRING',
							key: 'condition-1',
							operator: 'is',
						},
					],
					matchLogic: MatchLogic.All,
				}
			)
		);

		await waitFor(() => expect(fetchMock).toHaveBeenCalled());

		expect(onCompletenessChange).not.toHaveBeenCalledWith(true);

		resolveCheck([]);

		await waitFor(() =>
			expect(onCompletenessChange).toHaveBeenCalledWith(true)
		);
	});

	it('reports a name taken by a suggested metric', async () => {
		fetchMock.mockImplementation(() =>
			Promise.resolve([
				{
					description: '',
					id: 'suggested-total-accounts',
					key: 'total-accounts',
					lifecycles: [],
					name: '',
					source: OverviewMetricSource.Suggested,
				},
			])
		);

		renderForm({...createOverviewMetricDraft(), name: ' total accounts '});

		expect(
			await screen.findByText(/a metric already exists with that name/i)
		).toBeTruthy();
	});

	it('does not treat the metric itself as a duplicate', async () => {
		fetchMock.mockImplementation(() =>
			Promise.resolve([
				{
					description: 'Existing',
					id: 'custom-1',
					lifecycles: [],
					name: 'Enterprise',
					source: OverviewMetricSource.Custom,
				},
			])
		);

		renderForm({
			...createOverviewMetricDraft(),
			id: 'custom-1',
			name: 'Enterprise',
		});

		await waitFor(() => expect(fetchMock).toHaveBeenCalled());

		expect(screen.queryByText(/a metric already exists/i)).toBeNull();
	});

	it('does not warn when the metric is not shared', () => {
		renderForm();

		expect(screen.queryByText(/changes apply to all/i)).toBeNull();
	});

	it('lists the other lifecycles and saves as a new metric', async () => {
		const {onChange} = renderForm(
			{
				...createOverviewMetricDraft(),
				id: 'custom-1',
				lifecycles: [
					{
						externalReferenceCode: 'current-erc',
						id: 'current',
						name: 'Current Lifecycle',
					},
					{
						externalReferenceCode: 'other-erc',
						id: 'other',
						name: 'Partner Lifecycle',
					},
				],
				name: 'Enterprise',
			},
			{lifecycleExternalReferenceCode: 'current-erc'}
		);

		expect(screen.getByText(/also used in Partner Lifecycle/)).toBeTruthy();
		expect(screen.queryByText(/Current Lifecycle/)).toBeNull();

		await waitFor(() =>
			expect(
				screen.getByRole('button', {name: /save as new metric/i})
			).toBeEnabled()
		);

		fireEvent.click(
			screen.getByRole('button', {name: /save as new metric/i})
		);

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({id: undefined, name: 'Enterprise (1)'})
		);
	});

	it('joins the other lifecycles with "and" and lets the warning be dismissed', () => {
		renderForm(
			{
				...createOverviewMetricDraft(),
				id: 'custom-1',
				lifecycles: [
					{externalReferenceCode: 'a-erc', id: 'a', name: 'Account'},
					{externalReferenceCode: 'p-erc', id: 'p', name: 'Partner'},
				],
				name: 'Enterprise',
			},
			{lifecycleExternalReferenceCode: 'current-erc'}
		);

		expect(screen.getByText(/warning:/i)).toBeTruthy();
		expect(
			screen.getByText(/also used in Account and Partner\./)
		).toBeTruthy();

		fireEvent.click(screen.getByRole('button', {name: /close/i}));

		expect(screen.queryByText(/also used in/)).toBeNull();
	});

	it('numbers the copy after the names already taken', async () => {
		fetchMock.mockImplementation(() =>
			Promise.resolve([
				{
					description: 'Copy',
					id: 'custom-2',
					lifecycles: [],
					name: 'Enterprise (1)',
					source: OverviewMetricSource.Custom,
				},
			])
		);

		const {onChange} = renderForm(
			{
				...createOverviewMetricDraft(),
				id: 'custom-1',
				lifecycles: [
					{externalReferenceCode: 'p-erc', id: 'p', name: 'Partner'},
				],
				name: 'Enterprise',
			},
			{lifecycleExternalReferenceCode: 'current-erc'}
		);

		await waitFor(() => expect(fetchMock).toHaveBeenCalled());

		await screen.findByRole('button', {name: /save as new metric/i});

		await waitFor(() => {
			fireEvent.click(
				screen.getByRole('button', {name: /save as new metric/i})
			);

			expect(onChange).toHaveBeenCalledWith(
				expect.objectContaining({name: 'Enterprise (2)'})
			);
		});
	});
});
