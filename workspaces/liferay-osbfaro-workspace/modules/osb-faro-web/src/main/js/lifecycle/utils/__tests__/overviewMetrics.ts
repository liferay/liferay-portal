import * as API from 'shared/api';
import {
	IOverviewMetricDefinition,
	updateOverviewMetric,
} from 'shared/api/overview-metrics';
import {
	createOverviewMetricDraft,
	getDefaultOverviewMetrics,
	getOverviewMetricErrors,
	getOverviewMetricSlotName,
	hasOverviewMetricErrors,
	replaceDeletedOverviewMetric,
	saveLifecycleOverviewMetrics,
	toOverviewMetricDraft,
	updateEditedOverviewMetrics,
} from '../overviewMetrics';
import {MatchLogic} from '../stageConfiguration';
import {OverviewMetricSource} from '../types';
import {withCriteria} from '../metricForm';

jest.mock('shared/api/overview-metrics', () => ({
	...jest.requireActual('shared/api/overview-metrics'),
	updateOverviewMetric: jest.fn(({draft}) =>
		Promise.resolve({...draft, lifecycles: [], source: 'custom'})
	),
}));

jest.mock('shared/util/alerts', () => ({
	addAlert: jest.fn(),
}));

const custom: IOverviewMetricDefinition = {
	description: 'Accounts in Brazil.',
	id: '7',
	lifecycles: [],
	name: 'Brazilian Accounts',
	source: OverviewMetricSource.Custom,
};

describe('getDefaultOverviewMetrics', () => {
	it('starts with Total, New and Stalled Accounts', () => {
		expect(
			getDefaultOverviewMetrics().map(getOverviewMetricSlotName)
		).toEqual([
			expect.stringMatching(/^total accounts$/i),
			expect.stringMatching(/^new accounts$/i),
			expect.stringMatching(/^stalled accounts$/i),
		]);
	});
});

describe('toOverviewMetricDraft', () => {
	it('keeps the lifecycles that use the metric', () => {
		const lifecycles = [
			{externalReferenceCode: 'erc-1', id: '1', name: 'Partner Hub'},
		];

		expect(toOverviewMetricDraft({...custom, lifecycles})).toEqual({
			description: custom.description,
			filterMetadata: undefined,
			filterString: undefined,
			id: '7',
			lifecycles,
			name: custom.name,
		});
	});

	it('keeps the draft key of a new metric', () => {
		const draft = createOverviewMetricDraft();

		expect(toOverviewMetricDraft(draft).draftKey).toBe(draft.draftKey);
	});
});

describe('getOverviewMetricErrors', () => {
	const completeCondition = {
		conditionValue: 'Acme',
		field: 'name',
		fieldDataCategory: 'Text',
		fieldDataType: 'STRING',
		key: 'condition-1',
		operator: 'is',
	};

	it('never reports errors for suggested or saved custom metrics', () => {
		[...getDefaultOverviewMetrics(), {...custom, name: ''}].forEach(
			(metric) =>
				expect(
					hasOverviewMetricErrors(getOverviewMetricErrors(metric))
				).toBe(false)
		);
	});

	it('reports every missing field of a new metric', () => {
		expect(
			getOverviewMetricErrors({description: ' ', name: '   '})
		).toEqual({criteria: true, description: true, name: true});
	});

	it('reports nothing once the name, description and a criterion are set', () => {
		const errors = getOverviewMetricErrors(
			withCriteria(
				{description: 'Inactive.', name: 'Inactive Accounts'},
				{conditions: [completeCondition], matchLogic: MatchLogic.All}
			)
		);

		expect(errors).toEqual({
			criteria: false,
			description: false,
			name: false,
		});
		expect(hasOverviewMetricErrors(errors)).toBe(false);
	});
});

describe('updateEditedOverviewMetrics', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('does not send a request for saved or new metrics', async () => {
		const [total, newAccounts] = getDefaultOverviewMetrics();

		await updateEditedOverviewMetrics({
			groupId: '23',
			slots: [total, newAccounts, {description: 'D', name: 'N'}],
		});

		expect(updateOverviewMetric).not.toHaveBeenCalled();
	});
});

describe('saveLifecycleOverviewMetrics', () => {
	it('saves the card entries on the lifecycle, a new metric as a draft', async () => {
		(API as any).lifecycle = {
			updateLifecycleOverviewMetrics: jest.fn(() => Promise.resolve([])),
		};

		await saveLifecycleOverviewMetrics({
			groupId: '23',
			lifecycleId: '9',
			slots: [{description: 'D', name: 'N'}, custom, custom],
		});

		expect(
			API.lifecycle.updateLifecycleOverviewMetrics
		).toHaveBeenCalledWith({
			accountLifecycleMetrics: [
				{
					description: 'D',
					filterMetadata: undefined,
					filterString: undefined,
					name: 'N',
				},
				{id: '7'},
				{id: '7'},
			],
			groupId: '23',
			lifecycleId: '9',
		});
	});
});

describe('replaceDeletedOverviewMetric', () => {
	const replacement: IOverviewMetricDefinition = {
		description: 'Replacement',
		id: 'replacement',
		lifecycles: [],
		name: 'Replacement',
		source: OverviewMetricSource.Custom,
	};

	it('replaces every slot that held the deleted metric', () => {
		const [first, second] = getDefaultOverviewMetrics();

		const slots = replaceDeletedOverviewMetric(
			[first, second, first],
			first.id,
			replacement
		);

		expect(slots).toEqual([replacement, second, replacement]);
	});

	it('keeps the slots when the deleted metric is not in them', () => {
		const slots = getDefaultOverviewMetrics();

		expect(
			replaceDeletedOverviewMetric(slots, 'other', replacement)
		).toEqual(slots);
	});
});
