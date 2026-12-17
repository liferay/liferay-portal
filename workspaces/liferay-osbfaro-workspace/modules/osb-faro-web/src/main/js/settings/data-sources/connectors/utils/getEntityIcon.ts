const ENTITY_ICONS: Record<string, string> = {
	ACCOUNT: 'briefcase',
	CAMPAIGN: 'megaphone',
	CONTACT: 'user',
	LEAD: 'user',
};

export const getEntityIcon = (entityType: string): string =>
	ENTITY_ICONS[entityType] ?? 'cards2';
