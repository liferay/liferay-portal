import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {act, renderHook} from '@testing-library/react';
import {getDefaultOverviewMetrics} from 'lifecycle/utils/overviewMetrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import {useOverviewMetricsEditor} from '../useOverviewMetricsEditor';

const custom: IOverviewMetricDefinition = {
	description: 'Accounts in Brazil.',
	id: '7',
	lifecycles: [],
	name: 'Brazilian Accounts',
	source: OverviewMetricSource.Custom,
};

const renderEditor = (card = 0) =>
	renderHook(() =>
		useOverviewMetricsEditor({card, slots: getDefaultOverviewMetrics()})
	);

describe('useOverviewMetricsEditor', () => {
	it('starts closed when no metrics are given', () => {
		const {result} = renderHook(() => useOverviewMetricsEditor());

		expect(result.current.isEditorOpen).toBe(false);
	});

	it('opens on the given card', () => {
		const {result} = renderEditor(2);

		expect(result.current.selectedIndex).toBe(2);
		expect(result.current.selectedMetric).toMatchObject({
			key: 'stalled-accounts',
		});
	});

	it('is valid when every card is complete', () => {
		const {result} = renderEditor();

		let valid = false;

		act(() => {
			valid = result.current.validate();
		});

		expect(valid).toBe(true);
		expect(result.current.selectedIndex).toBe(0);
	});

	it('gives every new metric its own draft key', () => {
		const {result} = renderEditor();

		act(() => result.current.createMetric());

		const first = (result.current.selectedMetric as {draftKey?: string})
			.draftKey;

		act(() => result.current.createMetric());

		const second = (result.current.selectedMetric as {draftKey?: string})
			.draftKey;

		expect(first).toBeTruthy();
		expect(second).toBeTruthy();
		expect(second).not.toBe(first);
	});

	it('is invalid with an incomplete new metric and selects its card', () => {
		const {result} = renderEditor();

		act(() => {
			result.current.select(1);
			result.current.select(2);
			result.current.createMetric();
		});

		act(() => result.current.select(0));

		let valid = true;

		act(() => {
			valid = result.current.validate();
		});

		expect(valid).toBe(false);
		expect(result.current.selectedIndex).toBe(2);
	});

	it('blocks saving while the form reports a card as incomplete', () => {
		const {result} = renderHook(() =>
			useOverviewMetricsEditor({
				slots: [
					custom,
					getDefaultOverviewMetrics()[1],
					getDefaultOverviewMetrics()[2],
				],
			})
		);

		act(() => {
			result.current.select(1);
			result.current.select(2);
			result.current.select(0);
			result.current.setComplete(false);
		});

		let valid = true;

		act(() => {
			valid = result.current.validate();
		});

		expect(valid).toBe(false);
		expect(result.current.alertMessages).toEqual([]);
	});

	it('shows a blurred field error only on its own card', () => {
		const {result} = renderEditor();

		act(() => result.current.blurField('overviewMetricName'));

		expect(result.current.isFieldErrorVisible('overviewMetricName')).toBe(
			true
		);

		act(() => result.current.select(1));

		expect(result.current.isFieldErrorVisible('overviewMetricName')).toBe(
			false
		);
	});

	it('reports changes only when a card holds another metric', () => {
		const {result} = renderEditor();

		act(() => result.current.select(1));

		expect(result.current.hasUnsavedChanges).toBe(false);

		act(() => result.current.selectMetric(custom));

		expect(result.current.hasUnsavedChanges).toBe(true);
		expect(result.current.slots?.[1]).toBe(custom);
	});

	it('puts the replacement on every card holding a deleted metric', () => {
		const {result} = renderHook(() =>
			useOverviewMetricsEditor({
				slots: [custom, getDefaultOverviewMetrics()[1], custom],
			})
		);

		const [replacement] = getDefaultOverviewMetrics();

		act(() => result.current.replaceDeletedMetric('7', replacement));

		expect(result.current.slots?.map(({id}) => id)).toEqual([
			'suggested-total-accounts',
			'suggested-new-accounts',
			'suggested-total-accounts',
		]);
	});

	it('closes and reopens with fresh state', () => {
		const {result} = renderEditor();

		act(() => result.current.closeEditor());

		expect(result.current.isEditorOpen).toBe(false);

		act(() =>
			result.current.openEditor({
				card: 1,
				slots: getDefaultOverviewMetrics(),
			})
		);

		expect(result.current.selectedIndex).toBe(1);
		expect(result.current.hasUnsavedChanges).toBe(false);
	});
});
