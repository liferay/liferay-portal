import Loading from 'shared/components/Loading';
import React, {useEffect, useRef, useState} from 'react';
import {addAlert} from 'shared/util/alerts';
import {Alert} from 'shared/types';
import {CopyInputValue} from '../CopyInputValue';
import {generateConnectorToken} from 'shared/api/connector';
import {Text} from '@clayui/core';

const MASK = '••••••••••••';

const maskToken = (token: string) => `${MASK}${token.slice(-4)}`;

interface IDataSourceTokenSectionProps {
	canManageTokens: boolean;
	groupId: string;
	type: string;
}

const DataSourceTokenSection: React.FC<IDataSourceTokenSectionProps> = ({
	canManageTokens,
	groupId,
	type,
}) => {
	const [loading, setLoading] = useState(canManageTokens);
	const [token, setToken] = useState('');

	const requested = useRef(false);

	useEffect(() => {
		if (!canManageTokens || requested.current) {
			return;
		}

		requested.current = true;

		const loadToken = async () => {
			try {
				const data = await generateConnectorToken({groupId, type});

				setToken(data?.token ?? '');
			}
			catch (error) {
				addAlert({
					alertType: Alert.Types.Error,
					message:
						(error as Error)?.message ||
						Liferay.Language.get(
							'there-was-an-error-processing-your-request.-try-again.-if-the-problem-persists,-please-contact-support'
						),
					timeout: false,
				});
			}
			finally {
				setLoading(false);
			}
		};

		loadToken();
	}, [canManageTokens, groupId, type]);

	if (!canManageTokens) {
		return (
			<Text color="secondary" size={3}>
				{Liferay.Language.get(
					'only-workspace-administrators-can-manage-api-tokens'
				)}
			</Text>
		);
	}

	if (loading) {
		return <Loading spacer />;
	}

	if (!token) {
		return null;
	}

	return (
		<CopyInputValue
			displayValue={maskToken(token)}
			title={Liferay.Language.get('api-token')}
			value={token}
		/>
	);
};

export default DataSourceTokenSection;
