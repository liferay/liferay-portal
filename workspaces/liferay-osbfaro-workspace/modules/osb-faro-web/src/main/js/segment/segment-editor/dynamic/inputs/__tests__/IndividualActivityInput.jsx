import * as pedantic from 'test/pedantic';
import IndividualActivityInput from '../IndividualActivityInput';
import React, {useState} from 'react';
import {createCustomValueMap} from '../../utils/custom-inputs';
import {fireEvent, render, screen} from '@testing-library/react';
import {
	IndividualActivityAttributesQuery,
	IndividualActivityAttributeValuesQuery,
} from '../../queries/IndividualActivitiesQuery';
import {InMemoryCache} from '@apollo/client';
import {Map} from 'immutable';
import {MockedProvider} from '@apollo/client/testing';
import {Property} from 'shared/util/records';
import {ReferencedObjectsContext} from '../../context/referencedObjects';
import {SegmentCategories} from 'shared/util/constants';
import {WorkspacePage} from 'test/mock-page-context';

const ATTRIBUTE_NAME = 'attribute/7072696d61727941747472696275746556616c7565';

const ACTIVITY_TYPE_ITEM = {
	operatorName: 'eq',
	propertyName: 'activityType',
	value: 'emailOpened',
};

const ATTRIBUTE_ITEM = {
	operatorName: 'eq',
	propertyName: ATTRIBUTE_NAME,
	value: 'Welcome',
};

const DAY_ITEM = {
	operatorName: 'gt',
	propertyName: 'day',
	value: 'last24Hours',
};

const mockIndividualActivityAttributesReq = {
	request: {
		query: IndividualActivityAttributesQuery,
		variables: {
			activityType: 'emailOpened',
			channelId: '123123',
			keyword: '',
			page: 0,
			size: 25,
		},
	},
	result: {
		data: {
			individualActivityAttributes: {
				individualActivityAttributes: [
					{
						displayName: 'Mailing ID',
						encodedName:
							'7072696d61727941747472696275746556616c7565',
						name: 'primaryAttributeValue',
					},
				],
				total: 1,
			},
		},
	},
};

const mockIndividualActivityAttributeValuesReq = {
	maxUsageCount: Number.POSITIVE_INFINITY,
	request: {query: IndividualActivityAttributeValuesQuery},
	result: {
		data: {
			individualActivityAttributeValues: {
				individualActivityAttributeValues: [],
				total: 0,
			},
		},
	},
	variableMatcher: () => true,
};

const StatefulIndividualActivityInput = ({items, onChange, ...props}) => {
	const [state, setState] = useState({
		touched: {
			attribute: false,
			attributeValue: false,
			dateFilter: false,
			occurenceCount: false,
		},
		valid: {
			attribute: true,
			attributeValue: true,
			dateFilter: true,
			occurenceCount: true,
		},
		value: createCustomValueMap([
			{key: 'criterionGroup', value: items},
			{key: 'operator', value: 'ge'},
			{key: 'value', value: 1},
		]),
	});

	return (
		<IndividualActivityInput
			{...props}
			{...state}
			onChange={(change) => {
				onChange(change);

				setState((prevState) => ({...prevState, ...change}));
			}}
		/>
	);
};

const renderIndividualActivityInput = ({
	items = [ACTIVITY_TYPE_ITEM, DAY_ITEM],
	segmentCategory = SegmentCategories.Individual,
} = {}) => {
	const onChange = jest.fn();

	render(
		<MockedProvider
			addTypename={false}
			cache={new InMemoryCache({addTypename: false})}
			mocks={[
				mockIndividualActivityAttributesReq,
				mockIndividualActivityAttributeValuesReq,
			]}
		>
			<WorkspacePage
				channelId="123123"
				groupId="23"
				params={{type: 'BATCH'}}
			>
				<ReferencedObjectsContext.Provider
					value={{
						addEntity: jest.fn(),
						referencedEntities: Map(),
						referencedProperties: Map(),
					}}
				>
					<StatefulIndividualActivityInput
						channelId="123123"
						displayValue="Open Email"
						items={items}
						onChange={onChange}
						operatorRenderer={() => <div>{'has / has not'}</div>}
						property={
							new Property({
								entityName: 'Marketo Activity',
								id: 'emailOpened',
								label: 'Open Email',
								name: 'emailOpened',
								propertyKey: 'individual-activity',
								type: 'individual-activity',
							})
						}
						segmentCategory={segmentCategory}
					/>
				</ReferencedObjectsContext.Provider>
			</WorkspacePage>
		</MockedProvider>
	);

	return {
		getLastChange: () => {
			const {touched, valid, value} = onChange.mock.lastCall[0];

			return {
				items: value.getIn(['criterionGroup', 'items']).toJS(),
				operator: value.get('operator'),
				touched,
				valid,
				value: value.get('value'),
			};
		},
	};
};

