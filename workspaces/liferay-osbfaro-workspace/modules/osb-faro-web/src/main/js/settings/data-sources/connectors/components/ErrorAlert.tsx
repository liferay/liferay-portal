import ClayAlert from '@clayui/alert';
import React from 'react';

interface IErrorAlertProps {
	message: string;
}

export const ErrorAlert: React.FC<IErrorAlertProps> = ({message}) => (
	<ClayAlert displayType="danger" title={Liferay.Language.get('error')}>
		{message}
	</ClayAlert>
);

export default ErrorAlert;
