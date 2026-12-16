import {
	buildCreateLifecyclePayload,
	buildDuplicateLifecycleName,
	buildStageFilter,
	buildStageFilterMetadata,
	buildUpdateLifecyclePayload,
	duplicateStageConfigsFromLifecycle,
	getDuplicateLifecycleSearchName,
	stageConfigsFromLifecycle,
} from 'lifecycle/utils/lifecyclePayload';
import {LIFECYCLE_NAME_MAX_LENGTH} from 'lifecycle/utils/constants';
import {
	createStageCondition,
	IStageCondition,
	IStageConfig,
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';

const buildCondition = (
	condition: Partial<IStageCondition> = {}
): IStageCondition => ({...createStageCondition(), ...condition});

const buildStage = (
	conditions: Partial<IStageCondition>[] = [{}],
	stage: Partial<IStageConfig> = {}
): IStageConfig => ({
	conditions: conditions.map(buildCondition),
	description: 'A stage',
	id: null,
	key: 'stage-key',
	matchLogic: MatchLogic.All,
	maxTimeDays: 90,
	maxTimeEnabled: true,
	name: 'Aware',
	...stage,
});

describe('buildStageFilter', () => {
	it('builds an equality filter for a text field', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'Technology',
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is',
					},
				])
			)
		).toBe("(industry eq 'Technology')");
	});

	it('escapes single quotes in a text value', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: "O'Hara",
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is',
					},
				])
			)
		).toBe("(industry eq 'O''Hara')");
	});

	it('builds a contains filter', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'Tech',
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'contains',
					},
				])
			)
		).toBe("(contains(industry, 'Tech'))");
	});

	it('builds a negated contains filter', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'Tech',
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'does-not-contain',
					},
				])
			)
		).toBe("(not contains(industry, 'Tech'))");
	});

	it('builds an unquoted numeric comparison', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: '1000',
						field: 'annualRevenue',
						fieldDataCategory: 'Number',
						operator: 'gt',
					},
				])
			)
		).toBe('(annualRevenue gt 1000)');
	});

	it('returns an empty filter when a numeric value is missing', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: null,
						field: 'annualRevenue',
						fieldDataCategory: 'Number',
						operator: 'gt',
					},
				])
			)
		).toBe('');
	});

	it('returns an empty filter when a numeric value is not a number', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'abc',
						field: 'annualRevenue',
						fieldDataCategory: 'Number',
						operator: 'gt',
					},
				])
			)
		).toBe('');
	});

	it('builds null checks for value-less operators', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is-unknown',
					},
				])
			)
		).toBe('(industry eq null)');

		expect(
			buildStageFilter(
				buildStage([
					{
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is-known',
					},
				])
			)
		).toBe('(industry ne null)');
	});

	it('builds a quoted boolean filter from the operator', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						field: 'hasActivePipeline',
						fieldDataCategory: 'Boolean',
						operator: 'true',
					},
				])
			)
		).toBe("(hasActivePipeline eq 'true')");
	});

	it('builds a date comparison with a quoted date', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: '2026-03-15',
						field: 'createdDate',
						fieldDataCategory: 'Date',
						operator: 'before',
					},
				])
			)
		).toBe("(createdDate lt '2026-03-15')");
	});

	it('joins several conditions with and when matching on all', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'Technology',
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is',
					},
					{
						conditionValue: '1000',
						field: 'annualRevenue',
						fieldDataCategory: 'Number',
						operator: 'gt',
					},
				])
			)
		).toBe("((industry eq 'Technology') and (annualRevenue gt 1000))");
	});

	it('joins several conditions with or when matching on any', () => {
		expect(
			buildStageFilter(
				buildStage(
					[
						{
							conditionValue: 'Technology',
							field: 'industry',
							fieldDataCategory: 'Text',
							operator: 'is',
						},
						{
							conditionValue: '1000',
							field: 'annualRevenue',
							fieldDataCategory: 'Number',
							operator: 'gt',
						},
					],
					{matchLogic: MatchLogic.Any}
				)
			)
		).toBe("((industry eq 'Technology') or (annualRevenue gt 1000))");
	});

	it('leaves out conditions that are not complete', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'Technology',
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is',
					},
					{field: 'annualRevenue', fieldDataCategory: 'Number'},
				])
			)
		).toBe("(industry eq 'Technology')");
	});

	it('leaves a lone condition unwrapped', () => {
		expect(
			buildStageFilter(
				buildStage([
					{
						conditionValue: 'Technology',
						field: 'industry',
						fieldDataCategory: 'Text',
						operator: 'is',
					},
				])
			)
		).toBe("(industry eq 'Technology')");
	});

	it('returns an empty filter when a stage has no conditions', () => {
		expect(buildStageFilter(buildStage([]))).toBe('');
	});
});

