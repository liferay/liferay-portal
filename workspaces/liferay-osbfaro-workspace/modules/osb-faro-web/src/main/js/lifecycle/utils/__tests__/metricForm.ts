import {
	copyMetric,
	getOtherLifecycles,
	isMetricComplete,
	withCriteria,
} from '../metricForm';
import {
	LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_METRIC_NAME_MAX_LENGTH,
} from 'lifecycle/utils/constants';
import {createOverviewMetricDraft} from 'lifecycle/utils/overviewMetrics';
import {criteriaFromRule} from 'lifecycle/utils/lifecyclePayload';
import {MatchLogic} from 'lifecycle/utils/stageConfiguration';

const completeCondition = {
	conditionValue: 'Acme',
	field: 'name',
	fieldDataCategory: 'Text',
	fieldDataType: 'STRING',
	key: 'condition-1',
	operator: 'is',
};

const buildMetric = (overrides = {}) => ({
	...withCriteria(
		{
			...createOverviewMetricDraft(),
			description: 'Description',
			name: 'Metric',
		},
		{conditions: [completeCondition], matchLogic: MatchLogic.All}
	),
	...overrides,
});

describe('metricForm', () => {
	describe('isMetricComplete', () => {
		it('is incomplete for a new draft', () => {
			expect(isMetricComplete(createOverviewMetricDraft())).toBe(false);
		});

		it('requires name, description and one complete criterion', () => {
			const metric = buildMetric();

			expect(isMetricComplete(metric)).toBe(true);
			expect(isMetricComplete({...metric, name: '  '})).toBe(false);
			expect(isMetricComplete({...metric, description: ''})).toBe(false);
			expect(
				isMetricComplete(
					withCriteria(metric, {
						conditions: [
							{...completeCondition, conditionValue: null},
						],
						matchLogic: MatchLogic.All,
					})
				)
			).toBe(false);
		});

		it('rejects a half-filled criterion next to a complete one', () => {
			expect(
				isMetricComplete(
					withCriteria(buildMetric(), {
						conditions: [
							completeCondition,
							{...completeCondition, conditionValue: null},
						],
						matchLogic: MatchLogic.All,
					})
				)
			).toBe(false);
		});

		it('enforces the length limits', () => {
			expect(
				isMetricComplete(
					buildMetric({
						name: 'a'.repeat(LIFECYCLE_METRIC_NAME_MAX_LENGTH + 1),
					})
				)
			).toBe(false);

			expect(
				isMetricComplete(
					buildMetric({
						description: 'a'.repeat(
							LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH + 1
						),
					})
				)
			).toBe(false);

			expect(
				isMetricComplete(
					buildMetric({
						description: 'a'.repeat(
							LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH
						),
					})
				)
			).toBe(true);
		});
	});

	describe('withCriteria', () => {
		it('round-trips the criteria through the filter metadata', () => {
			const metric = withCriteria(createOverviewMetricDraft(), {
				conditions: [completeCondition],
				matchLogic: MatchLogic.Any,
			});

			expect(metric.filterString).toBeTruthy();

			const criteria = criteriaFromRule(metric);

			expect(criteria.matchLogic).toBe(MatchLogic.Any);
			expect(criteria.conditions[0]).toEqual(
				expect.objectContaining({conditionValue: 'Acme', field: 'name'})
			);
		});
	});

	describe('copyMetric', () => {
		it('detaches the metric and suffixes the name', () => {
			const result = copyMetric({
				...createOverviewMetricDraft(),
				accountLifecycles: [
					{externalReferenceCode: 'a-erc', id: 'a', name: 'A'},
				],
				id: 'custom-1',
				name: 'Enterprise',
			});

			expect(result.id).toBeUndefined();
			expect(result.accountLifecycles).toBeUndefined();
			expect(result.name).toBe('Enterprise (1)');
		});

		it('picks the lowest copy number that is still free', () => {
			const result = copyMetric(
				{...createOverviewMetricDraft(), name: 'Enterprise'},
				['Enterprise', 'enterprise (1)', 'Enterprise (3)']
			);

			expect(result.name).toBe('Enterprise (2)');
		});

		it('keeps the name within the limit', () => {
			const result = copyMetric({
				...createOverviewMetricDraft(),
				name: 'a'.repeat(LIFECYCLE_METRIC_NAME_MAX_LENGTH),
			});

			expect(result.name).toHaveLength(LIFECYCLE_METRIC_NAME_MAX_LENGTH);
			expect(result.name.endsWith(' (1)')).toBe(true);
		});

		it('leaves no space before the suffix when the cut lands on one', () => {
			const result = copyMetric({
				...createOverviewMetricDraft(),
				name: `${'a'.repeat(45)} ${'b'.repeat(4)}`,
			});

			expect(result.name).toBe(`${'a'.repeat(45)} (1)`);
		});

		it('keeps an empty name empty', () => {
			expect(
				copyMetric({...createOverviewMetricDraft(), name: '  '}).name
			).toBe('');
		});
	});

	describe('getOtherLifecycles', () => {
		it('excludes the current lifecycle', () => {
			expect(
				getOtherLifecycles(
					{
						...createOverviewMetricDraft(),
						accountLifecycles: [
							{
								externalReferenceCode: 'a-erc',
								id: 'a',
								name: 'A',
							},
							{
								externalReferenceCode: 'b-erc',
								id: 'b',
								name: 'B',
							},
						],
					},
					'a-erc'
				)
			).toEqual([{externalReferenceCode: 'b-erc', id: 'b', name: 'B'}]);
		});

		it('returns nothing for a metric without lifecycles', () => {
			expect(
				getOtherLifecycles(createOverviewMetricDraft(), 'a')
			).toEqual([]);
		});
	});
});
