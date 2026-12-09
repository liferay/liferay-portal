import {
	createMetricDraft,
	criteriaFromMetric,
	getMetricErrors,
	getOtherLifecycles,
	isMetricComplete,
	saveAsNewMetric,
	withCriteria,
} from '../metricForm';
import {
	LIFECYCLE_METRIC_DESCRIPTION_MAX_LENGTH,
	LIFECYCLE_METRIC_NAME_MAX_LENGTH,
} from 'lifecycle/utils/constants';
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
		{...createMetricDraft(), description: 'Description', name: 'Metric'},
		{conditions: [completeCondition], matchLogic: MatchLogic.All}
	),
	...overrides,
});

describe('metricForm', () => {
	describe('getMetricErrors', () => {
		it('reports every missing required field of a new draft', () => {
			expect(getMetricErrors(createMetricDraft())).toEqual({
				criteria: true,
				description: true,
				name: true,
			});
		});

		it('reports nothing for a complete metric', () => {
			expect(getMetricErrors(buildMetric())).toEqual({});
		});

		it('treats blank text as missing', () => {
			expect(
				getMetricErrors(buildMetric({description: '  ', name: ' '}))
			).toEqual({description: true, name: true});
		});

		it('reports a half-filled criterion', () => {
			expect(
				getMetricErrors(
					withCriteria(buildMetric(), {
						conditions: [
							{...completeCondition, conditionValue: null},
						],
						matchLogic: MatchLogic.All,
					})
				)
			).toEqual({criteria: true});
		});
	});

	describe('isMetricComplete', () => {
		it('is incomplete for a new draft', () => {
			expect(isMetricComplete(createMetricDraft())).toBe(false);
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

	describe('withCriteria and criteriaFromMetric', () => {
		it('round-trips the criteria through the filter metadata', () => {
			const metric = withCriteria(createMetricDraft(), {
				conditions: [completeCondition],
				matchLogic: MatchLogic.Any,
			});

			expect(metric.filterString).toBeTruthy();

			const criteria = criteriaFromMetric(metric);

			expect(criteria.matchLogic).toBe(MatchLogic.Any);
			expect(criteria.conditions[0]).toEqual(
				expect.objectContaining({conditionValue: 'Acme', field: 'name'})
			);
		});

		it('keeps one empty criterion when the metric has none', () => {
			expect(
				criteriaFromMetric(createMetricDraft()).conditions
			).toHaveLength(1);
		});
	});

	describe('saveAsNewMetric', () => {
		it('detaches the metric and suffixes the name', () => {
			const result = saveAsNewMetric({
				...createMetricDraft(),
				id: 'custom-1',
				lifecycles: [
					{externalReferenceCode: 'a-erc', id: 'a', name: 'A'},
				],
				name: 'Enterprise',
			});

			expect(result.id).toBeUndefined();
			expect(result.lifecycles).toBeUndefined();
			expect(result.name).toBe('Enterprise (1)');
		});

		it('picks the lowest copy number that is still free', () => {
			const result = saveAsNewMetric(
				{...createMetricDraft(), name: 'Enterprise'},
				['Enterprise', 'enterprise (1)', 'Enterprise (3)']
			);

			expect(result.name).toBe('Enterprise (2)');
		});

		it('keeps the name within the limit', () => {
			const result = saveAsNewMetric({
				...createMetricDraft(),
				name: 'a'.repeat(LIFECYCLE_METRIC_NAME_MAX_LENGTH),
			});

			expect(result.name).toHaveLength(LIFECYCLE_METRIC_NAME_MAX_LENGTH);
			expect(result.name.endsWith(' (1)')).toBe(true);
		});

		it('leaves no space before the suffix when the cut lands on one', () => {
			const result = saveAsNewMetric({
				...createMetricDraft(),
				name: `${'a'.repeat(45)} ${'b'.repeat(4)}`,
			});

			expect(result.name).toBe(`${'a'.repeat(45)} (1)`);
		});

		it('keeps an empty name empty', () => {
			expect(
				saveAsNewMetric({...createMetricDraft(), name: '  '}).name
			).toBe('');
		});
	});

	describe('getOtherLifecycles', () => {
		it('excludes the current lifecycle', () => {
			expect(
				getOtherLifecycles(
					{
						...createMetricDraft(),
						lifecycles: [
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
			expect(getOtherLifecycles(createMetricDraft(), 'a')).toEqual([]);
		});
	});
});
