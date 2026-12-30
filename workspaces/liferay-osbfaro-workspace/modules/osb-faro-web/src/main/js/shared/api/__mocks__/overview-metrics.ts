export const createOverviewMetric = jest.fn(() =>
	Promise.resolve({
		accountLifecycleMetricSource: 'CUSTOM',
		accountLifecycles: [],
		description: '',
		id: 'custom-1',
		name: '',
	})
);

export const deleteOverviewMetric = jest.fn(() => Promise.resolve({}));

export const fetchOverviewMetrics = jest.fn(() => Promise.resolve([]));

export const updateOverviewMetric = jest.fn(() =>
	Promise.resolve({
		accountLifecycleMetricSource: 'CUSTOM',
		accountLifecycles: [],
		description: '',
		id: 'custom-1',
		name: '',
	})
);