describe('IndividualActivityInput', () => {
	beforeEach(() => {
		pedantic.disable();
	});

	afterEach(() => {
		pedantic.enable();
	});

	it('should render the activity type, the occurrence count and the date filter', () => {
		renderIndividualActivityInput();

		expect(screen.getByText('has / has not')).toBeInTheDocument();
		expect(screen.getByText('Open Email')).toBeInTheDocument();
		expect(screen.getByText(/^performed$/i)).toBeInTheDocument();
		expect(screen.getByTestId('occurence-count-input')).toHaveValue(1);
		expect(screen.getByText(/^time\(s\)$/i)).toBeInTheDocument();
		expect(screen.getByText(/^last 24 hours$/i)).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: /^add activity attribute$/i})
		).toBeInTheDocument();
	});

	it('should render the account wording in an account segment', () => {
		renderIndividualActivityInput({
			segmentCategory: SegmentCategories.Account,
		});

		expect(
			screen.getByText(/^at least one individual who performed$/i)
		).toBeInTheDocument();
	});

	it('should change the occurrence count and flag an empty one as invalid', () => {
		const {getLastChange} = renderIndividualActivityInput();

		const input = screen.getByTestId('occurence-count-input');

		fireEvent.change(input, {target: {value: '3'}});

		expect(getLastChange()).toMatchObject({
			items: [ACTIVITY_TYPE_ITEM, DAY_ITEM],
			touched: {occurenceCount: true},
			valid: {occurenceCount: true},
			value: 3,
		});

		fireEvent.change(input, {target: {value: ''}});

		expect(getLastChange()).toMatchObject({
			valid: {occurenceCount: false},
			value: '',
		});
	});

	it('should change the occurrence operator', () => {
		const {getLastChange} = renderIndividualActivityInput();

		fireEvent.click(screen.getByText(/^at least$/i));
		fireEvent.click(screen.getByRole('option', {name: /^at most$/i}));

		expect(getLastChange()).toMatchObject({operator: 'le', value: 1});
	});

	it('should remove the time window for "ever" and add it back for "since"', () => {
		const {getLastChange} = renderIndividualActivityInput();

		fireEvent.click(screen.getByTestId('conjunction-input'));
		fireEvent.click(screen.getByRole('option', {name: /^ever$/i}));

		expect(getLastChange().items).toEqual([ACTIVITY_TYPE_ITEM]);
		expect(getLastChange().valid.dateFilter).toBe(true);

		fireEvent.click(screen.getByTestId('conjunction-input'));
		fireEvent.click(screen.getByRole('option', {name: /^since$/i}));

		expect(getLastChange().items).toEqual([
			ACTIVITY_TYPE_ITEM,
			expect.objectContaining(DAY_ITEM),
		]);
	});

	it('should filter by the first activity attribute once Add Activity Attribute is clicked', async () => {
		const {getLastChange} = renderIndividualActivityInput();

		fireEvent.click(
			screen.getByRole('button', {name: /^add activity attribute$/i})
		);

		expect(
			await screen.findByText(/^where activity attribute$/i)
		).toBeInTheDocument();
		expect(screen.getByText('Mailing ID')).toBeInTheDocument();
		expect(getLastChange()).toMatchObject({
			items: [
				ACTIVITY_TYPE_ITEM,
				DAY_ITEM,
				{propertyName: ATTRIBUTE_NAME, value: ''},
			],
			touched: {attribute: true, attributeValue: false},
			valid: {attribute: true, attributeValue: false},
		});
	});

	it('should change the value of the activity attribute in place', async () => {
		const {getLastChange} = renderIndividualActivityInput({
			items: [ACTIVITY_TYPE_ITEM, ATTRIBUTE_ITEM, DAY_ITEM],
		});

		fireEvent.change(await screen.findByDisplayValue('Welcome'), {
			target: {value: 'Newsletter'},
		});

		expect(getLastChange()).toMatchObject({
			items: [
				ACTIVITY_TYPE_ITEM,
				{...ATTRIBUTE_ITEM, value: 'Newsletter'},
				DAY_ITEM,
			],
			touched: {attributeValue: true},
			valid: {attributeValue: true},
		});
	});

	it('should remove the activity attribute filter when it is cleared', async () => {
		const {getLastChange} = renderIndividualActivityInput({
			items: [ACTIVITY_TYPE_ITEM, ATTRIBUTE_ITEM, DAY_ITEM],
		});

		fireEvent.click(await screen.findByRole('button', {name: /^clear$/i}));

		expect(getLastChange()).toMatchObject({
			items: [ACTIVITY_TYPE_ITEM, DAY_ITEM],
			touched: {attribute: false, attributeValue: false},
			valid: {attribute: true, attributeValue: true},
		});
		expect(
			screen.getByRole('button', {name: /^add activity attribute$/i})
		).toBeInTheDocument();
	});
});