describe('buildStageFilterMetadata', () => {
	it('persists every condition and the match logic', () => {
		const metadata = JSON.parse(
			buildStageFilterMetadata(
				buildStage(
					[
						{
							conditionValue: 'Technology',
							field: 'industry',
							fieldDataCategory: 'Text',
							fieldDataType: 'STRING',
							operator: 'is',
						},
						{
							conditionValue: '1000',
							field: 'annualRevenue',
							fieldDataCategory: 'Number',
							fieldDataType: 'NUMERIC',
							operator: 'gt',
						},
					],
					{matchLogic: MatchLogic.Any}
				)
			)
		);

		expect(metadata.matchLogic).toBe(MatchLogic.Any);
		expect(metadata.conditions).toHaveLength(2);
		expect(metadata.conditions[1]).toEqual({
			conditionValue: '1000',
			field: 'annualRevenue',
			fieldDataCategory: 'Number',
			fieldDataType: 'NUMERIC',
			operator: 'gt',
		});
	});

	it('leaves the client side row key out of the saved metadata', () => {
		const metadata = JSON.parse(
			buildStageFilterMetadata(buildStage([{field: 'industry'}]))
		);

		expect(metadata.conditions[0]).not.toHaveProperty('key');
	});
});

describe('buildCreateLifecyclePayload', () => {
	it('sends the lifecycle description and every stage by name, in list order', () => {
		const payload = buildCreateLifecyclePayload({
			channelId: '123',
			description: 'Lifecycle for qualified accounts',
			groupId: '23',
			name: 'My Lifecycle',
			stageConfigs: [
				buildStage([{}], {name: 'Aware'}),
				buildStage([{}], {name: 'Qualified'}),
				buildStage([{}], {name: 'Pipeline'}),
			],
		});

		expect(payload.channelId).toBe('123');
		expect(payload.description).toBe('Lifecycle for qualified accounts');
		expect(payload.name).toBe('My Lifecycle');
		expect(
			payload.stages.map(({name, position}) => [position, name])
		).toEqual([
			[1, 'Aware'],
			[2, 'Qualified'],
			[3, 'Pipeline'],
		]);
		expect(payload.stages[0].accountLifecycleStageRule).toHaveProperty(
			'filterString'
		);
		expect(payload.stages[0].accountLifecycleStageRule).toHaveProperty(
			'filterMetadata'
		);
	});

	it('names each rule after the lifecycle and the stage', () => {
		const payload = buildCreateLifecyclePayload({
			channelId: '123',
			description: '',
			groupId: '23',
			name: 'My Lifecycle',
			stageConfigs: [buildStage([{}], {name: 'Qualified'})],
		});

		expect(payload.stages[0].accountLifecycleStageRule.name).toBe(
			'My Lifecycle Stage Qualified Criteria'
		);
	});

	it('sends no stage type and no id for new stages', () => {
		const payload = buildCreateLifecyclePayload({
			channelId: '123',
			description: '',
			groupId: '23',
			name: 'My Lifecycle',
			stageConfigs: [buildStage()],
		});

		expect(payload.stages[0]).not.toHaveProperty('stageType');
		expect(payload.stages[0]).not.toHaveProperty('id');
	});

	it('sends a null maxDuration when the stage limit is disabled', () => {
		const payload = buildCreateLifecyclePayload({
			channelId: '123',
			description: '',
			groupId: '23',
			name: 'My Lifecycle',
			stageConfigs: [buildStage([{}], {maxTimeEnabled: false})],
		});

		expect(payload.stages[0].maxDuration).toBeNull();
	});

	it('sends the segment only when one is given', () => {
		const payload = buildCreateLifecyclePayload({
			channelId: '123',
			description: '',
			groupId: '23',
			name: 'My Lifecycle',
			stageConfigs: [buildStage()],
		});

		expect(payload).not.toHaveProperty('segmentId');

		expect(
			buildCreateLifecyclePayload({
				channelId: '123',
				description: '',
				groupId: '23',
				name: 'My Lifecycle',
				segmentId: '456',
				stageConfigs: [buildStage()],
			}).segmentId
		).toBe('456');
	});

	it('sends the overview metric entries only when they are given', () => {
		const payload = buildCreateLifecyclePayload({
			channelId: '123',
			description: '',
			groupId: '23',
			name: 'My Lifecycle',
			stageConfigs: [buildStage()],
		});

		expect(payload).not.toHaveProperty('accountLifecycleMetrics');

		expect(
			buildCreateLifecyclePayload({
				accountLifecycleMetrics: [{id: '1'}, {id: '2'}, {id: '7'}],
				channelId: '123',
				description: '',
				groupId: '23',
				name: 'My Lifecycle',
				stageConfigs: [buildStage()],
			}).accountLifecycleMetrics
		).toEqual([{id: '1'}, {id: '2'}, {id: '7'}]);
	});
});

