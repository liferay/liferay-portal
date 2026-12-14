/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import {LocationInput} from '../../../components/Location/LocationInput';
import {MAP_PROVIDER} from '../../../components/Location/locationUtil';
import {useLocationMap} from '../../../components/Location/useLocationMap';

const MOCK_PLACE = {
	address: 'Calle Artemi, 25, 38008 Santa Cruz de Tenerife, Spain',
	location: {lat: 28.47, lng: -16.25},
};

const MOCK_PLACE_PREDICTION = {
	placeId: 'placeId',
	text: 'Calle Artemi, 25, Santa Cruz de Tenerife, Spain',
};

const mockFetchPlace = jest.fn(() => Promise.resolve(MOCK_PLACE));

jest.mock('@liferay/map-google-maps', () => ({
	createPlaceAutocompleteSession: () => ({
		fetchPlace: mockFetchPlace,
		fetchPlaceSuggestions: () => Promise.resolve([MOCK_PLACE_PREDICTION]),
	}),
}));

jest.mock('../../../components/Location/useLocationMap', () => ({
	useLocationMap: jest.fn(),
}));

describe('LocationInput', () => {
	const {ResizeObserver: ResizeObserverOriginal} = window;

	beforeAll(() => {
		window.ResizeObserver = jest.fn().mockImplementation(() => ({
			disconnect: jest.fn(),
			observe: jest.fn(),
			unobserve: jest.fn(),
		}));
	});

	afterAll(() => {
		window.ResizeObserver = ResizeObserverOriginal;
	});

	afterEach(() => {
		jest.clearAllMocks();
	});

	it('places the address input before the map in the focus order', () => {
		(useLocationMap as jest.Mock).mockReturnValue({setPosition: jest.fn()});

		const {container} = render(
			<LocationInput
				id="location"
				mapProviderKey={MAP_PROVIDER.googleMaps}
				onLocationChange={jest.fn()}
			/>
		);

		const map = container.querySelector('.object-field__location-map')!;

		expect(
			screen.getByRole('combobox').compareDocumentPosition(map) &
				Node.DOCUMENT_POSITION_FOLLOWING
		).toBeTruthy();
	});

	it('selects the clicked suggestion on the first click', async () => {
		const setPosition = jest.fn();

		(useLocationMap as jest.Mock).mockReturnValue({setPosition});

		render(
			<LocationInput
				id="location"
				mapProviderKey={MAP_PROVIDER.googleMaps}
				onLocationChange={jest.fn()}
			/>
		);

		const input = screen.getByRole('combobox');

		await userEvent.type(input, 'Calle Artemi 25');

		await userEvent.click(await screen.findByRole('option'));

		expect(input).toHaveFocus();
		expect(mockFetchPlace).toHaveBeenCalledWith(MOCK_PLACE_PREDICTION);
		expect(setPosition).toHaveBeenCalledWith(MOCK_PLACE);
	});
});
