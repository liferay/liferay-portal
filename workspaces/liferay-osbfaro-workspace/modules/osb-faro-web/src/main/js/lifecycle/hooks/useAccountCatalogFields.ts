import * as API from 'shared/api';
import {Alert} from 'shared/types';
import {addAlert} from 'shared/util/alerts';
import {CATALOG_FIELDS_MAX_PAGE_SIZE} from 'shared/api/catalog';
import {useEffect} from 'react';
import {usePageConfig} from 'shared/context/pageConfig';
import {useRequest} from 'shared/hooks/useRequest';

export const useAccountCatalogFields = () => {
	const {groupId} = usePageConfig();

	const {
		data: catalogFields,
		error: catalogError,
		loading: catalogLoading,
		refetch: refetchCatalog,
	} = useRequest({
		dataSourceFn: API.catalog.fetchCatalogFields,
		variables: {
			capability: 'FILTER',
			groupId,
			pageSize: CATALOG_FIELDS_MAX_PAGE_SIZE,
			tableName: 'account',
		},
	});

	useEffect(() => {
		if (catalogError) {
			addAlert({
				alertType: Alert.Types.Error,
				message: Liferay.Language.get('an-unexpected-error-occurred'),
			});
		}
	}, [catalogError]);

	return {catalogError, catalogFields, catalogLoading, refetchCatalog};
};
