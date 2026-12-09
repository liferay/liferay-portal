export const createOverviewMetric = jest.fn(() =>
	Promise.resolve({
		description: '',
		id: 'custom-1',
		lifecycles: [],
		name: '',
		source: 'custom',
	})
);

export const deleteOverviewMetric = jest.fn(() => Promise.resolve({}));

export const fetchOverviewMetrics = jest.fn(() => Promise.resolve([]));

export const updateOverviewMetric = jest.fn(() =>
	Promise.resolve({
		description: '',
		id: 'custom-1',
		lifecycles: [],
		name: '',
		source: 'custom',
	})
);
