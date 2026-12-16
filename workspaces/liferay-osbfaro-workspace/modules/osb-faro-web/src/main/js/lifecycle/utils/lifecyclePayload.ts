import {
	createStageCondition,
	createStageKey,
	ICriteria,
	IStageCondition,
	IStageConfig,
	MatchLogic,
} from 'lifecycle/utils/stageConfiguration';
import {
	LIFECYCLE_NAME_MAX_LENGTH,
	LIFECYCLE_STAGE_DEFAULT_MAX_DAYS,
} from 'lifecycle/utils/constants';
import {ILifecycleStage} from 'shared/api/lifecycle';
import {IOverviewMetricEntry} from 'shared/api/overview-metrics';
import {normalizeName} from 'lifecycle/utils/lifecycleValidation';
import {OverviewMetricSlots} from 'lifecycle/utils/types';
import {
	Operator,
	OperatorType,
	resolveOperatorType,
} from 'lifecycle/utils/lifecycleOperators';
import {sortBy} from 'lodash';

export interface IStageRulePayload {
	filterMetadata: string;
	filterString: string;
	name: string;
}

export interface IStagePayload {
	accountLifecycleStageRule: IStageRulePayload;
	description: string;
	id?: string;
	maxDuration: number | null;
	name: string;
	position: number;
}

export interface ICreateLifecyclePayload {
	accountLifecycleMetrics?: OverviewMetricSlots<IOverviewMetricEntry>;
	channelId: string;
	description: string;
	groupId: string;
	name: string;
	segmentId?: string;
	stages: IStagePayload[];
}

export interface IUpdateLifecyclePayload {
	description: string;
	groupId: string;
	lifecycleId: string;
	name: string;
	stages: IStagePayload[];
}

const quote = (value: string) => `'${value.replace(/'/g, "''")}'`;

type ValueExpressionBuilder = (field: string, literal: string) => string;

const VALUE_EXPRESSION_BY_OPERATOR: Partial<
	Record<Operator, ValueExpressionBuilder>
> = {
	[Operator.After]: (field, literal) => `${field} gt ${literal}`,
	[Operator.Before]: (field, literal) => `${field} lt ${literal}`,
	[Operator.Contains]: (field, literal) => `contains(${field}, ${literal})`,
	[Operator.DoesNotContain]: (field, literal) =>
		`not contains(${field}, ${literal})`,
	[Operator.Equals]: (field, literal) => `${field} eq ${literal}`,
	[Operator.GreaterThan]: (field, literal) => `${field} gt ${literal}`,
	[Operator.Is]: (field, literal) => `${field} eq ${literal}`,
	[Operator.IsNot]: (field, literal) => `${field} ne ${literal}`,
	[Operator.LessThan]: (field, literal) => `${field} lt ${literal}`,
	[Operator.NotEquals]: (field, literal) => `${field} ne ${literal}`,
	[Operator.On]: (field, literal) => `${field} eq ${literal}`,
};

const buildExpression = (condition: IStageCondition): string => {
	const {conditionValue, field, fieldDataCategory, fieldDataType, operator} =
		condition;

	if (operator === Operator.IsKnown) {
		return `${field} ne null`;
	}

	if (operator === Operator.IsUnknown) {
		return `${field} eq null`;
	}

	if (operator === Operator.True || operator === Operator.False) {
		return `${field} eq '${operator}'`;
	}

	const buildValueExpression =
		VALUE_EXPRESSION_BY_OPERATOR[operator as Operator];

	if (!buildValueExpression) {
		return '';
	}

	const type = resolveOperatorType(fieldDataCategory, fieldDataType);

	const raw = conditionValue ?? '';

	const isNumeric =
		type === OperatorType.Number || type === OperatorType.Duration;

	if (isNumeric && (raw.trim() === '' || !Number.isFinite(Number(raw)))) {
		return '';
	}

	return buildValueExpression(field!, isNumeric ? raw.trim() : quote(raw));
};

const buildConditionFilter = (condition: IStageCondition): string => {
	if (!condition.field || !condition.operator) {
		return '';
	}

	const expression = buildExpression(condition);

	return expression ? `(${expression})` : '';
};

export const buildStageFilter = (stage: ICriteria): string => {
	const expressions = stage.conditions
		.map(buildConditionFilter)
		.filter(Boolean);

	if (expressions.length < 2) {
		return expressions[0] ?? '';
	}

	const separator = stage.matchLogic === MatchLogic.Any ? ' or ' : ' and ';

	return `(${expressions.join(separator)})`;
};

export const buildStageFilterMetadata = (stage: ICriteria): string =>
	JSON.stringify({
		conditions: stage.conditions.map((condition) => ({
			conditionValue: condition.conditionValue,
			field: condition.field,
			fieldDataCategory: condition.fieldDataCategory,
			fieldDataType: condition.fieldDataType,
			operator: condition.operator,
		})),
		matchLogic: stage.matchLogic,
	});

export const buildStageRuleName = (lifecycleName: string, stageName: string) =>
	`${lifecycleName} Stage ${stageName} Criteria`;

const buildStagePayload = (
	stage: IStageConfig,
	index: number,
	lifecycleName: string
): IStagePayload => ({
	accountLifecycleStageRule: {
		filterMetadata: buildStageFilterMetadata(stage),
		filterString: buildStageFilter(stage),
		name: buildStageRuleName(lifecycleName, stage.name),
	},
	description: stage.description,
	...(stage.id ? {id: stage.id} : {}),
	maxDuration: stage.maxTimeEnabled ? stage.maxTimeDays : null,
	name: stage.name,
	position: index + 1,
});

