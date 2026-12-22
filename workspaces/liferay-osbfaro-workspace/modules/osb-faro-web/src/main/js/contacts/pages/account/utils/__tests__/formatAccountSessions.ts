import formatAccountSessions from '../formatAccountSessions';
import {
	AccountIndividualActivity,
	AccountUserSession,
} from 'shared/queries/AccountUserSessionQuery';
import {
	SessionEvent,
	TimelineDay,
	VerticalTimelineHeader,
	VerticalTimelineIndividual,
	VerticalTimelineSession,
} from 'shared/util/activities';
import {mockPageConfig} from 'test/mock-page-context';

const config = mockPageConfig();

const ANONYMOUS_USER = Liferay.Language.get('anonymous-user');

type Item = SessionEvent | VerticalTimelineIndividual | VerticalTimelineSession;

const isIndividual = (item: Item): item is VerticalTimelineIndividual =>
	'individual' in item;

const isSession = (item: Item): item is VerticalTimelineSession =>
	'session' in item;

const isActivity = (item: Item): item is SessionEvent =>
	!isIndividual(item) && !isSession(item);

const headersOf = (days: TimelineDay[]): VerticalTimelineHeader[] =>
	days.map(({header}) => header);

const individualsOf = (days: TimelineDay[]): VerticalTimelineIndividual[] =>
	days.flatMap(({items}) => items as Item[]).filter(isIndividual);

const sessionsOf = (days: TimelineDay[]): VerticalTimelineSession[] =>
	days.flatMap(({items}) => items as Item[]).filter(isSession);

const kindOf = (item: Item): string => {
	if (isIndividual(item)) {
		return 'individual';
	}

	if (isSession(item)) {
		return 'session';
	}

	return item.title;
};

const activitiesOf = (days: TimelineDay[]): SessionEvent[] =>
	days.flatMap(({items}) => items as Item[]).filter(isActivity);

const buildActivity = (
	overrides: Partial<AccountIndividualActivity> = {}
): AccountIndividualActivity => ({
	activityDate: '2026-07-16T11:00:00.000Z',
	activityType: 'marketo#1#10',
	activityTypeName: 'Open Email',
	commonActivityType: 'emailOpened',
	individualId: 'ind-1',
	individualName: 'Ada Lovelace',
	primaryAttributeName: 'Mailing ID',
	primaryAttributeValue: 'Newsletter',
	properties: [],
	recordSource: 'data-sources/1',
	...overrides,
});

const buildSession = (
	overrides: Record<string, unknown> = {}
): AccountUserSession =>
	({
		browserName: 'Chrome',
		completeDate: null,
		contentLanguageId: 'en-US',
		createDate: '2026-07-16T10:00:00.000Z',
		devicePixelRatio: 1,
		deviceType: 'Desktop',
		events: [
			{
				applicationId: 'Page',
				assetTitle: 'Home',
				canonicalUrl: 'https://liferay.com/home',
				createDate: '2026-07-16T10:00:00.000Z',
				name: 'pageViewed',
				pageGroupId: 'https://liferay.com/home',
				properties: [],
			},
		],
		individualId: null,
		languageId: 'en-US',
		screenHeight: 1080,
		screenWidth: 1920,
		timezoneOffset: '-03:00',
		userAgent: 'Mozilla/5.0',
		userId: null,
		userName: null,
		...overrides,
	}) as unknown as AccountUserSession;

