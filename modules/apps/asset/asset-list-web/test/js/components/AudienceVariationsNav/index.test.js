/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, fireEvent, render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {fetch, sub} from 'frontend-js-web';
import React from 'react';

import '@testing-library/jest-dom';

import AudienceVariationsNav from '../../../../src/main/resources/META-INF/resources/js/components/AudienceVariationsNav/index';

jest.mock('frontend-js-web', () => ({
	...jest.requireActual('frontend-js-web'),
	fetch: jest.fn(),
	sub: jest.fn((str) => str),
}));

const DEFAULT_PROPS = {
	addAssetListEntryAudienceEntryRelURL:
		'addAssetListEntryAudienceEntryRelURL',
	assetListEntryId: 1,
	assetListEntryValid: true,
	audiences: [{label: 'Audience 1', value: 'audience-1'}],
	copyAssetListEntrySegmentsEntryRelURL:
		'copyAssetListEntrySegmentsEntryRelURL',
	createAudienceURL: 'createAudienceURL',
	defaultVariation: {
		active: true,
		editAssetListEntryURL: 'editAssetListEntryURL',
		id: 'default',
		name: 'Anyone',
	},
	deprecatedVariations: [],
	getAvailableAudiencesURL: 'getAvailableAudiencesURL',
	portletNamespace: '_portletNamespace_',
	updateAssetListEntryAudienceEntryRelPrioritiesURL:
		'updateAssetListEntryAudienceEntryRelPrioritiesURL',
	variations: [],
};

const DEPRECATED_VARIATIONS = [{label: 'Segment 1', value: '1'}];

const mockAvailableAudiences = (audiences) => ({
	json: () => Promise.resolve(audiences),
});

const advanceTimers = () =>
	act(() => {
		jest.advanceTimersByTime(200);
	});

const renderAudienceVariationsNav = async (props) => {
	render(<AudienceVariationsNav {...DEFAULT_PROPS} {...props} />);

	await act(async () => {});
};

