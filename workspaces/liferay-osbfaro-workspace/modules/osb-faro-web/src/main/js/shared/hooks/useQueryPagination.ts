import {createOrderIOMap, paginationDefaults} from 'shared/util/pagination';
import {FilterByType, Pagination} from 'shared/types';
import {Map, OrderedMap, Set} from 'immutable';
import {OrderParams} from 'shared/util/records';
import {pick} from 'lodash';
import {setUriFilterValues, setUriQueryValues} from 'shared/util/url';
import {useEffect, useRef} from 'react';
import {usePageConfig} from 'shared/context/pageConfig';
import {useStatefulPagination} from 'shared/hooks/useStatefulPagination';

const {
	delta: defaultDelta,
	filterBy: defaultFilterBy,
	page: defaultPage,
	query: defaultQuery,
} = paginationDefaults;

type QueryPaginationParams = {
	filterFields?: string[];
	initialDelta?: number;
	initialFilterBy?: FilterByType;
	initialOrderIOMap?: OrderedMap<string, OrderParams>;
	initialPage?: number;
	initialQuery?: string;
};

export const useQueryPagination = ({
	filterFields,
	initialDelta = defaultDelta,
	initialFilterBy = defaultFilterBy,
	initialOrderIOMap,
	initialPage = defaultPage,
	initialQuery = defaultQuery,
}: QueryPaginationParams): Pagination & {
	onDeltaChange: (delta: number) => void;
	onFilterByChange: (filterBy: FilterByType) => void;
	onOrderIOMapChange: (orderIOMap: OrderedMap<string, OrderParams>) => void;
	onPageChange: (page: number) => void;
	onQueryChange: (query: string) => void;
} => {
	const {
		params: {
			delta = initialDelta,
			field,
			page = initialPage,
			query = initialQuery,
			sortOrder,
			...otherParams
		},
	} = usePageConfig();

	const getFilterByFromFields = (): FilterByType => {
		const filterProps = pick(otherParams, filterFields as string[]);

		return Map(
			Object.keys(filterProps).reduce<{[key: string]: Set<string>}>(
				(acc, currentKey) => {
					const filterValues = filterProps[currentKey] as string;

					acc[currentKey] = filterValues
						? Set(filterValues.split(','))
						: Set();

					return acc;
				},
				{}
			)
		);
	};

	let orderIOMap = initialOrderIOMap ?? OrderedMap<string, OrderParams>();

	if (field && sortOrder) {
		orderIOMap = createOrderIOMap(field, sortOrder);
	}

	let filterBy = initialFilterBy;

	if (filterFields) {
		filterBy = getFilterByFromFields();
	}

	const pagination = useStatefulPagination(undefined, {
		initialDelta: parseInt(delta as string),
		initialFilterBy: filterBy,
		initialOrderIOMap: orderIOMap,
		initialPage: parseInt(page as string),
		initialQuery: query as string,
	});

	const hasFilterFields = Boolean(filterFields);

	const mountedRef = useRef(false);

	// Keep the URL in sync without navigating, so a change does not render
	// the page again and lose the state of the screen, like its selection.

	useEffect(() => {
		if (!mountedRef.current) {
			mountedRef.current = true;

			return;
		}

		const orderParams = pagination.orderIOMap.first() as
			| OrderParams
			| undefined;

		let url = setUriQueryValues({
			delta: pagination.delta,
			field: orderParams?.field,
			page: pagination.page,
			query: pagination.query || null,
			sortOrder: orderParams?.sortOrder,
		});

		if (hasFilterFields && pagination.filterBy) {
			url = setUriFilterValues(
				pagination.filterBy as unknown as Parameters<
					typeof setUriFilterValues
				>[0],
				url
			);
		}

		window.history.replaceState(window.history.state, '', url);
	}, [
		hasFilterFields,
		pagination.delta,
		pagination.filterBy,
		pagination.orderIOMap,
		pagination.page,
		pagination.query,
	]);

	return {
		delta: pagination.delta,
		filterBy: pagination.filterBy,
		onDeltaChange: pagination.onDeltaChange,
		onFilterByChange: pagination.onFilterByChange,
		onOrderIOMapChange: pagination.onOrderIOMapChange,
		onPageChange: pagination.onPageChange,
		onQueryChange: pagination.onQueryChange,
		orderIOMap: pagination.orderIOMap,
		page: pagination.page,
		query: pagination.query,
	};
};