describe('formatAccountSessions', () => {
	it('returns an empty array when there are no sessions', () => {
		expect(formatAccountSessions(config, [])).toEqual([]);
	});

	it('groups sessions by day, emitting one individual row per individual ahead of their sessions', () => {
		const days = formatAccountSessions(config, [
			buildSession({
				createDate: '2026-07-16T10:00:00.000Z',
				individualId: 'ind-1',
				userName: 'Ada Lovelace',
			}),
			buildSession({
				createDate: '2026-07-16T09:00:00.000Z',
				individualId: 'ind-2',
				userName: 'Alan Turing',
			}),
			buildSession({
				createDate: '2026-07-15T10:00:00.000Z',
				individualId: 'ind-3',
				userName: 'Grace Hopper',
			}),
		]);

		expect(days).toHaveLength(2);
		expect(sessionsOf(days)).toHaveLength(3);
		expect(
			individualsOf(days).map((individual) => individual.individualName)
		).toEqual(['Ada Lovelace', 'Alan Turing', 'Grace Hopper']);
	});

	it('carries the job title of a known individual onto their row', () => {
		const days = formatAccountSessions(config, [
			buildSession({
				individualId: 'ind-1',
				jobTitle: 'Plant Manager',
				userName: 'Elena Ruiz',
			}),
		]);

		expect(individualsOf(days)[0].jobTitle).toBe('Plant Manager');
	});

	it('leaves the job title off a row whose session has none', () => {
		const days = formatAccountSessions(config, [
			buildSession({individualId: 'ind-1', userName: 'Elena Ruiz'}),
		]);

		expect(individualsOf(days)[0]).not.toHaveProperty('jobTitle');
	});

	it('keeps each day self-contained, holding only that day rows', () => {
		const days = formatAccountSessions(config, [
			buildSession({
				createDate: '2026-07-16T10:00:00.000Z',
				individualId: 'ind-1',
				userName: 'Ada Lovelace',
			}),
			buildSession({
				createDate: '2026-07-15T10:00:00.000Z',
				individualId: 'ind-3',
				userName: 'Grace Hopper',
			}),
		]);

		expect(individualsOf([days[0]])).toHaveLength(1);
		expect(individualsOf([days[1]])).toHaveLength(1);
		expect(sessionsOf([days[0]])).toHaveLength(1);
	});

	it('does not repeat the individual row for later sessions of the same day', () => {
		const days = formatAccountSessions(config, [
			buildSession({
				createDate: '2026-07-16T10:00:00.000Z',
				individualId: 'ind-1',
				userName: 'Ada Lovelace',
			}),
			buildSession({
				createDate: '2026-07-16T08:00:00.000Z',
				individualId: 'ind-1',
				userName: 'Ada Lovelace',
			}),
		]);

		expect(individualsOf(days)).toHaveLength(1);
		expect(sessionsOf(days)).toHaveLength(2);
	});

	it('always shows the generic "Anonymous User" label for an individual without an individualId, regardless of the tracked userName', () => {
		const [individual] = individualsOf(
			formatAccountSessions(config, [
				buildSession({individualId: null, userName: 'tracked-name'}),
			])
		);

		expect(individual.isAnonymous).toBe(true);
		expect(individual.individualName).toBe(ANONYMOUS_USER);
	});

	it('marks an individual with an individualId as known', () => {
		const [individual] = individualsOf(
			formatAccountSessions(config, [
				buildSession({individualId: 'ind-1', userName: 'Grace Hopper'}),
			])
		);

		expect(individual.isAnonymous).toBe(false);
		expect(individual.individualName).toBe('Grace Hopper');
	});

	it('links a known individual to their profile by individualId', () => {
		const [individual] = individualsOf(
			formatAccountSessions(
				config,
				[
					buildSession({
						individualId: 'ind-1',
						userId: 'abc123',
						userName: 'Grace Hopper',
					}),
				],
				{channelId: '420253908131944590', groupId: 'liferay.com'}
			)
		);

		expect(individual.individualUrl).toBe('/individual?id=ind-1');
	});

	it('links an anonymous individual by their userId when there is no individualId', () => {
		const [individual] = individualsOf(
			formatAccountSessions(
				config,
				[buildSession({userId: 'abc123', userName: null})],
				{channelId: '420253908131944590', groupId: 'liferay.com'}
			)
		);

		expect(individual.isAnonymous).toBe(true);
		expect(individual.individualId).toBe('abc123');
		expect(individual.individualUrl).toBe('/individual?id=abc123');
	});

	it('does not link an individual without an individualId or userId', () => {
		const [individual] = individualsOf(
			formatAccountSessions(
				config,
				[
					buildSession({
						individualId: null,
						userId: null,
						userName: 'Grace Hopper',
					}),
				],
				{channelId: '420253908131944590', groupId: 'liferay.com'}
			)
		);

		expect(individual.isAnonymous).toBe(true);
		expect(individual.individualName).toBe(ANONYMOUS_USER);
		expect(individual.individualUrl).toBeUndefined();
	});

	it('groups every anonymous session with neither an individualId nor a userId under a single individual', () => {
		const days = formatAccountSessions(config, [
			buildSession({
				createDate: '2026-07-16T10:00:00.000Z',
				individualId: null,
				userId: null,
				userName: null,
			}),
			buildSession({
				createDate: '2026-07-16T09:00:00.000Z',
				individualId: null,
				userId: null,
				userName: null,
			}),
		]);

		const individuals = individualsOf(days);

		expect(individuals).toHaveLength(1);
		expect(individuals[0].individualName).toBe(ANONYMOUS_USER);
		expect(sessionsOf(days)).toHaveLength(2);
	});

	it('orders days most-recent first and sums the day event totals', () => {
		const dayHeaders = headersOf(
			formatAccountSessions(config, [
				buildSession({
					createDate: '2026-07-15T10:00:00.000Z',
					events: [{}, {}],
					userName: 'A',
				}),
				buildSession({
					createDate: '2026-07-16T10:00:00.000Z',
					events: [{}],
					userName: 'B',
				}),
			])
		);

		expect(dayHeaders[0].totalEvents).toBe(1);
		expect(dayHeaders[1].totalEvents).toBe(2);
	});

	it("includes accountId and accountName in a page group's dashboard link", () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [buildSession()], {
				accountId: 'acc-1',
				accountName: 'Acme Corporation',
				channelId: '420253908131944590',
				groupId: 'liferay.com',
			})
		);

		const [pageGroup] = session.nestedItems as {descriptionUrl?: string}[];

		expect(pageGroup.descriptionUrl).toContain('accountId=acc-1');
		expect(pageGroup.descriptionUrl).toContain('accountName=Acme');
	});

	it('maps session attributes with the correct field names', () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [
				buildSession({userName: 'Ada Lovelace'}),
			])
		);

		expect(session.attributes).toMatchObject({
			contentLanguageId: 'en-US',
			devicePixelRatio: 1,
			languageId: 'en-US',
			screenHeight: 1080,
			screenWidth: 1920,
			timezoneOffset: '-03:00',
		});
	});

	it.each([
		['an anonymous session leaves out', null, undefined],
		['a known session keeps', 'ind-1', 'Grace Hopper'],
	])(
		"%s the tracked userName in its attributes, matching its individual's row",
		(_, individualId, expected) => {
			const [session] = sessionsOf(
				formatAccountSessions(config, [
					buildSession({individualId, userName: 'Grace Hopper'}),
				])
			);

			expect(session.attributes.userName).toBe(expected);
		}
	);

	it('marks the session, sets its total events and passes through the device fields', () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [
				buildSession({
					browserName: 'Firefox',
					deviceType: 'Mobile',
					events: [{applicationId: 'Page'}, {applicationId: 'Form'}],
				}),
			])
		);

		expect(session.session).toBe(true);
		expect(session.applicationId).toBe('Page');
		expect(session.browserName).toBe('Firefox');
		expect(session.device).toBe('Mobile');
		expect(session.totalEvents).toBe(2);
	});

	it('marks a webhook session as having no reliable timestamps', () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [
				buildSession({userAgent: 'HubSpot Webhook'}),
			])
		);

		expect(session.noTimestamps).toBe(true);
	});

	it('groups the session events by the page they happened on', () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [
				buildSession({
					events: [
						{
							applicationId: 'Page',
							canonicalUrl: 'https://liferay.com/home',
							createDate: '2026-07-16T10:00:00.000Z',
							name: 'pageViewed',
							pageGroupId: 'https://liferay.com/home',
							pageTitle: 'Home',
						},
						{
							applicationId: 'Page',
							canonicalUrl: 'https://liferay.com/home',
							createDate: '2026-07-16T10:01:00.000Z',
							name: 'formSubmitted',
							pageGroupId: 'https://liferay.com/home',
						},
					],
				}),
			])
		);

		expect(session.nestedItems).toHaveLength(1);
		expect(session.nestedItems[0]).toMatchObject({
			pageGroup: true,
			title: 'Home',
			totalEvents: 2,
		});
	});

	it('carries the experience a page view was served by, same as the individual stream', () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [
				buildSession({
					events: [
						{
							applicationId: 'Page',
							canonicalUrl: 'https://liferay.com/home',
							createDate: '2026-07-16T10:00:00.000Z',
							experienceId: '39201',
							experienceName: 'Q3 Promo Experience',
							name: 'pageViewed',
							pageGroupId: 'https://liferay.com/home',
							pageTitle: 'Home',
						},
					],
				}),
			])
		);

		expect(session.nestedItems[0]).toMatchObject({
			experienceNames: ['Q3 Promo Experience'],
		});
	});

	it('carries the acquisition parameters of a page view, which the expanded event renders as its UTM parameters table', () => {
		const [session] = sessionsOf(
			formatAccountSessions(config, [
				buildSession({
					events: [
						{
							acquisitionProperties: [
								{name: 'utm_medium', value: 'online-ad'},
								{name: 'utm_source', value: 'google-net'},
							],
							applicationId: 'Page',
							canonicalUrl: 'https://liferay.com/home',
							createDate: '2026-07-16T10:00:00.000Z',
							name: 'pageViewed',
							pageGroupId: 'https://liferay.com/home',
							pageTitle: 'Home',
						},
					],
				}),
			])
		);

		const [pageGroup] = session.nestedItems as {
			nestedItems: {attributes: Record<string, unknown>}[];
		}[];

		expect(pageGroup.nestedItems[0].attributes).toMatchObject({
			acquisitionProperties: {
				utm_medium: 'online-ad',
				utm_source: 'google-net',
			},
		});
	});
	it('shows a day with only activities under the individual each activity belongs to', () => {
		const days = formatAccountSessions(config, [], {}, [
			buildActivity({
				activityDate: '2026-07-17T09:00:00.000Z',
				individualId: 'ind-2',
				individualName: 'Alan Turing',
			}),
		]);

		expect(days).toHaveLength(1);
		expect(
			individualsOf(days).map((individual) => individual.individualName)
		).toEqual(['Alan Turing']);
		expect(activitiesOf(days).map(({title}) => title)).toEqual([
			'Open Email',
		]);
		expect(headersOf(days)[0].totalEvents).toBe(1);
	});

	it("merges an individual's activities with their sessions of the same day, newest first", () => {
		const days = formatAccountSessions(
			config,
			[
				buildSession({
					createDate: '2026-07-16T10:00:00.000Z',
					individualId: 'ind-1',
					userName: 'Ada Lovelace',
				}),
			],
			{},
			[
				buildActivity({activityDate: '2026-07-16T11:00:00.000Z'}),
				buildActivity({
					activityDate: '2026-07-16T09:00:00.000Z',
					activityTypeName: 'Click Email',
				}),
			]
		);

		const items = days[0].items as Item[];

		expect(items.filter(isIndividual)).toHaveLength(1);
		expect(items.map(kindOf)).toEqual([
			'individual',
			'Open Email',
			'session',
			'Click Email',
		]);
		expect(headersOf(days)[0].totalEvents).toBe(3);
	});

	it('links the individual of an activity to their profile', () => {
		const days = formatAccountSessions(
			config,
			[],
			{channelId: '1', groupId: '2'},
			[buildActivity({individualId: 'ind-9'})]
		);

		expect(individualsOf(days)[0].individualUrl).toContain('ind-9');
	});

	it('leaves out activities without a date', () => {
		expect(
			formatAccountSessions(config, [], {}, [
				buildActivity({activityDate: null}),
			])
		).toEqual([]);
	});
});
