import * as pedantic from 'test/pedantic';
import IndividualActivityInput from '../IndividualActivityInput';
import React from 'react';
import {createCustomValueMap} from '../../utils/custom-inputs';
import {fireEvent, render, screen} from '@testing-library/react';
import {IndividualActivityAttributesQuery} from '../../queries/IndividualActivitiesQuery';
import {InMemoryCache} from '@apollo/client';
import {MockedProvider} from '@apollo/client/testing';
import {Property} from 'shared/util/records';
import {SegmentCategories} from 'shared/util/constants';
import {WorkspacePage} from 'test/mock-page-context';

jest.mock('../components/attribute-conjunction-input', () => () => (
	<div>{'AttributeConjunctionInput'}</div>
));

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

const renderIndividualActivityInput = ({
	onChange = jest.fn(),
	segmentCategory = SegmentCategories.Individual,
} = {}) =>
	render(
		<MockedProvider
			addTypename={false}
			cache={new InMemoryCache({addTypename: false})}
			mocks={[mockIndividualActivityAttributesReq]}
		>
			<WorkspacePage
				channelId="123123"
				groupId="23"
				params={{type: 'BATCH'}}
			>
				<IndividualActivityInput
					channelId="123123"
					displayValue="Open Email"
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
					touched={{occurenceCount: false}}
					valid={{occurenceCount: true}}
					value={createCustomValueMap([
						{
							key: 'criterionGroup',
							value: [
								{
									operatorName: 'eq',
									propertyName: 'activityType',
									value: 'emailOpened',
								},
								{
									operatorName: 'gt',
									propertyName: 'day',
									value: 'last24Hours',
								},
							],
						},
						{key: 'operator', value: 'ge'},
						{key: 'value', value: 1},
					])}
				/>
			</WorkspacePage>
		</MockedProvider>
	);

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
		expect(screen.getByText('performed')).toBeInTheDocument();
		expect(screen.getByText('time(s)')).toBeInTheDocument();
		expect(screen.getByText('Add Activity Attribute')).toBeInTheDocument();

		renderIndividualActivityInput({
			segmentCategory: SegmentCategories.Account,
		});

		expect(
			screen.getByText('at least one individual who performed')
		).toBeInTheDocument();
	});

	it('should show the activity attribute filter once Add Activity Attribute is clicked', async () => {
		renderIndividualActivityInput();

		fireEvent.click(screen.getByText('Add Activity Attribute'));

		expect(
			await screen.findByText('AttributeConjunctionInput')
		).toBeInTheDocument();
		expect(
			screen.getByText('where activity attribute')
		).toBeInTheDocument();
	});
});
