import {getOverviewMetricName} from 'lifecycle/utils/lifecycleLabels';
import type {
	IOverviewMetricDefinition,
	IOverviewMetricDraft,
} from 'shared/api/overview-metrics';
import {OverviewMetricSource} from 'lifecycle/utils/types';
import ValidationError from 'shared/util/ValidationError';

interface IMockLifecycle {
	externalReferenceCode?: string;
	id: string;
	name: string;
	slots: string[];
}

interface IMockState {
	customMetrics: IOverviewMetricDefinition[];
	lifecycles: IMockLifecycle[];
}

export const MOCK_AUTHOR = {id: 'mock-author', name: 'Anneta Smith'};

const SUGGESTED_METRICS: IOverviewMetricDefinition[] = [
	{
		description: '',
		id: 'suggested-total-accounts',
		key: 'total-accounts',
		lifecycles: [],
		name: '',
		source: OverviewMetricSource.Suggested,
	},
	{
		description: '',
		id: 'suggested-new-accounts',
		key: 'new-accounts',
		lifecycles: [],
		name: '',
		source: OverviewMetricSource.Suggested,
	},
	{
		description: '',
		id: 'suggested-stalled-accounts',
		key: 'stalled-accounts',
		lifecycles: [],
		name: '',
		source: OverviewMetricSource.Suggested,
	},
];

const buildFilterMetadata = (
	field: string,
	conditionValue: string,
	operator = 'gt'
) =>
	JSON.stringify({
		conditions: [
			{
				conditionValue,
				field,
				fieldDataCategory: 'Number',
				fieldDataType: 'NUMERIC',
				operator,
			},
		],
		matchLogic: 'all',
	});

const buildInitialState = (): IMockState => ({
	customMetrics: [
		{
			description:
				'Accounts with decreasing product usage or signs of churn risk.',
			filterMetadata: buildFilterMetadata(
				'account.daysSinceLastActivity',
				'60'
			),
			filterString: '((account.daysSinceLastActivity gt 60))',
			id: 'custom-at-risk-accounts',
			lifecycles: [],
			name: 'At Risk Accounts',
			source: OverviewMetricSource.Custom,
		},
		{
			description:
				'New accounts that entered the pipeline stage, excluding cross-sells, upsells, and renewals.',
			filterMetadata: buildFilterMetadata('account.annualRevenue', '0'),
			filterString: '((account.annualRevenue gt 0))',
			id: 'custom-net-new-pipeline-generated',
			lifecycles: [],
			name: 'Net New Pipeline Generated',
			source: OverviewMetricSource.Custom,
		},
		{
			authorId: 'mock-author-adriano',
			authorName: 'Adriano Interaminense',
			createDate: Date.parse('2026-10-28T16:12:00.000Z'),
			description: 'Accounts with annual revenue above 1,000M.',
			filterMetadata: buildFilterMetadata(
				'account.annualRevenue',
				'1000'
			),
			filterString: '((account.annualRevenue gt 1000))',
			id: 'custom-enterprise-accounts',
			lifecycles: [],
			modifiedDate: Date.parse('2026-10-28T16:12:00.000Z'),
			name: 'Enterprise Accounts',
			source: OverviewMetricSource.Custom,
		},
		{
			authorId: 'mock-author-joe',
			authorName: 'Joe Pak',
			createDate: Date.parse('2026-11-17T01:38:00.000Z'),
			description:
				'Accounts with no tracked activity in the last 30 days.',
			filterMetadata: buildFilterMetadata(
				'account.daysSinceLastActivity',
				'30'
			),
			filterString: '((account.daysSinceLastActivity gt 30))',
			id: 'custom-inactive-accounts',
			lifecycles: [],
			modifiedDate: Date.parse('2026-11-17T01:38:00.000Z'),
			name: 'Inactive Accounts',
			source: OverviewMetricSource.Custom,
		},
	],
	lifecycles: [
		{
			id: 'mock-lifecycle-account',
			name: 'Account Lifecycle',
			slots: [
				'custom-inactive-accounts',
				'suggested-new-accounts',
				'custom-enterprise-accounts',
			],
		},
		{
			id: 'mock-lifecycle-partner',
			name: 'Partner Enablement Hub',
			slots: [
				'suggested-total-accounts',
				'custom-enterprise-accounts',
				'suggested-stalled-accounts',
			],
		},
	],
});

let customMetricCount = 0;

let state = buildInitialState();