describe('buildUpdateLifecyclePayload', () => {
	it('includes the stage id when present and omits it otherwise', () => {
		const payload = buildUpdateLifecyclePayload({
			description: 'Saved description',
			groupId: '23',
			lifecycleId: '9',
			name: 'My Lifecycle',
			stageConfigs: [
				buildStage([{}], {id: 'stage-1'}),
				buildStage([{}], {id: null}),
			],
		});

		expect(payload.description).toBe('Saved description');
		expect(payload.groupId).toBe('23');
		expect(payload.lifecycleId).toBe('9');
		expect(payload.stages[0].id).toBe('stage-1');
		expect(payload.stages[1]).not.toHaveProperty('id');
	});

	it('numbers the stages 1 to N from their list order', () => {
		const payload = buildUpdateLifecyclePayload({
			description: '',
			groupId: '23',
			lifecycleId: '9',
			name: 'My Lifecycle',
			stageConfigs: [
				buildStage([{}], {id: 'stage-3', name: 'Pipeline'}),
				buildStage([{}], {id: 'stage-1', name: 'Aware'}),
			],
		});

		expect(payload.stages.map(({id, position}) => [position, id])).toEqual([
			[1, 'stage-3'],
			[2, 'stage-1'],
		]);
		expect(payload.stages[0]).not.toHaveProperty('stageType');
	});
});

