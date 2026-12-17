import {makeEntityTreeItem} from '../syncedDataTreeItem';
import {makeSyncedDataField} from '../../__fixtures__/syncedData';

const CAMPAIGN = {
	entityType: 'CAMPAIGN',
	fields: [
		makeSyncedDataField({name: 'Id', required: true}),
		makeSyncedDataField({name: 'Description'}),
	],
	label: 'Campaigns',
	requiredEntityTypes: [],
};

const CAMPAIGN_MEMBER = {
	entityType: 'CAMPAIGNMEMBER',
	fields: [makeSyncedDataField({name: 'HasResponded'})],
	label: 'Campaign Members',
	requiredEntityTypes: ['CAMPAIGN'],
};

const entities = [CAMPAIGN, CAMPAIGN_MEMBER];

describe('makeEntityTreeItem', () => {
	it('locks only the required attributes of an available entity', () => {
		const {children, disabled} = makeEntityTreeItem({
			entities,
			entity: CAMPAIGN,
			selection: {},
		});

		expect(disabled).toBe(false);
		expect(children).toEqual([
			expect.objectContaining({disabled: true, label: 'Id'}),
			expect.objectContaining({disabled: false, label: 'Description'}),
		]);
	});

	it('locks an entity and its attributes until the required entity is selected', () => {
		const blockedItem = makeEntityTreeItem({
			entities,
			entity: CAMPAIGN_MEMBER,
			selection: {},
		});

		expect(blockedItem).toEqual(
			expect.objectContaining({
				children: [expect.objectContaining({disabled: true})],
				disabled: true,
				hint: 'Requires Campaigns',
			})
		);

		const availableItem = makeEntityTreeItem({
			entities,
			entity: CAMPAIGN_MEMBER,
			selection: {CAMPAIGN: ['Id']},
		});

		expect(availableItem).toEqual(
			expect.objectContaining({
				children: [expect.objectContaining({disabled: false})],
				disabled: false,
				hint: undefined,
			})
		);
	});
});
