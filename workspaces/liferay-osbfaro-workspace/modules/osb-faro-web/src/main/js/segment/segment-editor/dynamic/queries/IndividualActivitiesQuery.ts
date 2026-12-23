import {gql} from '@apollo/client';

export type IndividualActivityAttribute = {
	displayName: string;
	encodedName: string;
	name: string;
};

export type IndividualActivityType = {
	description?: string;
	id: string;
	name: string;
	primaryAttributeName?: string;
};

export interface IndividualActivityAttributesData {
	individualActivityAttributes: {
		individualActivityAttributes: IndividualActivityAttribute[];
		total: number;
	};
}

export interface IndividualActivityAttributesVariables {
	activityType: string;
	channelId: string;
	keyword?: string;
	page: number;
	size: number;
}

export interface IndividualActivityAttributeValuesData {
	individualActivityAttributeValues: {
		individualActivityAttributeValues: string[];
		total: number;
	};
}

export interface IndividualActivityAttributeValuesVariables {
	activityType: string;
	attributeName: string;
	channelId: string;
	keywords?: string;
	size: number;
	start: number;
}

export interface IndividualActivityTypesData {
	individualActivityTypes: {
		individualActivityTypes: IndividualActivityType[];
		total: number;
	};
}

export interface IndividualActivityTypesVariables {
	channelId: string;
	keyword?: string;
	page: number;
	size: number;
}

export const IndividualActivityAttributesQuery = gql`
	query IndividualActivityAttributes(
		$activityType: String!
		$channelId: String!
		$keyword: String
		$page: Int!
		$size: Int!
	) {
		individualActivityAttributes(
			activityType: $activityType
			channelId: $channelId
			keyword: $keyword
			page: $page
			size: $size
		) {
			individualActivityAttributes {
				displayName
				encodedName
				name
			}
			total
		}
	}
`;

export const IndividualActivityAttributeValuesQuery = gql`
	query IndividualActivityAttributeValues(
		$activityType: String!
		$attributeName: String!
		$channelId: String!
		$keywords: String
		$size: Int!
		$start: Int!
	) {
		individualActivityAttributeValues(
			activityType: $activityType
			attributeName: $attributeName
			channelId: $channelId
			keywords: $keywords
			size: $size
			start: $start
		) {
			individualActivityAttributeValues
			total
		}
	}
`;

export const IndividualActivityTypesQuery = gql`
	query IndividualActivityTypes(
		$channelId: String!
		$keyword: String
		$page: Int!
		$size: Int!
	) {
		individualActivityTypes(
			channelId: $channelId
			keyword: $keyword
			page: $page
			size: $size
		) {
			individualActivityTypes {
				description
				id
				name
				primaryAttributeName
			}
			total
		}
	}
`;
