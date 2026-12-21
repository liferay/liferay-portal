import React from 'react';
import {createOrderIOMap, getSortFromOrderIOMap} from 'shared/util/pagination';
import {act, render} from '@testing-library/react';
import {useQueryPagination} from 'shared/hooks/useQueryPagination';
import {WorkspacePage} from 'test/mock-page-context';

const DefaultComponent = ({delta, orderIOMap, page, query}) => {
	const {column, type} = getSortFromOrderIOMap(orderIOMap);

	return (
		<>
			{`delta: ${delta}`}

			{`field: ${column}`}

			{`sortOrder: ${type}`}

			{`page: ${page}`}

			{`query: ${query}`}
		</>
	);
};
const WrapperComponent = ({children, params}) => (
	<WorkspacePage params={params}>{children}</WorkspacePage>
);

describe('useQueryPagination', () => {
	it('should return initial values', () => {
		const TestComponent = () => {
			const queryPaginationParams = useQueryPagination({
				initialDelta: 6,
				initialOrderIOMap: createOrderIOMap('initial orderIOMap'),
				initialPage: 13,
				initialQuery: 'initial query',
			});

			return <DefaultComponent {...queryPaginationParams} />;
		};

		const {container} = render(
			<WrapperComponent>
				<TestComponent />
			</WrapperComponent>
		);

		jest.runAllTimers();

		expect(container).toMatchSnapshot();
	});

	it('should return pagination params from query params values', () => {
		const TestComponent = () => {
			const queryPaginationParams = useQueryPagination({
				initialDelta: 6,
				initialOrderIOMap: createOrderIOMap('initial orderIOMap'),
				initialPage: 13,
				initialQuery: 'initial query',
			});

			return <DefaultComponent {...queryPaginationParams} />;
		};

		const {container} = render(
			<WrapperComponent
				params={{
					delta: '5',
					field: 'name',
					page: '1',
					query: 'meow',
					sortOrder: 'DESC',
				}}
			>
				<TestComponent />
			</WrapperComponent>
		);

		jest.runAllTimers();

		expect(container).toMatchSnapshot();
	});

	it('updates the pagination and the URL without navigating', () => {
		let pagination;

		const TestComponent = () => {
			pagination = useQueryPagination({
				initialOrderIOMap: createOrderIOMap('name'),
			});

			return null;
		};

		const replaceStateSpy = jest.spyOn(window.history, 'replaceState');

		render(
			<WrapperComponent params={{page: '3'}}>
				<TestComponent />
			</WrapperComponent>
		);

		expect(replaceStateSpy).not.toHaveBeenCalled();

		act(() => {
			pagination.onQueryChange('meow');
		});

		expect(pagination.page).toBe(1);
		expect(pagination.query).toBe('meow');

		act(() => {
			pagination.onPageChange(2);
		});

		expect(pagination.page).toBe(2);
		expect(Liferay.Util.navigate).not.toHaveBeenCalled();

		const url = new URL(
			replaceStateSpy.mock.calls.at(-1)[2],
			window.location.href
		);

		expect(url.searchParams.get('page')).toBe('2');
		expect(url.searchParams.get('query')).toBe('meow');

		replaceStateSpy.mockRestore();
	});
});