export const getMockLifecycles = (): IMockLifecycle[] =>
	state.lifecycles.map((lifecycle) => ({
		...lifecycle,
		slots: [...lifecycle.slots],
	}));

const getAllMetrics = () => [...SUGGESTED_METRICS, ...state.customMetrics];

const withLifecycles = (
	metric: IOverviewMetricDefinition
): IOverviewMetricDefinition => ({
	...metric,
	lifecycles: state.lifecycles
		.filter(({slots}) => slots.includes(metric.id))
		.map(({externalReferenceCode, id, name}) => ({
			externalReferenceCode: externalReferenceCode ?? id,
			id,
			name,
		})),
});

const normalize = (value: string) => value.trim().toLowerCase();

const checkName = (name: string, excludedMetricId?: string) => {
	if (
		getAllMetrics().some(
			(metric) =>
				metric.id !== excludedMetricId &&
				normalize(getOverviewMetricName(metric)) === normalize(name)
		)
	) {
		throw new ValidationError(
			'name',
			Liferay.Language.get(
				'a-metric-already-exists-with-that-name.-please-enter-a-different-name'
			)
		);
	}
};

const toSavedFields = ({
	description,
	filterMetadata,
	filterString,
	name,
}: IOverviewMetricDraft) => ({
	description: description.trim(),
	filterMetadata,
	filterString,
	name: name.trim(),
});

export const fetchAll = (): Promise<IOverviewMetricDefinition[]> =>
	Promise.resolve(
		[
			...SUGGESTED_METRICS,
			...[...state.customMetrics].sort((a, b) =>
				a.name.localeCompare(b.name)
			),
		].map(withLifecycles)
	);

export const create = (
	draft: IOverviewMetricDraft
): Promise<IOverviewMetricDefinition> => {
	try {
		checkName(draft.name);
	}
	catch (error) {
		return Promise.reject(error);
	}

	const now = Date.now();

	const created: IOverviewMetricDefinition = {
		...toSavedFields(draft),
		authorId: MOCK_AUTHOR.id,
		authorName: MOCK_AUTHOR.name,
		createDate: now,
		id: `custom-${++customMetricCount}`,
		lifecycles: [],
		modifiedDate: now,
		source: OverviewMetricSource.Custom,
	};

	state.customMetrics = [...state.customMetrics, created];

	return Promise.resolve(withLifecycles(created));
};

export const update = (
	draft: IOverviewMetricDraft & {id: string}
): Promise<IOverviewMetricDefinition> => {
	const existing = state.customMetrics.find(({id}) => id === draft.id);

	if (!existing) {
		return Promise.reject(new Error('Request error'));
	}

	try {
		checkName(draft.name, draft.id);
	}
	catch (error) {
		return Promise.reject(error);
	}

	const updated = {
		...existing,
		...toSavedFields(draft),
		modifiedDate: Date.now(),
	};

	state.customMetrics = state.customMetrics.map((current) =>
		current.id === draft.id ? updated : current
	);

	return Promise.resolve(withLifecycles(updated));
};
export const remove = (
	metricId: string,
	replacementMetricId: string
): Promise<unknown> => {
	if (!state.customMetrics.some(({id}) => id === metricId)) {
		return Promise.reject(new Error('Request error'));
	}

	if (
		replacementMetricId === metricId ||
		!getAllMetrics().some(({id}) => id === replacementMetricId)
	) {
		return Promise.reject(new Error('Request error'));
	}

	state = {
		customMetrics: state.customMetrics.filter(({id}) => id !== metricId),
		lifecycles: state.lifecycles.map((lifecycle) => ({
			...lifecycle,
			slots: lifecycle.slots.map((slotMetricId) =>
				slotMetricId === metricId ? replacementMetricId : slotMetricId
			),
		})),
	};

	return Promise.resolve({});
};

export const findMockMetric = (metricId: string) => {
	const metric = getAllMetrics().find(({id}) => id === metricId);

	return metric && withLifecycles(metric);
};

export const findMockLifecycleSlots = (lifecycleId: string) =>
	state.lifecycles.find(({id}) => id === lifecycleId)?.slots;

export const saveMockLifecycleSlots = ({
	id,
	name,
	slots,
}: Omit<IMockLifecycle, 'name'> & {name?: string}) => {
	const existing = state.lifecycles.find((lifecycle) => lifecycle.id === id);

	state = {
		...state,
		lifecycles: [
			...state.lifecycles.filter((lifecycle) => lifecycle.id !== id),
			{id, name: name ?? existing?.name ?? '', slots},
		],
	};
};