const buildStagePayloads = (stageConfigs: IStageConfig[], name: string) =>
	stageConfigs.map((stage, index) => buildStagePayload(stage, index, name));

export const buildCreateLifecyclePayload = ({
	accountLifecycleMetrics,
	channelId,
	description,
	groupId,
	name,
	segmentId,
	stageConfigs,
}: {
	accountLifecycleMetrics?: OverviewMetricSlots<IOverviewMetricEntry>;
	channelId: string;
	description: string;
	groupId: string;
	name: string;
	segmentId?: string;
	stageConfigs: IStageConfig[];
}): ICreateLifecyclePayload => ({
	...(accountLifecycleMetrics && {accountLifecycleMetrics}),
	channelId,
	description,
	groupId,
	name,
	...(segmentId && {segmentId}),
	stages: buildStagePayloads(stageConfigs, name),
});

export const buildUpdateLifecyclePayload = ({
	description,
	groupId,
	lifecycleId,
	name,
	stageConfigs,
}: {
	description: string;
	groupId: string;
	lifecycleId: string;
	name: string;
	stageConfigs: IStageConfig[];
}): IUpdateLifecyclePayload => ({
	description,
	groupId,
	lifecycleId,
	name,
	stages: buildStagePayloads(stageConfigs, name),
});

interface IStageConditionMetadata {
	conditionValue?: string | null;
	field?: string | null;
	fieldDataCategory?: string | null;
	fieldDataType?: string | null;
	operator?: string | null;
}

interface IStageFilterMetadata extends IStageConditionMetadata {
	conditions?: IStageConditionMetadata[];
	matchLogic?: string | null;
}

const parseFilterMetadata = (
	filterMetadata?: string | null
): IStageFilterMetadata => {
	if (!filterMetadata) {
		return {};
	}

	try {
		return JSON.parse(filterMetadata) as IStageFilterMetadata;
	}
	catch {
		return {};
	}
};

const toStageCondition = (
	metadata: IStageConditionMetadata
): IStageCondition => ({
	...createStageCondition(),
	conditionValue: metadata.conditionValue ?? null,
	field: metadata.field ?? null,
	fieldDataCategory: metadata.fieldDataCategory ?? null,
	fieldDataType: metadata.fieldDataType ?? null,
	operator: metadata.operator ?? null,
});

const conditionsFromMetadata = (
	metadata: IStageFilterMetadata
): IStageCondition[] => {
	if (metadata.conditions?.length) {
		return metadata.conditions.map(toStageCondition);
	}

	return [toStageCondition(metadata)];
};

const matchLogicFromMetadata = (metadata: IStageFilterMetadata): MatchLogic =>
	metadata.matchLogic === MatchLogic.Any ? MatchLogic.Any : MatchLogic.All;

export const criteriaFromRule = (
	rule?: {filterMetadata?: string | null} | null
): ICriteria => {
	const metadata = parseFilterMetadata(rule?.filterMetadata);

	return {
		conditions: conditionsFromMetadata(metadata),
		matchLogic: matchLogicFromMetadata(metadata),
	};
};

export const stageRuleFromStage = (stage: ILifecycleStage): ICriteria =>
	criteriaFromRule(stage.accountLifecycleStageRule);

const stageConfigFromStage = (stage: ILifecycleStage): IStageConfig => ({
	...stageRuleFromStage(stage),
	description: stage.description ?? '',
	id: stage.id,
	key: createStageKey(),
	maxTimeDays: stage.maxDuration ?? LIFECYCLE_STAGE_DEFAULT_MAX_DAYS,
	maxTimeEnabled: stage.maxDuration != null,
	name: stage.name ?? '',
});

export const stageConfigsFromLifecycle = (
	stages: ILifecycleStage[] = []
): IStageConfig[] => sortBy(stages, 'position').map(stageConfigFromStage);

const DUPLICATE_NAME_NUMBER_REGEX = /\s*\((\d+)\)$/;

const truncateName = (name: string, maxLength: number) => {
	let truncatedName = '';

	for (const character of Array.from(name)) {
		if (truncatedName.length + character.length > maxLength) {
			break;
		}

		truncatedName += character;
	}

	return truncatedName;
};

const getDuplicateLifecycleBaseName = (name: string) =>
	name.replace(DUPLICATE_NAME_NUMBER_REGEX, '').trim();

const DUPLICATE_NAME_SEARCH_SUFFIX_LENGTH = ' (999)'.length;

export const getDuplicateLifecycleSearchName = (name: string) =>
	truncateName(
		getDuplicateLifecycleBaseName(name),
		LIFECYCLE_NAME_MAX_LENGTH - DUPLICATE_NAME_SEARCH_SUFFIX_LENGTH
	).trimEnd();

export const buildDuplicateLifecycleName = (
	name: string,
	existingNames: string[] = [],
	maxLength = LIFECYCLE_NAME_MAX_LENGTH
) => {
	const baseName = getDuplicateLifecycleBaseName(name);

	const usedNames = new Set(existingNames.map(normalizeName));

	for (let number = 1; ; number++) {
		const suffix = ` (${number})`;

		const duplicateName = `${truncateName(
			baseName,
			maxLength - suffix.length
		).trimEnd()}${suffix}`;

		if (!usedNames.has(normalizeName(duplicateName))) {
			return duplicateName;
		}
	}
};

export const duplicateStageConfigsFromLifecycle = (
	stages?: ILifecycleStage[]
): IStageConfig[] =>
	stageConfigsFromLifecycle(stages).map((stageConfig) => ({
		...stageConfig,
		id: null,
	}));
