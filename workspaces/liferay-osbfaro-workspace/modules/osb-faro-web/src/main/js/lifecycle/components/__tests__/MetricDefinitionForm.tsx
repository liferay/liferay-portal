import MetricDefinitionForm from '../MetricDefinitionForm';
import React from 'react';
import {createOverviewMetricDraft} from 'lifecycle/utils/overviewMetrics';
import {MetricFormValue} from 'lifecycle/utils/metricForm';
import {fireEvent, render, screen} from '@testing-library/react';
import {WorkspacePage} from 'test/mock-page-context';
import {OverviewMetricSource} from 'lifecycle/utils/types';

jest.mock('shared/api');

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

const renderForm = (
	metric: MetricFormValue = createOverviewMetricDraft(),
	props: Partial<React.ComponentProps<typeof MetricDefinitionForm>> = {}
) => {
	const onChange = jest.fn();

	render(
		<WorkspacePage groupId="123">
			<MetricDefinitionForm
				existingMetrics={[]}
				metric={metric}
				onChange={onChange}
				{...props}
			/>
		</WorkspacePage>
	);

	return {onChange};
};

describe('MetricDefinitionForm', () => {
	it('updates the description', () => {
		const {onChange} = renderForm();

		fireEvent.change(screen.getByRole('textbox', {name: /description/i}), {
			target: {value: 'Text'},
		});

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({description: 'Text'})
		);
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
					existingMetrics={[]}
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

	it('shows an error when another metric has the same name', () => {
		renderForm(
			{
				...createOverviewMetricDraft(),
				id: 'custom-1',
				name: 'enterprise',
			},
			{
				existingMetrics: [
					{
						accountLifecycleMetricSource:
							OverviewMetricSource.Custom,
						accountLifecycles: [],
						description: 'Existing',
						id: 'custom-2',
						name: 'Enterprise',
					},
				],
			}
		);

		expect(
			screen.getByText(/a metric already exists with that name/i)
		).toBeTruthy();
	});

	it('shows an error when a suggested metric has the same name', () => {
		renderForm(
			{...createOverviewMetricDraft(), name: ' total accounts '},
			{
				existingMetrics: [
					{
						accountLifecycleMetricSource:
							OverviewMetricSource.Suggested,
						accountLifecycles: [],
						description: '',
						id: 'suggested-total-accounts',
						key: 'total-accounts',
						name: '',
					},
				],
			}
		);

		expect(
			screen.getByText(/a metric already exists with that name/i)
		).toBeTruthy();
	});

	it('does not treat the metric itself as a duplicate', () => {
		renderForm(
			{
				...createOverviewMetricDraft(),
				id: 'custom-1',
				name: 'Enterprise',
			},
			{
				existingMetrics: [
					{
						accountLifecycleMetricSource:
							OverviewMetricSource.Custom,
						accountLifecycles: [],
						description: 'Existing',
						id: 'custom-1',
						name: 'Enterprise',
					},
				],
			}
		);

		expect(screen.queryByText(/a metric already exists/i)).toBeNull();
	});

	it('does not warn when the metric is not shared', () => {
		renderForm();

		expect(screen.queryByText(/changes apply to all/i)).toBeNull();
	});

	it('lists the other lifecycles and saves as a new metric', () => {
		const {onChange} = renderForm(
			{
				...createOverviewMetricDraft(),
				accountLifecycles: [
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
				id: 'custom-1',
				name: 'Enterprise',
			},
			{lifecycleExternalReferenceCode: 'current-erc'}
		);

		expect(screen.getByText(/also used in Partner Lifecycle/)).toBeTruthy();
		expect(screen.queryByText(/Current Lifecycle/)).toBeNull();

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
				accountLifecycles: [
					{externalReferenceCode: 'a-erc', id: 'a', name: 'Account'},
					{externalReferenceCode: 'p-erc', id: 'p', name: 'Partner'},
				],
				id: 'custom-1',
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

	it('numbers the copy after the names already taken', () => {
		const {onChange} = renderForm(
			{
				...createOverviewMetricDraft(),
				accountLifecycles: [
					{externalReferenceCode: 'p-erc', id: 'p', name: 'Partner'},
				],
				id: 'custom-1',
				name: 'Enterprise',
			},
			{
				existingMetrics: [
					{
						accountLifecycleMetricSource:
							OverviewMetricSource.Custom,
						accountLifecycles: [],
						description: 'Copy',
						id: 'custom-2',
						name: 'Enterprise (1)',
					},
				],
				lifecycleExternalReferenceCode: 'current-erc',
			}
		);

		fireEvent.click(
			screen.getByRole('button', {name: /save as new metric/i})
		);

		expect(onChange).toHaveBeenCalledWith(
			expect.objectContaining({name: 'Enterprise (2)'})
		);
	});
});
