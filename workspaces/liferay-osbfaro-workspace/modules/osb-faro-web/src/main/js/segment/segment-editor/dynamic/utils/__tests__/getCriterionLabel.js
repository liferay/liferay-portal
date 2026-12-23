import {
	CustomFunctionOperators,
	FunctionalOperators,
	PropertyTypes,
	RelationalOperators,
	SUPPORTED_OPERATORS_MAP,
	TimeSpans,
} from '../constants';
import {getCriterionLabel} from '../getCriterionLabel';
import {List, Map} from 'immutable';
import {CustomValue, Property} from 'shared/util/records';
import {SegmentCategories, SegmentTypes} from 'shared/util/constants';

const {EQ, GE, GT, NE} = RelationalOperators;

const makeActivityValue = (items, {operator = GE, value = 1} = {}) =>
	new CustomValue({
		criterionGroup: Map({items: List(items.map((item) => Map(item)))}),
		operator,
		value,
	});

const LAST_24_HOURS = {
	operatorName: GT,
	propertyName: 'day',
	value: TimeSpans.Last24Hours,
};

const getOperatorLabel = (type, key) =>
	SUPPORTED_OPERATORS_MAP[type].find((operator) => operator.key === key)
		.label;

const makeProperty = (props) =>
	new Property({
		entityName: 'Individual',
		label: 'Country',
		name: 'country',
		propertyKey: 'individual',
		type: PropertyTypes.Text,
		...props,
	});

