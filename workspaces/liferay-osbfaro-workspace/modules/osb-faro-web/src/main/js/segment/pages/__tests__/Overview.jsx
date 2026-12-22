import * as data from 'test/data';
import Overview from '../Overview';
import React from 'react';
import {render} from 'test/render';
import {Segment} from 'shared/util/records';
import {waitForLoadingToBeRemoved} from 'test/helpers';
import {WorkspacePage} from 'test/mock-page-context';

const segment = new Segment(
	data.mockSegment(0, {
		criteriaString: "(demographics/middleName/value eq 'additionalName')",
		lastMembershipUpdateDate: 1700000000000,
		referencedObjects: {
			fieldMappings: {
				individual: {
					demographics: {
						middleName: {
							context: 'demographics',
							dataSourceFieldNames: {},
							displayName: 'Middle Name',
							displayType: 'input-field',
							id: 'middleName',
							name: 'additionalName',
							ownerType: 'individual',
							rawType: 'Text',
							type: 'text'
						}
					}
				}
			}
		}
	})
);

jest.mock('shared/hooks/useTimeZone', () => ({
	useTimeZone: () => ({
		timeZoneId: 'UTC'
	})
}));

describe('SegmentOverview', () => {
	it('should render', async () => {
		const {container} = render(
			<WorkspacePage params={{id: '0'}}>
				<Overview groupId='23' segment={segment} />
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(container).then(() => {
			expect(container).toMatchSnapshot();
		});
	});

	it('should not show processing in the charts when there is no membership update date', async () => {
		const {container} = render(
			<WorkspacePage params={{id: '0'}}>
				<Overview
					groupId='23'
					segment={segment.set('lastMembershipUpdateDate', null)}
				/>
			</WorkspacePage>
		);

		await waitForLoadingToBeRemoved(container);

		const compositionCard = container.querySelector(
			'.composition-card-root'
		);

		expect(compositionCard).not.toHaveTextContent(/processing/i);
		expect(container).not.toHaveTextContent(/processing/i);
	});
});
