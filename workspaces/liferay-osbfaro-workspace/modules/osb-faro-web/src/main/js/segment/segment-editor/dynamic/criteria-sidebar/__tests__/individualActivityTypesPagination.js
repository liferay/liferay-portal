import client from 'shared/apollo/client';
import {individualActivityTypesPagination} from '../individualActivityTypesPagination';

jest.mock('shared/apollo/client', () => ({
	__esModule: true,
	default: {query: jest.fn()},
}));

describe('individualActivityTypesPagination', () => {
	afterEach(() => {
		client.query.mockReset();
	});

	describe('api', () => {
		it('should request the activity types of the channel for the given page', async () => {
			client.query.mockResolvedValueOnce({
				data: {
					individualActivityTypes: {
						individualActivityTypes: [
							{
								id: 'emailOpened',
								name: 'Open Email',
								primaryAttributeName: 'Mailing ID',
							},
						],
						total: 42,
					},
				},
			});

			const result = await individualActivityTypesPagination.api({
				channelId: '123',
				groupId: '456',
				keywords: 'open',
				page: 3,
				pageSize: 12,
			});

			expect(client.query).toHaveBeenCalledWith(
				expect.objectContaining({
					variables: {
						channelId: '123',
						keyword: 'open',
						page: 2,
						size: 12,
					},
				})
			);

			expect(result.items).toEqual([
				{
					id: 'emailOpened',
					name: 'Open Email',
					primaryAttributeName: 'Mailing ID',
				},
			]);
			expect(result.totalCount).toBe(42);
		});

		it('should resolve to an empty page when the response carries no data', async () => {
			client.query.mockResolvedValueOnce({data: undefined});

			const result = await individualActivityTypesPagination.api({
				channelId: '123',
				groupId: '456',
				page: 1,
				pageSize: 12,
			});

			expect(result).toEqual({items: [], totalCount: 0});
		});
	});

	describe('createProperty', () => {
		it('should build a Marketo activity Property from the activity type', () => {
			const property = individualActivityTypesPagination.createProperty({
				id: 'emailOpened',
				name: 'Open Email',
			});

			expect(property.label).toBe('Open Email');
			expect(property.name).toBe('emailOpened');
			expect(property.propertyKey).toBe('individual-activity');
		});
	});
});