describe('getCriterionLabel', () => {
	it('should join the entity, the attribute, the operator and the value', () => {
		expect(
			getCriterionLabel(
				{operatorName: EQ, propertyName: 'country', value: 'Brazil'},
				makeProperty()
			)
		).toBe(
			`Individual Country ${getOperatorLabel(
				PropertyTypes.Text,
				EQ
			)} "Brazil"`
		);
	});

	it.each`
		meaning         | operatorName
		${'is unknown'} | ${EQ}
		${'is known'}   | ${NE}
	`(
		'should leave the value out when the operator is "$meaning"',
		({operatorName}) => {
			const label = getCriterionLabel(
				{operatorName, propertyName: 'country', value: null},
				makeProperty()
			);

			expect(label).toContain('Individual Country');
			expect(label).not.toContain('null');
			expect(label).not.toContain('"');
		}
	);

	it.each`
		case                      | type                     | name        | propertyLabel | operatorName | value     | expectedValue
		${'a number as is'}       | ${PropertyTypes.Number}  | ${'age'}    | ${'Age'}      | ${GT}        | ${18}     | ${'18'}
		${'a boolean uppercased'} | ${PropertyTypes.Boolean} | ${'active'} | ${'Active'}   | ${EQ}        | ${'true'} | ${'TRUE'}
	`(
		'should append $case',
		({expectedValue, name, operatorName, propertyLabel, type, value}) => {
			expect(
				getCriterionLabel(
					{operatorName, propertyName: name, value},
					makeProperty({label: propertyLabel, name, type})
				)
			).toBe(
				`Individual ${propertyLabel} ${getOperatorLabel(
					type,
					operatorName
				)} ${expectedValue}`
			);
		}
	);

	it.each`
		type                  | name         | propertyLabel
		${PropertyTypes.Text} | ${'country'} | ${'Country'}
		${PropertyTypes.Date} | ${'birth'}   | ${'Birth'}
	`(
		'should leave the value out of a new $type row that has none yet',
		({name, propertyLabel, type}) => {
			expect(
				getCriterionLabel(
					{operatorName: EQ, propertyName: name, value: ''},
					makeProperty({label: propertyLabel, name, type})
				)
			).toBe(`Individual ${propertyLabel} ${getOperatorLabel(type, EQ)}`);
		}
	);

	it('should stop at the operator for a select text property, whose value is an id', () => {
		expect(
			getCriterionLabel(
				{operatorName: EQ, propertyName: 'accountId', value: '12345'},
				makeProperty({
					label: 'Account',
					name: 'accountId',
					type: PropertyTypes.SelectText,
				})
			)
		).not.toContain('12345');
	});

	it('should stop at the operator when the value is not a plain value', () => {
		expect(
			getCriterionLabel(
				{
					operatorName: EQ,
					propertyName: 'country',
					value: {nested: 'group'},
				},
				makeProperty()
			)
		).toBe(
			`Individual Country ${getOperatorLabel(PropertyTypes.Text, EQ)}`
		);
	});

	describe('behavior', () => {
		const behaviorProperty = makeProperty({
			label: 'View',
			name: 'blogViewed',
			type: PropertyTypes.Behavior,
		});

		const referencedEntities = Map({
			assets: Map({
				'Blog#blogViewed#123': Map({
					name: '16 Awesome Web Portal Examples',
				}),
			}),
		});

		const makeBehavior = (items, valueOptions) => ({
			operatorName: CustomFunctionOperators.ActivitiesFilterByCount,
			propertyName: 'blogViewed',
			value: makeActivityValue(items, valueOptions),
		});

		const BLOG_123 = {
			operatorName: EQ,
			propertyName: 'activityKey',
			value: 'Blog#blogViewed#123',
		};

		it('should read the whole sentence the row shows', () => {
			expect(
				getCriterionLabel(
					makeBehavior([BLOG_123, LAST_24_HOURS]),
					behaviorProperty,
					{referencedEntities, segmentType: SegmentTypes.Batch}
				)
			).toBe(
				'Individual has triggered View on Asset Type Blogs 16 Awesome Web Portal Examples at least 1 time(s) since Last 24 hours'
			);
		});

		it('should read a page behavior with no specific page', () => {
			expect(
				getCriterionLabel(
					makeBehavior(
						[
							{
								operatorName: EQ,
								propertyName: 'applicationId',
								value: 'Page',
							},
						],
						{operator: RelationalOperators.LE, value: 3}
					),
					makeProperty({
						label: 'Viewed Page',
						name: 'pageViewed',
						type: PropertyTypes.Behavior,
					}),
					{segmentType: SegmentTypes.Batch}
				)
			).toBe(
				'Individual has triggered Viewed Page on Page at most 3 time(s) ever'
			);
		});

		it('should fall back to the asset id when its name is not loaded', () => {
			expect(
				getCriterionLabel(makeBehavior([BLOG_123]), behaviorProperty, {
					segmentType: SegmentTypes.Batch,
				})
			).toContain('on Asset Type Blogs 123 at least');
		});

		it('should leave the target out while no type is chosen', () => {
			expect(getCriterionLabel(makeBehavior([]), behaviorProperty)).toBe(
				'Individual has triggered View'
			);
		});

		it('should leave the target out when several types are stored', () => {
			expect(
				getCriterionLabel(
					makeBehavior([
						{
							operatorName: 'in',
							propertyName: 'applicationId',
							value: List(['Document', 'ObjectEntry']),
						},
					]),
					behaviorProperty
				)
			).toBe('Individual has triggered View');
		});

		it('should read the account wording for an account segment', () => {
			expect(
				getCriterionLabel(makeBehavior([]), behaviorProperty, {
					segmentCategory: SegmentCategories.Account,
				})
			).toBe(
				`Account has ${Liferay.Language.get(
					'at-least-one-individual-who-triggered'
				)} View`
			);
		});

		it('should leave the occurrence and the date out of a real time segment', () => {
			expect(
				getCriterionLabel(
					makeBehavior([BLOG_123, LAST_24_HOURS]),
					behaviorProperty,
					{referencedEntities, segmentType: SegmentTypes.RealTime}
				)
			).toBe(
				'Individual has triggered View on Asset Type Blogs 16 Awesome Web Portal Examples'
			);
		});

		it('should leave a date range out until both dates are chosen', () => {
			const label = getCriterionLabel(
				makeBehavior([
					BLOG_123,
					{
						operatorName: FunctionalOperators.Between,
						propertyName: 'day',
						value: {end: '', start: ''},
					},
				]),
				behaviorProperty,
				{referencedEntities, segmentType: SegmentTypes.Batch}
			);

			expect(label).not.toContain('Invalid date');
			expect(label).toMatch(/at least 1 time\(s\) between$/);
		});
	});

	describe('event', () => {
		const eventProperty = makeProperty({
			entityName: 'Event',
			label: 'Download',
			name: 'download',
			type: PropertyTypes.Event,
		});

		const makeEvent = (items, valueOptions) => ({
			operatorName: CustomFunctionOperators.EventsFilterByCount,
			propertyName: 'download',
			value: makeActivityValue(items, valueOptions),
		});

		const EVENT_ITEMS = [
			{propertyName: 'eventId', value: 'download'},
			{propertyName: 'placeholder'},
			LAST_24_HOURS,
		];

		it('should read the whole sentence, starting with the segment subject', () => {
			expect(
				getCriterionLabel(
					makeEvent(EVENT_ITEMS, {value: 2}),
					eventProperty,
					{segmentType: SegmentTypes.Batch}
				)
			).toBe(
				'Individual has triggered Download at least 2 time(s) since Last 24 hours'
			);
		});

		it('should start with Account in an account segment', () => {
			expect(
				getCriterionLabel(makeEvent(EVENT_ITEMS), eventProperty, {
					segmentCategory: SegmentCategories.Account,
				})
			).toMatch(/^Account has /);
		});

		it('should read the event attribute filter', () => {
			const attributeId = '66696c654e616d65';

			expect(
				getCriterionLabel(
					makeEvent([
						...EVENT_ITEMS,
						{
							operatorName: FunctionalOperators.Contains,
							propertyName: `attribute/${attributeId}`,
							value: 'report',
						},
					]),
					eventProperty,
					{
						referencedEntities: Map({
							attributes: Map({
								[attributeId]: Map({
									dataType: 'STRING',
									displayName: 'fileName',
								}),
							}),
						}),
						segmentType: SegmentTypes.Batch,
					}
				)
			).toMatch(
				/since Last 24 hours where event attribute fileName .+ "report"$/
			);
		});

		it('should read a hidden custom event the way the row shows it', () => {
			expect(
				getCriterionLabel(
					makeEvent(EVENT_ITEMS),
					makeProperty({
						...eventProperty.toJS(),
						options: [{label: 'hidden', value: true}],
					}),
					{segmentType: SegmentTypes.Batch}
				)
			).toBe(Liferay.Language.get('custom-event-no-longer-exists'));
		});
	});

	describe('Marketo activity', () => {
		const individualActivityProperty = makeProperty({
			entityName: 'Marketo Activity',
			label: 'Open Email',
			name: 'emailOpened',
			propertyKey: 'individual-activity',
			type: PropertyTypes.IndividualActivity,
		});

		const makeIndividualActivity = (items, valueOptions) => ({
			operatorName:
				CustomFunctionOperators.IndividualActivitiesFilterByCount,
			propertyName: 'emailOpened',
			value: makeActivityValue(items, valueOptions),
		});

		it('should read the whole sentence, reading the time window by its property name', () => {
			expect(
				getCriterionLabel(
					makeIndividualActivity(
						[
							LAST_24_HOURS,
							{
								operatorName: EQ,
								propertyName: 'activityType',
								value: 'emailOpened',
							},
						],
						{value: 2}
					),
					individualActivityProperty,
					{segmentType: SegmentTypes.Batch}
				)
			).toBe(
				'Individual has performed Open Email at least 2 time(s) since Last 24 hours'
			);
		});

		it('should read the account wording for an account segment', () => {
			expect(
				getCriterionLabel(
					makeIndividualActivity([
						{
							operatorName: EQ,
							propertyName: 'activityType',
							value: 'emailOpened',
						},
					]),
					individualActivityProperty,
					{segmentCategory: SegmentCategories.Account}
				)
			).toBe(
				'Account has at least one individual who performed Open Email'
			);
		});

		it('should read the activity attribute filter', () => {
			const attributeId = '7072696d61727941747472696275746556616c7565';

			expect(
				getCriterionLabel(
					makeIndividualActivity([
						{
							operatorName: EQ,
							propertyName: 'activityType',
							value: 'emailOpened',
						},
						{
							operatorName: EQ,
							propertyName: `attribute/${attributeId}`,
							value: 'Welcome',
						},
						LAST_24_HOURS,
					]),
					individualActivityProperty,
					{
						referencedEntities: Map({
							attributes: Map({
								[attributeId]: Map({
									dataType: 'STRING',
									displayName: 'Mailing ID',
								}),
							}),
						}),
						segmentType: SegmentTypes.Batch,
					}
				)
			).toMatch(
				/since Last 24 hours where activity attribute Mailing ID is "Welcome"$/
			);
		});
	});

	describe('account and organization attribute', () => {
		const makeNestedCriterion = (
			operatorName,
			{nestedOperatorName = EQ, propertyName = 'country', value}
		) => ({
			operatorName,
			propertyName,
			value: new CustomValue({
				criterionGroup: Map({
					items: List([
						Map({
							operatorName: nestedOperatorName,
							propertyName,
							value,
						}),
					]),
				}),
			}),
		});

		const makeAccountProperty = (props) =>
			makeProperty({
				entityName: 'Account',
				propertyKey: 'account',
				type: PropertyTypes.AccountText,
				...props,
			});

		const makeOrganizationProperty = (props) =>
			makeProperty({
				entityName: 'Organization',
				label: 'Name',
				name: 'name',
				propertyKey: 'organization',
				type: PropertyTypes.OrganizationText,
				...props,
			});

		it('should read the operator and the value of an account attribute', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.AccountsFilter,
						{
							value: 'Brazil',
						}
					),
					makeAccountProperty()
				)
			).toBe(
				`Account Country ${getOperatorLabel(
					PropertyTypes.Text,
					EQ
				)} "Brazil"`
			);
		});

		it('should read whether an account is starred', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.AccountsFilter,
						{
							propertyName: 'starred',
							value: 'true',
						}
					),
					makeAccountProperty({
						label: 'Starred',
						name: 'starred',
						type: PropertyTypes.AccountBoolean,
					})
				)
			).toBe(
				`Account Starred ${getOperatorLabel(
					PropertyTypes.Boolean,
					EQ
				)} true`
			);
		});

		it('should read an account number as is', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.AccountsFilter,
						{
							nestedOperatorName: GT,
							propertyName: 'employees',
							value: 50,
						}
					),
					makeAccountProperty({
						label: 'Employees',
						name: 'employees',
						type: PropertyTypes.AccountNumber,
					})
				)
			).toBe(
				`Account Employees ${getOperatorLabel(
					PropertyTypes.Number,
					GT
				)} 50`
			);
		});

		it('should leave the value out of an account attribute that is unknown', () => {
			const label = getCriterionLabel(
				makeNestedCriterion(CustomFunctionOperators.AccountsFilter, {
					value: null,
				}),
				makeAccountProperty()
			);

			expect(label).toContain('Account Country');
			expect(label).not.toContain('null');
		});

		it('should stop at the operator of an account lifecycle stage', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.AccountsFilter,
						{
							propertyName: 'lifecycleStage',
							value: 'stage-erc',
						}
					),
					makeAccountProperty({
						label: 'Lifecycle Stage',
						name: 'lifecycleStage',
						type: PropertyTypes.AccountSelectText,
					})
				)
			).toBe(
				`Account Lifecycle Stage ${getOperatorLabel(
					PropertyTypes.AccountSelectText,
					CustomFunctionOperators.AccountsFilter
				)}`
			);
		});

		it('should read the operator and the value of an organization attribute', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.OrganizationsFilter,
						{propertyName: 'name', value: 'Sales'}
					),
					makeOrganizationProperty()
				)
			).toBe(
				`Organization Name ${getOperatorLabel(
					PropertyTypes.Text,
					EQ
				)} "Sales"`
			);
		});

		it('should read an organization by its name, without repeating its label', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.OrganizationsFilter,
						{propertyName: 'id', value: '123'}
					),
					makeOrganizationProperty({
						label: 'Organization',
						name: 'id',
						type: PropertyTypes.OrganizationSelectText,
					}),
					{
						referencedEntities: Map({
							organizations: Map({
								123: Map({name: 'Acme'}),
							}),
						}),
					}
				)
			).toBe(
				`Organization ${getOperatorLabel(
					PropertyTypes.OrganizationSelectText,
					CustomFunctionOperators.OrganizationsFilter
				)} 'Acme'`
			);
		});

		it('should stop at the operator while the organization is not loaded', () => {
			expect(
				getCriterionLabel(
					makeNestedCriterion(
						CustomFunctionOperators.OrganizationsFilter,
						{propertyName: 'parentId', value: '123'}
					),
					makeOrganizationProperty({
						label: 'Parent Organization',
						name: 'parentId',
						type: PropertyTypes.OrganizationSelectText,
					})
				)
			).toBe(
				`Organization Parent Organization ${getOperatorLabel(
					PropertyTypes.OrganizationSelectText,
					CustomFunctionOperators.OrganizationsFilter
				)}`
			);
		});
	});

	it('should fall back to the property name when the property does not exist', () => {
		expect(
			getCriterionLabel(
				{
					operatorName: EQ,
					propertyName: 'removedAttribute',
					value: 'x',
				},
				undefined
			)
		).toBe('removedAttribute');
	});

	it('should return an empty label when there is neither a property nor a property name', () => {
		expect(getCriterionLabel({operatorName: EQ, value: 'x'})).toBe('');
	});
});
