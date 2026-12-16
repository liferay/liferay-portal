import * as API from 'shared/api';
import {
	createOverviewMetric,
	IOverviewMetricDefinition,
	updateOverviewMetric,
} from 'shared/api/overview-metrics';
import {
	getDefaultOverviewMetrics,
	getOverviewMetricErrors,
	getOverviewMetricSlotName,
	hasOverviewMetricErrors,
	persistOverviewMetrics,
	replaceDeletedOverviewMetric,
	saveLifecycleOverviewMetrics,
	toOverviewMetricDraft,
} from '../overviewMetrics';
import {MatchLogic} from '../stageConfiguration';
import {OverviewMetricSource} from '../types';
import {withCriteria} from '../metricForm';

jest.mock('shared/api/overview-metrics', () => ({
	createOverviewMetric: jest.fn(({draft}) =>
		Promise.resolve({
			...draft,
			id: 'created',
			lifecycles: [],
			source: 'custom',
		})
	),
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

describe('persistOverviewMetrics', () => {
	beforeEach(() => {
		jest.clearAllMocks();
	});

	it('keeps saved metrics without a request', async () => {
		const [total, newAccounts] = getDefaultOverviewMetrics();

		await expect(
			persistOverviewMetrics({
				channelId: '123',
				groupId: '23',
				slots: [total, newAccounts, custom],
			})
		).resolves.toEqual([total, newAccounts, custom]);

		expect(createOverviewMetric).not.toHaveBeenCalled();
		expect(updateOverviewMetric).not.toHaveBeenCalled();
	});

	it('creates a new metric once even when it fills two cards', async () => {
		const draft = {description: 'Inactive.', name: 'Inactive Accounts'};

		const metrics = await persistOverviewMetrics({
			channelId: '123',
			groupId: '23',
			slots: [draft, draft, custom],
		});

		expect(createOverviewMetric).toHaveBeenCalledTimes(1);
		expect(createOverviewMetric).toHaveBeenCalledWith({
			channelId: '123',
			draft,
			groupId: '23',
		});
		expect(metrics.map(({id}) => id)).toEqual(['created', 'created', '7']);
	});

	it('updates a changed custom metric', async () => {
		const draft = toOverviewMetricDraft({
			...custom,
			name: 'Accounts in Brazil',
		});

		await persistOverviewMetrics({
			channelId: '123',
			groupId: '23',
			slots: [draft, custom, getDefaultOverviewMetrics()[2]],
		});

		expect(updateOverviewMetric).toHaveBeenCalledWith({
			draft: expect.objectContaining({
				id: '7',
				name: 'Accounts in Brazil',
			}),
			groupId: '23',
		});
		expect(createOverviewMetric).not.toHaveBeenCalled();
	});
});

describe('saveLifecycleOverviewMetrics', () => {
	it('saves the metric of each card on the lifecycle', async () => {
		(API as any).lifecycle = {
			updateLifecycleOverviewMetrics: jest.fn(({overviewMetricIds}) =>
				Promise.resolve(overviewMetricIds)
			),
		};

		await saveLifecycleOverviewMetrics({
			channelId: '123',
			groupId: '23',
			lifecycleId: '9',
			slots: [{description: 'D', name: 'N'}, custom, custom],
		});

		expect(
			API.lifecycle.updateLifecycleOverviewMetrics
		).toHaveBeenCalledWith({
			groupId: '23',
			lifecycleId: '9',
			overviewMetricIds: ['created', '7', '7'],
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
