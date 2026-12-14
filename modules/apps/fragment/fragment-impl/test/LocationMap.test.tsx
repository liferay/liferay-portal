/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {LocationMap as ObjectLocationMap} from '@liferay/object-js-components-web';
import {render, screen} from '@testing-library/react';
import React from 'react';

import {LocationMap} from '../src/main/resources/META-INF/resources/js/api/LocationMap';

jest.mock('@liferay/object-js-components-web', () => ({
	LocationMap: jest.fn(() => <div data-testid="object-location-map" />),
}));

const VALUE = {
	address: 'Gran Vía 1, Madrid',
	coordinates: {latitude: 40.42, longitude: -3.7},
};

function renderLocationMap(props: Partial<Parameters<typeof LocationMap>[0]>) {
	return render(
		<LocationMap
			displayAddress
			editMode={false}
			id="fragment-1-location-map"
			value={VALUE}
			{...props}
		/>
	);
}

describe('LocationMap', () => {
	afterEach(() => {
		jest.clearAllMocks();
	});

	it('locks the map in edit mode', () => {
		renderLocationMap({editMode: true});

		expect(
			screen.getByTestId('object-location-map').parentElement
		).toHaveClass('location-map-container--inert');
	});

	it('passes the map props to the Objects location map', () => {
		renderLocationMap({
			mapProviderKey: 'GoogleMaps',
			popover: 'hover',
			title: 'Madrid Office',
		});

		expect((ObjectLocationMap as jest.Mock).mock.calls[0][0]).toEqual({
			id: 'fragment-1-location-map',
			mapProviderKey: 'GoogleMaps',
			popover: 'hover',
			title: 'Madrid Office',
			value: VALUE,
		});
	});

	it('hides the address when it is not displayed', () => {
		renderLocationMap({displayAddress: false});

		expect(
			screen.queryByText('Gran Vía 1, Madrid')
		).not.toBeInTheDocument();
	});

	it('shows no address without one', () => {
		const {container} = renderLocationMap({value: {...VALUE, address: ''}});

		expect(container.querySelector('p')).not.toBeInTheDocument();
	});

	it('shows the address below the map in view mode', () => {
		renderLocationMap({});

		expect(screen.getByText('Gran Vía 1, Madrid')).toBeInTheDocument();
		expect(
			screen.getByTestId('object-location-map').parentElement
		).not.toHaveClass('location-map-container--inert');
	});
});
