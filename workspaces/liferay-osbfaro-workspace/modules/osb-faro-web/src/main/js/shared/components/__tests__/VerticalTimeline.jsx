import mockStore from 'test/mock-store';
import React from 'react';
import VerticalTimeline from '../VerticalTimeline';
import {fireEvent, render, screen, within} from '@testing-library/react';
import {Provider} from 'react-redux';

const TIME_ZONE_ID = 'UTC';

// The raw payload view carries a copy button, which announces a successful
// copy through the alert store.

const renderTimeline = (props) =>
	render(
		<Provider store={mockStore()}>
			<VerticalTimeline timeZoneId={TIME_ZONE_ID} {...props} />
		</Provider>
	);

describe('VerticalTimeline', () => {
	it('renders on loading state', () => {
		const {container} = renderTimeline({loading: true});

		expect(container.querySelector('.loading-root')).toBeInTheDocument();
	});

	describe('individual row', () => {
		const INDIVIDUAL_ITEM = {
			individual: true,
			individualId: 'ind-1',
			individualName: 'Ada Lovelace',
			individualUrl: '/workspace/liferay.com/1/contacts/individuals/known-individuals/ind-1',
			isAnonymous: false
		};

		it('renders the individual\'s name as a link when a url is provided', () => {
			renderTimeline({items: [INDIVIDUAL_ITEM]});

			expect(screen.getByText('Ada Lovelace').closest('a')).toHaveAttribute(
				'href',
				INDIVIDUAL_ITEM.individualUrl
			);
		});

		it('renders the individual\'s name as plain text when there is no url', () => {
			renderTimeline({
				items: [{...INDIVIDUAL_ITEM, individualUrl: undefined}]
			});

			expect(screen.getByText('Ada Lovelace').closest('a')).toBeNull();
		});

		it('heads an anonymous individual with their id and labels them beneath it', () => {
			const {container} = renderTimeline({
				items: [
					{
						...INDIVIDUAL_ITEM,
						individualId: 'e484348e-anon',
						individualName: 'Anonymous User',
						individualUrl: undefined,
						isAnonymous: true
					}
				]
			});

			expect(
				container.querySelector('.individual-title')
			).toHaveTextContent('e484348e-anon');
			expect(
				container.querySelector('.individual-subtitle')
			).toHaveTextContent(/anonymous user/i);
		});

		it('falls back to the label alone for an anonymous individual with no id', () => {
			const {container} = renderTimeline({
				items: [
					{
						individual: true,
						individualName: 'Anonymous User',
						isAnonymous: true
					}
				]
			});

			expect(
				container.querySelector('.individual-title')
			).toHaveTextContent(/anonymous user/i);
			expect(
				container.querySelector('.individual-subtitle')
			).not.toBeInTheDocument();
		});

		it('links an anonymous individual by their id, not by the generic label', () => {
			renderTimeline({
				items: [
					{
						...INDIVIDUAL_ITEM,
						individualId: 'e484348e-anon',
						individualName: 'Anonymous User',
						isAnonymous: true
					}
				]
			});

			expect(screen.getByText(/^anonymous user$/i).closest('a')).toBeNull();
			expect(screen.getByText('e484348e-anon').closest('a')).toHaveAttribute(
				'href',
				INDIVIDUAL_ITEM.individualUrl
			);
		});

		it('shows the job title on its own line when the session carries one', () => {
			renderTimeline({
				items: [{...INDIVIDUAL_ITEM, jobTitle: 'Plant Manager'}]
			});

			expect(screen.getByText('Plant Manager')).toBeInTheDocument();
			expect(screen.queryByText('ind-1')).toBeNull();
		});

		it('shows no data for a known individual without name or id', () => {
			const {container} = renderTimeline({
				items: [{...INDIVIDUAL_ITEM, individualName: ''}]
			});

			expect(
				container.querySelector('.individual-title .text-secondary')
			).toHaveTextContent('–');
		});

		it('is not expandable', () => {
			const {container} = renderTimeline({items: [INDIVIDUAL_ITEM]});

			expect(
				container.querySelector('.individual-row .row-main')
			).not.toBeInTheDocument();
			expect(
				container.querySelector('.individual-row .angle-icon')
			).not.toBeInTheDocument();
		});
	});

	describe('session row', () => {
		const SESSION_ITEM = {
			applicationId: 'Page',
			attributes: {userAgent: 'Mozilla/5.0'},
			browserName: 'Firefox',
			device: 'Desktop',
			endTime: '2026-07-16T11:00:00.000Z',
			nestedItems: [],
			session: true,
			time: '2026-07-16T10:00:00.000Z',
			totalEvents: 2,
			userAgent: 'Mozilla/5.0'
		};

		it('shows the session time range', () => {
			renderTimeline({items: [SESSION_ITEM]});

			expect(
				screen.getByText('Session: 10:00 AM - 11:00 AM')
			).toBeInTheDocument();
		});

		it('reads device, data source, then event count across its details', () => {
			const {container} = renderTimeline({items: [SESSION_ITEM]});

			const details = Array.from(
				container.querySelector('.session-row .row-details').children
			);

			expect(details.map((detail) => detail.className)).toEqual([
				expect.stringContaining('device-icon'),
				expect.stringContaining('data-source-label'),
				expect.stringContaining('event-count-pill')
			]);
			expect(details[2]).toHaveTextContent('2');
		});

		it('shows 0 in the event count of a session without events', () => {
			const {container} = renderTimeline({
				items: [{...SESSION_ITEM, totalEvents: 0}]
			});

			expect(
				container.querySelector('.session-row .event-count-pill')
			).toHaveTextContent('0');
		});

		it('shows missing payload values as no data and zero values as 0', () => {
			const {container} = renderTimeline({
				items: [
					{
						...SESSION_ITEM,
						attributes: {
							...SESSION_ITEM.attributes,
							languageId: null,
							screenWidth: 0
						}
					}
				]
			});

			fireEvent.click(
				container.querySelector('.session-row .payload-button')
			);

			const languageIdRow = screen.getByText('languageId').closest('tr');
			const screenWidthRow = screen.getByText('screenWidth').closest('tr');

			expect(
				languageIdRow.querySelector('.text-secondary')
			).toHaveTextContent('–');
			expect(screenWidthRow).toHaveTextContent('0');
			expect(screenWidthRow.querySelector('.text-secondary')).toBeNull();
		});

		it('shows "in progress" when the session has no end time', () => {
			renderTimeline({items: [{...SESSION_ITEM, endTime: undefined}]});

			expect(
				screen.getByText('Session: 10:00 AM - in progress')
			).toBeInTheDocument();
		});

		it('shows "no timestamps" for a webhook session', () => {
			renderTimeline({items: [{...SESSION_ITEM, noTimestamps: true}]});

			expect(
				screen.getByText('Session: 10:00 AM - no timestamps')
			).toBeInTheDocument();
		});

		it('reveals its own attributes under the session attributes title when expanded', () => {
			const {container} = renderTimeline({items: [SESSION_ITEM]});

			expect(
				container.querySelector('.attributes-payload')
			).not.toBeInTheDocument();

			fireEvent.click(
				container.querySelector('.session-row .payload-button')
			);

			expect(
				container.querySelector('.payload-table-title')
			).toHaveTextContent(/session attributes/i);
			expect(
				container.querySelector('.attributes-payload')
			).toHaveTextContent('Mozilla/5.0');
		});

		it('does not expand when the row itself is clicked', () => {
			const {container} = renderTimeline({items: [SESSION_ITEM]});

			fireEvent.click(container.querySelector('.session-row .row-main'));

			expect(
				container.querySelector('.attributes-payload')
			).not.toBeInTheDocument();
		});

		it('always shows its pages, without needing to expand', () => {
			renderTimeline({
				items: [
					{
						...SESSION_ITEM,
						nestedItems: [
							{
								descriptionUrl: undefined,
								nestedItems: [],
								pageGroup: true,
								subtitle: 'https://liferay.com/home',
								time: '2026-07-16T10:05:00.000Z',
								title: 'Home',
								totalEvents: 1
							}
						]
					}
				]
			});

			expect(screen.getByText(/^home$/i)).toBeInTheDocument();
		});

		it('should display the "DXP" label for a Liferay DXP data source', () => {
			renderTimeline({
				items: [{...SESSION_ITEM, applicationId: 'WebContent'}]
			});

			expect(screen.getByText(/^dxp$/i)).toBeInTheDocument();
		});

		it('should display the application id label for a webhook data source', () => {
			renderTimeline({
				items: [
					{
						...SESSION_ITEM,
						applicationId: 'HubSpot',
						userAgent: 'HubSpot Webhook'
					}
				]
			});

			expect(screen.getByText(/^hubspot$/i)).toBeInTheDocument();
			expect(screen.queryByText(/^dxp$/i)).not.toBeInTheDocument();
		});

		it('shows the became known label for the session the individual was identified in', () => {
			renderTimeline({items: [{...SESSION_ITEM, becameKnown: true}]});

			expect(screen.getByText(/^became known$/i)).toBeInTheDocument();
		});

		it('hides the became known label for every other session', () => {
			renderTimeline({items: [SESSION_ITEM]});

			expect(screen.queryByText(/^became known$/i)).not.toBeInTheDocument();
		});

		it('lays the became known icon out beside its text', () => {
			renderTimeline({items: [{...SESSION_ITEM, becameKnown: true}]});

			const label = screen.getByText(/^became known$/i).closest('.label');

			expect(
				label.querySelector('.label-item-before .lexicon-icon')
			).toBeInTheDocument();
		});

		it('hides the data source label when the workspace is not on the LDP plan', () => {
			renderTimeline({
				items: [{...SESSION_ITEM, applicationId: 'WebContent'}],
				ldpEnabled: false
			});

			expect(screen.queryByText(/^dxp$/i)).not.toBeInTheDocument();
		});
	});

	describe('page group row', () => {
		const PAGE_ITEM = {
			descriptionUrl: '/workspace/liferay.com/1/sites/touchpoints',
			nestedItems: [],
			pageGroup: true,
			subtitle: 'https://liferay.com/home',
			time: '2026-07-16T10:00:00.000Z',
			title: 'Home',
			totalEvents: 2
		};

		it('renders the page title as a link to its dashboard when a descriptionUrl is provided', () => {
			renderTimeline({items: [PAGE_ITEM]});

			expect(screen.getByText(/^home$/i).closest('a')).toHaveAttribute(
				'href',
				PAGE_ITEM.descriptionUrl
			);
		});

		it('renders the page title as plain text when there is no descriptionUrl', () => {
			renderTimeline({items: [{...PAGE_ITEM, descriptionUrl: undefined}]});

			expect(screen.getByText(/^home$/i).closest('a')).toBeNull();
		});

		it('renders the page url as an external link', () => {
			renderTimeline({items: [PAGE_ITEM]});

			expect(screen.getByText(PAGE_ITEM.subtitle).closest('a')).toHaveAttribute(
				'href',
				PAGE_ITEM.subtitle
			);
		});

		it('shows the event count for the page', () => {
			renderTimeline({items: [PAGE_ITEM]});

			expect(screen.getByText('2')).toBeInTheDocument();
		});

		it('reveals its own events when expanded', () => {
			const {container} = renderTimeline({
				items: [
					{
						...PAGE_ITEM,
						nestedItems: [
							{
								attributes: {},
								description: undefined,
								descriptionUrl: undefined,
								subtitle: undefined,
								time: '2026-07-16T10:01:00.000Z',
								title: 'pageViewed'
							}
						]
					}
				]
			});

			expect(screen.queryByText('pageViewed')).not.toBeInTheDocument();

			fireEvent.click(container.querySelector('.page-row .row-main'));

			expect(screen.getByText('pageViewed')).toBeInTheDocument();
		});

		it('does not show the experience label when the page carries no experience data', () => {
			renderTimeline({items: [PAGE_ITEM]});

			expect(screen.queryByText(/^experience$/i)).not.toBeInTheDocument();
		});

		it('does not show the experience label when experienceNames is empty', () => {
			renderTimeline({items: [{...PAGE_ITEM, experienceNames: []}]});

			expect(screen.queryByText(/^experience$/i)).not.toBeInTheDocument();
		});

		it('shows the experience label when the page was served by a non-default experience', () => {
			renderTimeline({
				items: [
					{...PAGE_ITEM, experienceNames: ['Q3 Promo Experience']}
				]
			});

			expect(screen.getByText(/^experience$/i)).toBeInTheDocument();
		});

		it('names the experience in the label\'s tooltip', () => {
			renderTimeline({
				items: [
					{...PAGE_ITEM, experienceNames: ['Q3 Promo Experience']}
				]
			});

			expect(
				screen.getByText(/^experience$/i).closest('.experience-label-root')
			).toHaveAttribute('title', 'Q3 Promo Experience');
		});

		it('lists every distinct experience in the tooltip, one per line', () => {
			renderTimeline({
				items: [
					{
						...PAGE_ITEM,
						experienceNames: [
							'Q3 Promo Experience',
							'Winter Sale Experience'
						]
					}
				]
			});

			expect(
				screen.getByText(/^experience$/i).closest('.experience-label-root')
			).toHaveAttribute(
				'title',
				'Q3 Promo Experience\nWinter Sale Experience'
			);
		});

		it('shows the experience label alongside the event count, not on a nested event', () => {
			const {container} = renderTimeline({
				items: [
					{...PAGE_ITEM, experienceNames: ['Q3 Promo Experience']}
				]
			});

			expect(
				container.querySelector('.row-metrics .event-count-pill')
			).toBeInTheDocument();
			expect(
				container.querySelector('.row-metrics .experience-label')
			).toBeInTheDocument();
		});
	});

	describe('event row', () => {
		const EVENT_ITEM = {
			attributes: {applicationId: 'HubSpot', eventId: 'emailViewed'},
			description: 'Liferay: Digital experience software',
			descriptionUrl: '/workspace/liferay.com/1/assets/blogs/1',
			subtitle: 'https://hubspot.com',
			time: '2026-07-16T10:00:00.000Z',
			title: 'emailViewed'
		};

		it('shows the event name and time', () => {
			renderTimeline({items: [EVENT_ITEM]});

			expect(screen.getByText('emailViewed')).toBeInTheDocument();
			expect(screen.getByText('10:00 AM')).toBeInTheDocument();
		});

		it('renders the description as a link when a descriptionUrl is provided', () => {
			renderTimeline({items: [EVENT_ITEM]});

			expect(
				screen.getByText(EVENT_ITEM.description).closest('a')
			).toHaveAttribute('href', EVENT_ITEM.descriptionUrl);
		});

		it('renders the event\'s own subtitle as an external link', () => {
			renderTimeline({items: [EVENT_ITEM]});

			expect(screen.getByText(EVENT_ITEM.subtitle).closest('a')).toHaveAttribute(
				'href',
				EVENT_ITEM.subtitle
			);
		});

		it('shows the data source label of an event with a source', () => {
			const {container} = renderTimeline({
				items: [{...EVENT_ITEM, source: 'Marketo'}]
			});

			expect(
				container.querySelector('.event-row .data-source-label')
			).toHaveTextContent(/^marketo$/i);
		});

		it('shows no data source label for an event without a source', () => {
			const {container} = renderTimeline({items: [EVENT_ITEM]});

			expect(
				container.querySelector('.event-row .data-source-label')
			).not.toBeInTheDocument();
		});

		it('shows its icon on a sticker', () => {
			const {container} = renderTimeline({items: [EVENT_ITEM]});

			expect(
				container.querySelector('.event-row .event-sticker .row-icon')
			).toBeInTheDocument();
		});

		it('does not expand when the row itself is clicked', () => {
			const {container} = renderTimeline({items: [EVENT_ITEM]});

			fireEvent.click(container.querySelector('.event-row .row-main'));

			expect(
				container.querySelector('.attributes-payload')
			).not.toBeInTheDocument();
		});

		it('reveals its own raw attributes when expanded', () => {
			const {container} = renderTimeline({items: [EVENT_ITEM]});

			expect(
				container.querySelector('.attributes-payload')
			).not.toBeInTheDocument();

			fireEvent.click(
				container.querySelector('.event-row .payload-button')
			);

			expect(
				container.querySelector('.attributes-payload')
			).toHaveTextContent(/hubspot/i);
		});

		it('lays the attributes out as a property and value table', () => {
			const {container} = renderTimeline({items: [EVENT_ITEM]});

			fireEvent.click(
				container.querySelector('.event-row .payload-button')
			);

			expect(screen.getByText(/^property$/i)).toBeInTheDocument();
			expect(screen.getByText(/^value$/i)).toBeInTheDocument();

			expect(
				screen.getByText('applicationId').closest('tr')
			).toHaveTextContent(/hubspot/i);
		});

		it('shows the acquisition parameters in a table of their own', () => {
			const {container} = renderTimeline({
				items: [
					{
						...EVENT_ITEM,
						attributes: {
							...EVENT_ITEM.attributes,
							acquisitionProperties: {utm_medium: 'email'}
						}
					}
				]
			});

			fireEvent.click(
				container.querySelector('.event-row .payload-button')
			);

			const [attributesTable, utmTable] =
				container.querySelectorAll('.payload-table');

			expect(attributesTable).toHaveTextContent(/event attributes/i);
			expect(attributesTable).not.toHaveTextContent('utm_medium');

			expect(utmTable).toHaveTextContent(/utm parameters/i);
			expect(
				screen.getByText('utm_medium').closest('tr')
			).toHaveTextContent('email');
		});

		describe('campaign', () => {
			const CAMPAIGN_URL =
				'/workspace/23/456/campaigns/6beeaea355642c82e8bb7f9c049f58e8';

			const expandCampaignEvent = () => {
				const {container} = renderTimeline({
					items: [
						{
							...EVENT_ITEM,
							attributes: {
								...EVENT_ITEM.attributes,
								acquisitionProperties: {utm_medium: 'email'},
								campaign: {
									campaignName: 'Spring Compactor Promo 2026',
									campaignUrl: CAMPAIGN_URL
								}
							}
						}
					]
				});

				fireEvent.click(
					container.querySelector('.event-row .payload-button')
				);

				return container;
			};

			it('shows the campaign in a table between the attributes and the utm parameters', () => {
				const container = expandCampaignEvent();

				expect(
					Array.from(
						container.querySelectorAll('.payload-table-title'),
						(title) => title.textContent
					)
				).toEqual(['Event Attributes', 'Campaign', 'UTM Parameters']);
			});

			it('links the campaign name to the campaign page', () => {
				expandCampaignEvent();

				expect(
					screen.getByRole('link', {
						name: 'Spring Compactor Promo 2026'
					})
				).toHaveAttribute('href', CAMPAIGN_URL);
			});

			it('shows no campaign table for an event without a campaign', () => {
				const container = expandFirstEvent();

				expect(
					Array.from(
						container.querySelectorAll('.payload-table-title'),
						(title) => title.textContent
					)
				).toEqual(['Event Attributes']);
			});

			it('shows the campaign as its own key in the code view', () => {
				const container = expandCampaignEvent();

				fireEvent.click(screen.getByText(/^code$/i));

				expect(
					JSON.parse(
						container.querySelector('.payload-code').textContent
					).campaign
				).toEqual({
					campaignName: 'Spring Compactor Promo 2026',
					campaignUrl: CAMPAIGN_URL
				});
			});
		});

		const expandFirstEvent = () => {
			const {container} = renderTimeline({items: [EVENT_ITEM]});

			fireEvent.click(
				container.querySelector('.event-row .payload-button')
			);

			return container;
		};

		describe('payload views', () => {
			it('titles the payload and offers a table and a code view', () => {
				expandFirstEvent();

				expect(screen.getByText(/^details$/i)).toBeInTheDocument();
				expect(screen.getByText(/^table$/i)).toBeInTheDocument();
				expect(screen.getByText(/^code$/i)).toBeInTheDocument();
			});

			it('shows the tables first', () => {
				const container = expandFirstEvent();

				expect(container.querySelector('.payload-table')).toBeInTheDocument();
				expect(container.querySelector('.payload-code')).not.toBeInTheDocument();
			});

			it('shows the raw payload once code is chosen', () => {
				const container = expandFirstEvent();

				fireEvent.click(screen.getByText(/^code$/i));

				expect(container.querySelector('.payload-code')).toHaveTextContent(
					'"applicationId": "HubSpot"'
				);
				expect(container.querySelector('.payload-table')).not.toBeInTheDocument();
			});

			it('returns to the tables once table is chosen again', () => {
				const container = expandFirstEvent();

				fireEvent.click(screen.getByText(/^code$/i));
				fireEvent.click(screen.getByText(/^table$/i));

				expect(container.querySelector('.payload-table')).toBeInTheDocument();
				expect(container.querySelector('.payload-code')).not.toBeInTheDocument();
			});

			it('offers no copy button while the tables are showing', () => {
				const container = expandFirstEvent();

				expect(
					container.querySelector('.payload-copy')
				).not.toBeInTheDocument();
			});

			it('offers a copy button carrying the raw payload in the code view', () => {
				const container = expandFirstEvent();

				fireEvent.click(screen.getByText(/^code$/i));

				expect(container.querySelector('.payload-copy')).toHaveAttribute(
					'data-clipboard-text',
					JSON.stringify(EVENT_ITEM.attributes, null, 2)
				);
			});

			it('names the copy button after what it copies', () => {
				const container = expandFirstEvent();

				fireEvent.click(screen.getByText(/^code$/i));

				const copy = container.querySelector('.payload-copy');

				expect(copy).toHaveAttribute('aria-label', 'Copy Details');
				expect(copy).toHaveAttribute('title', 'Copy Details');
			});

			it('keeps the chosen view to the row it was chosen on', () => {
				const {container} = renderTimeline({
					items: [EVENT_ITEM, {...EVENT_ITEM, title: 'emailClicked'}]
				});

				const [firstRow, secondRow] = container.querySelectorAll('.event-row');

				fireEvent.click(firstRow.querySelector('.payload-button'));
				fireEvent.click(secondRow.querySelector('.payload-button'));

				fireEvent.click(within(firstRow).getByText(/^code$/i));

				expect(firstRow.querySelector('.payload-code')).toBeInTheDocument();
				expect(secondRow.querySelector('.payload-code')).not.toBeInTheDocument();
				expect(secondRow.querySelector('.payload-table')).toBeInTheDocument();
			});
		});
	});
});
