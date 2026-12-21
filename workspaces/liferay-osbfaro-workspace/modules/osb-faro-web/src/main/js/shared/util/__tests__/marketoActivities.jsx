import {ACTIVITY_PAYLOAD_LAYOUT} from '../activities';
import {formatActivity} from '../marketoActivities';
import {formatPayloadTables} from '../payloadTables';

const buildActivity = (overrides = {}) => ({
	activityDate: '2026-07-16T10:30:00.000Z',
	activityType: 'marketo#erc-1#10',
	activityTypeName: 'Open Email',
	commonActivityType: 'emailOpened',
	primaryAttributeName: 'Mailing',
	primaryAttributeValue: 'Spring Newsletter',
	properties: [
		{name: 'Campaign Run ID', value: '42'},
		{name: 'Device', value: 'iPhone'}
	],
	recordSource: 'data-sources/1',
	...overrides
});

describe('formatActivity', () => {
	it('turns an activity into an event named after its type, described by its primary attribute and timed at its date', () => {
		const activity = formatActivity(buildActivity());

		expect(activity).toEqual(
			expect.objectContaining({
				description: 'Spring Newsletter',
				subtitle: undefined,
				title: 'Open Email'
			})
		);
		expect(activity.time.toISOString()).toBe(
			'2026-07-16T10:30:00.000Z'
		);
		expect(activity.source).toMatch(/marketo/i);
	});

	it('leaves the description empty without a primary attribute value', () => {
		expect(
			formatActivity(buildActivity({primaryAttributeValue: null}))
				.description
		).toBe('');
		expect(
			formatActivity(
				buildActivity({
					primaryAttributeName: undefined,
					primaryAttributeValue: undefined
				})
			).description
		).toBe('');
	});

	it('tolerates an activity without a type or type name', () => {
		const activity = formatActivity(
			buildActivity({activityType: null, activityTypeName: null})
		);

		expect(activity.title).toBe('');
		expect(activity.source).toBeUndefined();
	});

	it('adds the new status to a program status change', () => {
		const activity = formatActivity(
			buildActivity({
				activityTypeName: 'Change Status in Progression',
				commonActivityType: 'programStatusChanged',
				primaryAttributeValue: 'Partner Newsletter',
				properties: [
					{name: 'New Status', value: 'Clicked'},
					{name: 'Old Status', value: 'Opened'}
				]
			})
		);

		expect(activity.description).toBe('Partner Newsletter: Clicked');
	});

	it('keeps the program alone when a status change has no new status', () => {
		const activity = formatActivity(
			buildActivity({
				commonActivityType: 'programStatusChanged',
				primaryAttributeValue: 'Partner Newsletter',
				properties: []
			})
		);

		expect(activity.description).toBe('Partner Newsletter');
	});

	describe('score change', () => {
		const buildScoreChange = (properties) =>
			formatActivity(
				buildActivity({
					activityTypeName: 'Change Score',
					commonActivityType: 'scoreChanged',
					primaryAttributeValue: 'Lead Score',
					properties
				})
			).description;

		it('shows the new score and the difference from the old one', () => {
			expect(
				buildScoreChange([
					{name: 'Change Value', value: '{{my.score}}'},
					{name: 'New Value', value: '50'},
					{name: 'Old Value', value: '40'}
				])
			).toBe('Lead Score: 50 (+10)');
		});

		it('shows a drop with its sign', () => {
			expect(
				buildScoreChange([
					{name: 'New Value', value: '35'},
					{name: 'Old Value', value: '40'}
				])
			).toBe('Lead Score: 35 (-5)');
		});

		it('uses a plain signed change value when there is no old score', () => {
			expect(
				buildScoreChange([
					{name: 'Change Value', value: '+10'},
					{name: 'New Value', value: '10'}
				])
			).toBe('Lead Score: 10 (+10)');
		});

		it('shows only the new score when the change is a formula', () => {
			expect(
				buildScoreChange([
					{name: 'Change Value', value: '{{my.IMP-score-Website CHV}}'},
					{name: 'New Value', value: '40'}
				])
			).toBe('Lead Score: 40');
		});

		it('keeps the score name alone without a new score', () => {
			expect(
				buildScoreChange([{name: 'Change Value', value: '+10'}])
			).toBe('Lead Score');
		});
	});

	it('lays its properties out as name and value rows of a single table', () => {
		const {attributes} = formatActivity(buildActivity());

		const tables = formatPayloadTables(
			attributes,
			ACTIVITY_PAYLOAD_LAYOUT
		);

		expect(tables).toHaveLength(1);
		expect(tables[0].rows).toEqual([
			{property: 'Campaign Run ID', value: '42'},
			{property: 'Device', value: 'iPhone'}
		]);
	});

	it('has no attributes without properties', () => {
		expect(
			formatPayloadTables(
				formatActivity(buildActivity({properties: null}))
					.attributes,
				ACTIVITY_PAYLOAD_LAYOUT
			)
		).toEqual([]);
	});

	it('names no source for an activity that is not from Marketo', () => {
		expect(
			formatActivity(buildActivity({activityType: 'other#erc-1#1'}))
		).not.toHaveProperty('source');
	});
});
