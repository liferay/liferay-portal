import {filterEntities, toggleSelectedKey} from '../syncedDataSelection';
import {SYNCED_DATA_ENTITIES as entities} from '../../__fixtures__/syncedData';

describe('toggleSelectedKey', () => {
	it('selects an entity with its required and template attributes', () => {
		expect(
			toggleSelectedKey({entities, key: 'ACCOUNT', selection: {}})
		).toEqual({ACCOUNT: ['Id', 'Name', 'Industry']});
	});

	it('selects the entity and its required attributes along with an attribute', () => {
		expect(
			toggleSelectedKey({entities, key: 'ACCOUNT.Website', selection: {}})
		).toEqual({ACCOUNT: ['Id', 'Name', 'Website']});
	});

	it('deselects only the attribute', () => {
		expect(
			toggleSelectedKey({
				entities,
				key: 'ACCOUNT.Industry',
				selection: {ACCOUNT: ['Id', 'Name', 'Industry']},
			})
		).toEqual({ACCOUNT: ['Id', 'Name']});
	});

	it('deselects the entities that require the deselected entity', () => {
		expect(
			toggleSelectedKey({
				entities,
				key: 'CAMPAIGN',
				selection: {
					ACCOUNT: ['Id'],
					CAMPAIGN: ['Id'],
					CAMPAIGNMEMBER: ['CampaignId'],
				},
			})
		).toEqual({ACCOUNT: ['Id']});
	});
});

describe('filterEntities', () => {
	it('keeps every attribute of an entity whose name matches', () => {
		const [contacts, ...others] = filterEntities({
			entities,
			searchTerm: ' contacts ',
		});

		expect(contacts.fields).toHaveLength(4);
		expect(others).toEqual([]);
	});

	it('keeps only the matching attributes when the entity name does not match', () => {
		const [contacts] = filterEntities({entities, searchTerm: 'phone'});

		expect(contacts.fields.map(({name}) => name)).toEqual(['Phone']);
	});
});