describe('stageConfigsFromLifecycle', () => {
	it('rebuilds every stage config from the saved rule metadata', () => {
		const configs = stageConfigsFromLifecycle([
			{
				accountLifecycleStageRule: {
					filterMetadata: JSON.stringify({
						conditions: [
							{
								conditionValue: '1000',
								field: 'account.annualRevenue',
								fieldDataCategory: 'Number',
								fieldDataType: 'NUMERIC',
								operator: 'gt',
							},
							{
								conditionValue: 'Technology',
								field: 'account.industry',
								fieldDataCategory: 'Text',
								fieldDataType: 'STRING',
								operator: 'is',
							},
						],
						matchLogic: MatchLogic.Any,
					}),
					filterString:
						"(account.annualRevenue gt 1000) or (account.industry eq 'Technology')",
				},
				description: 'Saved description',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: 30,
				name: 'Aware',
				position: 1,
			},
		]);

		expect(configs).toHaveLength(1);

		const [aware] = configs;

		expect(aware.id).toBe('stage-1');
		expect(aware.name).toBe('Aware');
		expect(aware.description).toBe('Saved description');
		expect(aware.matchLogic).toBe(MatchLogic.Any);
		expect(aware.conditions).toHaveLength(2);
		expect(aware.conditions[0].field).toBe('account.annualRevenue');
		expect(aware.conditions[0].operator).toBe('gt');
		expect(aware.conditions[0].conditionValue).toBe('1000');
		expect(aware.conditions[1].field).toBe('account.industry');
		expect(aware.maxTimeDays).toBe(30);
		expect(aware.maxTimeEnabled).toBe(true);
	});

	it('reads a trigger saved before a stage could hold several conditions', () => {
		const [aware] = stageConfigsFromLifecycle([
			{
				accountLifecycleStageRule: {
					filterMetadata: JSON.stringify({
						conditionValue: '1000',
						field: 'account.annualRevenue',
						fieldDataCategory: 'Number',
						fieldDataType: 'NUMERIC',
						operator: 'gt',
					}),
					filterString: '(account.annualRevenue gt 1000)',
				},
				description: 'Saved description',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: 30,
				name: 'Aware',
				position: 1,
			},
		]);

		expect(aware.matchLogic).toBe(MatchLogic.All);
		expect(aware.conditions).toHaveLength(1);
		expect(aware.conditions[0].field).toBe('account.annualRevenue');
		expect(aware.conditions[0].operator).toBe('gt');
		expect(aware.conditions[0].conditionValue).toBe('1000');
	});

	it('gives every rebuilt condition its own row key', () => {
		const [aware] = stageConfigsFromLifecycle([
			{
				accountLifecycleStageRule: {
					filterMetadata: JSON.stringify({
						conditions: [{field: 'a'}, {field: 'b'}],
						matchLogic: MatchLogic.All,
					}),
					filterString: '',
				},
				description: 'Saved description',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: 30,
				name: 'Aware',
				position: 1,
			},
		]);

		expect(aware.conditions[0].key).not.toBe(aware.conditions[1].key);
	});

	it('orders the stages by display order', () => {
		const configs = stageConfigsFromLifecycle([
			{
				description: 'Third',
				externalReferenceCode: 'erc-stage-3',
				id: 'stage-3',
				maxDuration: null,
				name: 'Pipeline',
				position: 3,
			},
			{
				description: 'First',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: null,
				name: 'Aware',
				position: 1,
			},
			{
				description: 'Second',
				externalReferenceCode: 'erc-stage-2',
				id: 'stage-2',
				maxDuration: null,
				name: 'Qualified',
				position: 2,
			},
		]);

		expect(configs.map(({name}) => name)).toEqual([
			'Aware',
			'Qualified',
			'Pipeline',
		]);
	});

	it('gives every stage its own client key', () => {
		const configs = stageConfigsFromLifecycle([
			{
				description: 'First',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: null,
				name: 'Aware',
				position: 1,
			},
			{
				description: 'Second',
				externalReferenceCode: 'erc-stage-2',
				id: 'stage-2',
				maxDuration: null,
				name: 'Qualified',
				position: 2,
			},
		]);

		expect(configs[0].key).not.toBe(configs[1].key);
	});

	it('starts with no stages when the lifecycle has none', () => {
		expect(stageConfigsFromLifecycle([])).toEqual([]);
	});

	it('disables the stage limit when maxDuration is null', () => {
		const [aware] = stageConfigsFromLifecycle([
			{
				description: 'Saved',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: null,
				name: 'Aware',
				position: 1,
			},
		]);

		expect(aware.maxTimeEnabled).toBe(false);
	});
});

