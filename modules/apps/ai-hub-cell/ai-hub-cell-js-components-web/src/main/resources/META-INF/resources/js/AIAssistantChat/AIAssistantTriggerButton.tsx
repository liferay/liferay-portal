/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React, {useEffect, useId, useSyncExternalStore} from 'react';

import {
	AIAssistantOpenCommand,
	close,
	ensureHost,
	getState,
	open,
	registerDefaultCommand,
	subscribe,
	unregisterDefaultCommand,
} from './AIAssistant';
import AIAssistantTrigger from './components/AIAssistantTrigger';

type AIAssistantTriggerButtonProps = Omit<
	AIAssistantOpenCommand,
	'anchorId' | 'triggerId'
> & {
	anchorId?: string;
	className?: string;
	hideLabel?: boolean;
	label?: string;
	onOpen?: () => void;
	round?: boolean;
	size?: React.ComponentProps<typeof AIAssistantTrigger>['size'];
	triggerId?: string;
};

const AIAssistantTriggerButton: React.FC<AIAssistantTriggerButtonProps> = ({
	anchorId,
	className,
	hideLabel,
	label,
	onOpen,
	round = true,
	size,
	triggerId,
	...command
}) => {
	const generatedId = useId();
	const id = triggerId ?? generatedId;

	const {command: activeCommand} = useSyncExternalStore(subscribe, getState);
	const active = activeCommand?.triggerId === id;

	useEffect(() => {
		ensureHost();
	}, []);

	useEffect(() => {
		registerDefaultCommand({
			presentation: 'sidebar',
			...command,
			anchorId:
				anchorId && document.getElementById(anchorId) ? anchorId : id,
			triggerId: id,
		});

		return () => unregisterDefaultCommand(id);
	});

	const handleClick = () => {
		if (active) {
			close();

			return;
		}

		open({
			presentation: 'sidebar',
			...command,
			anchorId:
				anchorId && document.getElementById(anchorId) ? anchorId : id,
			triggerId: id,
		});

		onOpen?.();
	};

	return (
		<AIAssistantTrigger
			aria-controls="ai-assistant-host-root"
			aria-expanded={active}
			className={className}
			hideLabel={hideLabel}
			id={id}
			label={label}
			onClick={handleClick}
			round={round}
			size={size}
		/>
	);
};

export default AIAssistantTriggerButton;
