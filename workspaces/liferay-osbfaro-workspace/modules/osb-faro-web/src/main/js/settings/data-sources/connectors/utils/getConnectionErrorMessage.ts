import {ConnectionErrorCategory} from './types';

export const getConnectionErrorMessage = (
	connectionErrorCategory?: ConnectionErrorCategory
): string => {
	switch (connectionErrorCategory) {
		case ConnectionErrorCategory.ApiLimitReached:
			return Liferay.Language.get(
				'the-api-limit-of-this-tool-has-been-reached.-try-again-later'
			);
		case ConnectionErrorCategory.MissingPermissions:
			return Liferay.Language.get(
				'the-connected-account-is-missing-permissions-this-data-source-needs.-check-its-permissions-and-try-again'
			);
		case ConnectionErrorCategory.SignInExpiredOrRevoked:
			return Liferay.Language.get(
				'the-credentials-are-invalid-or-have-expired.-verify-your-credentials-and-try-again'
			);
		case ConnectionErrorCategory.ToolUnreachable:
			return Liferay.Language.get(
				'the-tool-could-not-be-reached.-check-the-connection-details-and-try-again'
			);
		default:
			return Liferay.Language.get(
				'the-connection-could-not-be-established.-try-again.-if-the-problem-persists,-please-contact-support'
			);
	}
};
