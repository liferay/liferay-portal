import lang from './lang';

global.Liferay = {
	destroyComponent: jest.fn(),
	detach: jest.fn(),
	FeatureFlags: {},
	Language: {
		available: {
			en_US: 'English (United States)',
			es_ES: 'español (España)',
			ja_JP: '日本語 (日本)',
			pt_BR: 'português (Brasil)',
		},
		get: lang,
	},
	on: jest.fn(),
	Util: {
		escapeHTML: (string) =>
			string
				.replace(/&/g, '&amp;')
				.replace(/</g, '&lt;')
				.replace(/>/g, '&gt;')
				.replace(/"/g, '&quot;')
				.replace(/'/g, '&#039;'),
		fetch: () =>
			Promise.resolve({
				json: () => Promise.resolve({items: []}),
			}),
		navigate: jest.fn(),
		openToast: jest.fn(),
		Session: {
			set: () => Promise.resolve(),
		},
	},
};