describe('buildDuplicateLifecycleName', () => {
	it('adds (1) to the original name', () => {
		expect(buildDuplicateLifecycleName('Growth Hub')).toBe(
			'Growth Hub (1)'
		);
	});

	it('shortens a long original name to keep the copy within the limit', () => {
		const name = buildDuplicateLifecycleName(
			'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH)
		);

		expect(name).toHaveLength(LIFECYCLE_NAME_MAX_LENGTH);
		expect(name.endsWith(' (1)')).toBe(true);
	});

	it('uses the next number that no existing lifecycle has', () => {
		expect(
			buildDuplicateLifecycleName('Growth Hub', [
				'Growth Hub',
				'growth hub (1)',
				'Growth Hub (2)',
				'Growth Hub (4)',
			])
		).toBe('Growth Hub (3)');
	});

	it('replaces the number of a copy instead of adding another one', () => {
		expect(
			buildDuplicateLifecycleName('Growth Hub (1)', [
				'Growth Hub',
				'Growth Hub (1)',
			])
		).toBe('Growth Hub (2)');
	});

	it('shortens a long original name further for a longer number', () => {
		const existingNames = Array.from(
			{length: 9},
			(_, index) =>
				`${'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 4)} (${index + 1})`
		);

		expect(
			buildDuplicateLifecycleName(
				'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH),
				existingNames
			)
		).toBe(`${'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 5)} (10)`);
	});

	it('never cuts a character in half when it shortens the name', () => {
		const name = buildDuplicateLifecycleName(
			`${'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 5)}\u{1F600}b`
		);

		expect(name).toBe(`${'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 5)} (1)`);
	});

	it('keeps a whole emoji that fits within the limit', () => {
		expect(
			buildDuplicateLifecycleName(
				`${'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 6)}\u{1F600}b`
			)
		).toBe(`${'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 6)}\u{1F600} (1)`);
	});
});

describe('getDuplicateLifecycleSearchName', () => {
	it('searches by the original name without its copy number', () => {
		expect(getDuplicateLifecycleSearchName('Growth Hub (2)')).toBe(
			'Growth Hub'
		);
	});

	it('searches by a prefix that every numbered copy keeps', () => {
		expect(
			getDuplicateLifecycleSearchName(
				'a'.repeat(LIFECYCLE_NAME_MAX_LENGTH)
			)
		).toBe('a'.repeat(LIFECYCLE_NAME_MAX_LENGTH - 6));
	});
});

describe('duplicateStageConfigsFromLifecycle', () => {
	it('copies every stage in display order without its id', () => {
		const configs = duplicateStageConfigsFromLifecycle([
			{
				accountLifecycleStageRule: {
					filterMetadata: JSON.stringify({
						conditionValue: '1000',
						field: 'account.annualRevenue',
						fieldDataCategory: 'Number',
						fieldDataType: 'NUMERIC',
						operator: 'gt',
					}),
					filterString: '(account.annualRevenue gt 1000)',
				},
				description: 'Second',
				externalReferenceCode: 'erc-stage-2',
				id: 'stage-2',
				maxDuration: 30,
				name: 'Qualified',
				position: 2,
			},
			{
				description: 'First',
				externalReferenceCode: 'erc-stage-1',
				id: 'stage-1',
				maxDuration: null,
				name: 'Aware',
				position: 1,
			},
		]);

		expect(
			configs.map(
				({description, id, maxTimeDays, maxTimeEnabled, name}) => ({
					description,
					id,
					maxTimeDays,
					maxTimeEnabled,
					name,
				})
			)
		).toEqual([
			{
				description: 'First',
				id: null,
				maxTimeDays: 90,
				maxTimeEnabled: false,
				name: 'Aware',
			},
			{
				description: 'Second',
				id: null,
				maxTimeDays: 30,
				maxTimeEnabled: true,
				name: 'Qualified',
			},
		]);
		expect(configs[1].conditions[0]).toEqual(
			expect.objectContaining({
				conditionValue: '1000',
				field: 'account.annualRevenue',
				operator: 'gt',
			})
		);
	});
});