describe('AudienceVariationsNav', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		fetch.mockResolvedValue(
			mockAvailableAudiences(DEFAULT_PROPS.audiences)
		);

		Liferay.Util.Session = {
			get: jest.fn(() => Promise.resolve(null)),
			set: jest.fn(),
		};

		jest.useFakeTimers();
	});

	afterEach(() => {
		jest.useRealTimers();
	});

	it('opens the add variation modal from the add button without deprecated variations', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav();

		advanceTimers();

		expect(
			screen.queryByText('hidden-personalized-variations')
		).not.toBeInTheDocument();

		await user.click(screen.getByText('add-personalized-variation'));

		advanceTimers();

		expect(screen.getByText('new-x')).toBeInTheDocument();
		expect(
			screen.queryByText('manage-hidden-variations')
		).not.toBeInTheDocument();
	});

	it('opens the hidden variations modal without available audiences', async () => {
		await renderAudienceVariationsNav({
			audiences: [],
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		expect(
			screen.getByText('hidden-personalized-variations')
		).toBeInTheDocument();
	});

	it('does not open the hidden variations modal once viewed', async () => {
		Liferay.Util.Session.get.mockResolvedValue('true');

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		expect(Liferay.Util.Session.get).toHaveBeenCalledWith(
			'_portletNamespace_hasHiddenVariationsModalBeenShown_1'
		);
		expect(Liferay.Util.Session.set).not.toHaveBeenCalled();
		expect(
			screen.queryByText('hidden-personalized-variations')
		).not.toBeInTheDocument();
	});

	it('marks the hidden variations modal as shown when it opens', async () => {
		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		expect(Liferay.Util.Session.set).toHaveBeenCalledWith(
			'_portletNamespace_hasHiddenVariationsModalBeenShown_1',
			'true'
		);
		expect(
			screen.getByText('hidden-personalized-variations')
		).toBeInTheDocument();
	});

	it('closes the hidden variations modal with not now and shows the add variation dropdown', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
			variations: [
				{
					active: false,
					editAssetListEntryURL: 'editAssetListEntryURL',
					id: 'audience-2',
					name: 'Audience 2',
				},
			],
		});

		advanceTimers();

		expect(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		).toBeInTheDocument();
		expect(
			screen.getByText('hidden-personalized-variations')
		).toBeInTheDocument();

		await user.click(screen.getByText('not-now'));

		advanceTimers();

		expect(
			screen.queryByText('hidden-personalized-variations')
		).not.toBeInTheDocument();
		expect(
			screen.queryByRole('dialog', {name: 'manage-hidden-variations'})
		).not.toBeInTheDocument();

		await user.click(screen.getByTitle('create-variation'));

		expect(screen.getByText('new-x')).toBeInTheDocument();

		await user.click(
			screen.getByRole('menuitem', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		expect(
			screen.getByRole('dialog', {name: 'manage-hidden-variations'})
		).toBeInTheDocument();
	});

	it('opens the manage hidden variations modal from the hidden variations modal', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		await user.click(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		expect(
			screen.getByText('deprecated-personalized-variation')
		).toBeInTheDocument();
		expect(
			screen.queryByText('hidden-personalized-variations')
		).not.toBeInTheDocument();
		expect(
			screen.getByRole('dialog', {name: 'manage-hidden-variations'})
		).toBeInTheDocument();
		expect(screen.getByText('new-audience').closest('a')).toHaveAttribute(
			'href',
			'createAudienceURL'
		);
		expect(
			screen.getByText('create-personalized-variation')
		).toBeDisabled();
	});

	it('submits the selected deprecated variation and audience', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		await user.click(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		await user.click(
			screen.getByLabelText('deprecated-personalized-variation')
		);
		await user.click(screen.getByRole('option', {name: 'Segment 1'}));

		await user.click(screen.getByLabelText('audience'));
		await user.click(screen.getByRole('option', {name: 'Audience 1'}));

		const createPersonalizedVariationButton = screen.getByText(
			'create-personalized-variation'
		);

		expect(createPersonalizedVariationButton).toBeEnabled();

		const form = createPersonalizedVariationButton.closest('form');

		expect(form).toHaveAttribute(
			'action',
			'copyAssetListEntrySegmentsEntryRelURL'
		);
		expect(form).toHaveFormValues({
			_portletNamespace_audienceEntryERC: 'audience-1',
			_portletNamespace_segmentsEntryId: '1',
		});
	});

	it('loads the available audiences when the manage deprecated variations modal opens', async () => {
		fetch.mockResolvedValue(
			mockAvailableAudiences([
				{label: 'Audience 1', value: 'audience-1'},
				{label: 'Audience 2', value: 'audience-2'},
			])
		);

		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		expect(fetch).not.toHaveBeenCalled();

		await user.click(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		await act(async () => {});

		expect(fetch).toHaveBeenCalledWith('getAvailableAudiencesURL');

		await user.click(screen.getByLabelText('audience'));

		expect(
			screen.getByRole('option', {name: 'Audience 2'})
		).toBeInTheDocument();
	});

	it('refreshes the available audiences when the page becomes visible', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		await user.click(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		await act(async () => {});

		fetch.mockResolvedValue(
			mockAvailableAudiences([
				{label: 'Audience 1', value: 'audience-1'},
				{label: 'Audience 2', value: 'audience-2'},
			])
		);

		await act(async () => {
			fireEvent(document, new Event('visibilitychange'));

			jest.advanceTimersByTime(100);
		});

		expect(fetch).toHaveBeenCalledTimes(2);

		await user.click(screen.getByLabelText('audience'));

		expect(
			screen.getByRole('option', {name: 'Audience 2'})
		).toBeInTheDocument();
	});

	it('refreshes the available audiences when the window regains focus', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		await user.click(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		await act(async () => {});

		fetch.mockResolvedValue(
			mockAvailableAudiences([
				{label: 'Audience 1', value: 'audience-1'},
				{label: 'Audience 2', value: 'audience-2'},
			])
		);

		await act(async () => {
			fireEvent.focus(window);

			jest.advanceTimersByTime(100);
		});

		expect(fetch).toHaveBeenCalledTimes(2);

		await user.click(screen.getByLabelText('audience'));

		expect(
			screen.getByRole('option', {name: 'Audience 2'})
		).toBeInTheDocument();
	});

	it('reloads the available audiences once when the page becomes visible and the window regains focus', async () => {
		const user = userEvent.setup({advanceTimers: jest.advanceTimersByTime});

		await renderAudienceVariationsNav({
			deprecatedVariations: DEPRECATED_VARIATIONS,
		});

		advanceTimers();

		await user.click(
			screen.getByRole('button', {name: 'manage-hidden-variations'})
		);

		advanceTimers();

		await act(async () => {});

		await act(async () => {
			fireEvent(document, new Event('visibilitychange'));
			fireEvent.focus(window);

			jest.advanceTimersByTime(100);
		});

		expect(fetch).toHaveBeenCalledTimes(2);
	});

	it('shows the escaped variation name in the toast after reordering', async () => {
		fetch.mockResolvedValue({
			...mockAvailableAudiences(DEFAULT_PROPS.audiences),
			ok: true,
			status: 200,
		});

		await renderAudienceVariationsNav({
			variations: [
				{
					active: true,
					editAssetListEntryURL: 'editAssetListEntryURL1',
					id: 'audience-1',
					name: 'Audience 1',
				},
				{
					active: false,
					editAssetListEntryURL: 'editAssetListEntryURL2',
					id: 'audience-2',
					name: '<b>Audience 2</b>',
				},
			],
		});

		await act(async () => {
			fireEvent.click(screen.getAllByText('prioritize')[1]);
		});

		expect(sub).toHaveBeenCalledWith(
			'variation-x-moved-to-position-x',
			'&lt;b&gt;Audience 2&lt;&#047;b&gt;',
			1
		);
	});

	it('disables and enables a variation from its actions dropdown', async () => {
		fetch.mockResolvedValue({
			...mockAvailableAudiences(DEFAULT_PROPS.audiences),
			ok: true,
			status: 200,
		});

		await renderAudienceVariationsNav({
			variations: [
				{
					active: false,
					editAssetListEntryURL: 'editAssetListEntryURL',
					enabled: true,
					id: 'audience-1',
					name: 'Audience 1',
					updateAssetListEntryAudienceEntryRelURL:
						'updateAssetListEntryAudienceEntryRelURL',
				},
			],
		});

		expect(screen.queryByText('disabled')).not.toBeInTheDocument();
		expect(screen.queryByText('enable')).not.toBeInTheDocument();

		await act(async () => {
			fireEvent.click(screen.getByText('disable'));
		});

		expect(fetch).toHaveBeenCalledWith(
			'updateAssetListEntryAudienceEntryRelURL&_portletNamespace_active=false',
			{method: 'POST'}
		);
		expect(screen.getByText('disabled')).toBeInTheDocument();
		expect(screen.queryByText('disable')).not.toBeInTheDocument();

		await act(async () => {
			fireEvent.click(screen.getByText('enable'));
		});

		expect(fetch).toHaveBeenCalledWith(
			'updateAssetListEntryAudienceEntryRelURL&_portletNamespace_active=true',
			{method: 'POST'}
		);
		expect(screen.queryByText('disabled')).not.toBeInTheDocument();
	});
});
