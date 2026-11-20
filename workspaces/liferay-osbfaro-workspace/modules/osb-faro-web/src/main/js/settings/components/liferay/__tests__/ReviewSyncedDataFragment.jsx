import React from 'react';
import {cleanup, render, screen} from '@testing-library/react';
import {ReviewSyncedDataFragment} from '../ReviewSyncedDataFragment';
import {WorkspacePage} from 'test/mock-page-context';

describe('ReviewSyncedDataFragment', () => {
	afterEach(cleanup);

	it.each`
		ldpEnabled | productName
		${false}   | ${'analytics cloud'}
		${true}    | ${'liferay data platform'}
	`(
		'points to the $productName instance settings when ldpEnabled is $ldpEnabled',
		({ldpEnabled, productName}) => {
			render(
				<WorkspacePage ldpEnabled={ldpEnabled}>
					<ReviewSyncedDataFragment contactsSelected sitesSelected />
				</WorkspacePage>
			);

			expect(
				screen.getByText(
					new RegExp(
						`^represents the sites synced from liferay portal, under dxp instance settings > ${productName}\\.$`,
						'i'
					)
				)
			).toBeInTheDocument();
			expect(
				screen.getByText(
					new RegExp(
						`^represents the fields synced from the contact object within liferay portal, under dxp instance settings > ${productName}\\.$`,
						'i'
					)
				)
			).toBeInTheDocument();
		}
	);
});
