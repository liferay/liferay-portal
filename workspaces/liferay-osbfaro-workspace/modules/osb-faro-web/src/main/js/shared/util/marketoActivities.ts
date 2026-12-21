import moment from 'moment';
import {IndividualActivity} from 'shared/queries/UserSessionQuery';
import {isMissingNumber, toRounded} from 'shared/util/numbers';

import type {SessionEvent} from 'shared/util/activities';

const SIGNED_NUMBER_REGEX = /^[+-]\d+(\.\d+)?$/;

const toPropertyMap = (
	properties: Array<{name: string; value: string}>
): Record<string, string> =>
	Object.fromEntries(properties.map(({name, value}) => [name, value]));

const toNumber = (value?: string): number | null =>
	isMissingNumber(value) ? null : Number(value);

const getScoreChange = (propertyMap: Record<string, string>): number | null => {
	const newValue = toNumber(propertyMap['New Value']);
	const oldValue = toNumber(propertyMap['Old Value']);

	if (newValue !== null && oldValue !== null) {
		return newValue - oldValue;
	}

	const changeValue = propertyMap['Change Value'];

	if (changeValue && SIGNED_NUMBER_REGEX.test(changeValue)) {
		return Number(changeValue);
	}

	return null;
};

const getScoreDetail = (
	propertyMap: Record<string, string>
): string | undefined => {
	const newValue = propertyMap['New Value'];

	if (!newValue) {
		return undefined;
	}

	const newNumber = toNumber(newValue);

	const newScore = newNumber === null ? newValue : toRounded(newNumber);

	const change = getScoreChange(propertyMap);

	if (change === null) {
		return newScore;
	}

	return `${newScore} (${change > 0 ? '+' : ''}${toRounded(change)})`;
};

const getActivityDetail = (
	commonActivityType: string | null,
	propertyMap: Record<string, string>
): string | undefined => {
	if (commonActivityType === 'programStatusChanged') {
		return propertyMap['New Status'];
	}

	if (commonActivityType === 'scoreChanged') {
		return getScoreDetail(propertyMap);
	}

	return undefined;
};

export const formatActivity = ({
	activityDate,
	activityType,
	activityTypeName,
	commonActivityType,
	primaryAttributeValue,
	properties,
}: IndividualActivity): SessionEvent => {
	const propertyMap = toPropertyMap(properties ?? []);

	return {
		attributes: properties?.length ? {properties: propertyMap} : {},
		description: [
			primaryAttributeValue,
			getActivityDetail(commonActivityType, propertyMap),
		]
			.filter(Boolean)
			.join(': '),
		...(activityType?.startsWith('marketo#') && {
			source: Liferay.Language.get('marketo'),
		}),
		subtitle: undefined,
		time: moment.utc(activityDate),
		title: activityTypeName ?? '',
	};
};
