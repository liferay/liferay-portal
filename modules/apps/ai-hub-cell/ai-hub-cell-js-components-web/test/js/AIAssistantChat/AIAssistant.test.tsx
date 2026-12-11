/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render} from '@liferay/frontend-js-react-web';
import {fireEvent, render as renderTL, screen} from '@testing-library/react';
import React from 'react';

import '@testing-library/jest-dom';

import AIAssistant, {
	close,
	getDefaultCommand,
	getDefaultCommandKey,
	getState,
	open,
	registerDefaultCommand,
	releaseHost,
	setExpanded,
	subscribe,
	unregisterDefaultCommand,
} from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/AIAssistant';
import AIAssistantTriggerButton from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/AIAssistantTriggerButton';

jest.mock('@liferay/frontend-js-react-web', () => ({
	render: jest.fn(),
}));

const HOST_SELECTOR = '#ai-assistant-host-root';

function hostCount() {
	return document.querySelectorAll(HOST_SELECTOR).length;
}

function command(triggerId: string) {
	return {instructionDefinitionScope: 'cms', triggerId};
}

afterEach(() => {
	close();
});

describe('AIAssistant single-host invariants', () => {
	it('mounts exactly one host, no matter how many opens', () => {
		expect(hostCount()).toBe(0);

		open(command('a'));
		open(command('b'));
		open(command('c'));

		expect(hostCount()).toBe(1);
		expect(render).toHaveBeenCalledTimes(1);
	});

	it('opening another trigger replaces the active one (never two open)', () => {
		open(command('a'));

		expect(getState().command?.triggerId).toBe('a');

		open(command('b'));

		expect(getState().command?.triggerId).toBe('b');
	});

	it('remounts the host after an SPA navigation unmounts it', () => {
		open(command('a'));

		expect(render).toHaveBeenCalledTimes(1);

		releaseHost();

		expect(getState().command).toBeNull();

		open(command('b'));

		expect(hostCount()).toBe(1);
		expect(render).toHaveBeenCalledTimes(2);
		expect(getState().command?.triggerId).toBe('b');
	});

	it('close clears the command', () => {
		open(command('a'));

		expect(getState().command).not.toBeNull();

		close();

		expect(getState().command).toBeNull();
	});

	it('routes the public aiAssistant:command event to the one host', () => {
		const [, handler] =
			(Liferay.on as jest.Mock).mock.calls.find(
				([event]) => event === 'aiAssistant:command'
			) ?? [];

		expect(handler).toBeDefined();

		handler(command('from-event'));

		expect(getState().command?.triggerId).toBe('from-event');
		expect(hostCount()).toBe(1);
	});

	it('exposes a stable default controller API', () => {
		expect(typeof AIAssistant.open).toBe('function');
		expect(typeof AIAssistant.close).toBe('function');
		expect(typeof AIAssistant.subscribe).toBe('function');
	});
});

describe('AIAssistantTriggerButton', () => {
	it('anchors the assistant to the anchorId element when it is on the page', () => {
		const anchor = document.createElement('div');

		anchor.id = 'toolbar-anchor';

		document.body.appendChild(anchor);

		renderTL(
			<AIAssistantTriggerButton
				anchorId="toolbar-anchor"
				instructionDefinitionScope="cms"
				label="Generate"
				triggerId="generate"
			/>
		);

		fireEvent.click(screen.getByRole('button', {name: 'Generate'}));

		expect(getState().command?.anchorId).toBe('toolbar-anchor');
		expect(getState().command?.triggerId).toBe('generate');

		anchor.remove();
	});

	it('anchors the assistant to itself when the anchorId element is absent', () => {
		renderTL(
			<AIAssistantTriggerButton
				anchorId="missing-anchor"
				instructionDefinitionScope="cms"
				label="Generate"
				triggerId="generate"
			/>
		);

		fireEvent.click(screen.getByRole('button', {name: 'Generate'}));

		expect(getState().command?.anchorId).toBe('generate');
	});

	it('invokes onOpen when opening but not when toggling closed', () => {
		const onOpen = jest.fn();

		renderTL(
			<AIAssistantTriggerButton
				instructionDefinitionScope="cms"
				label="Generate"
				onOpen={onOpen}
				triggerId="generate"
			/>
		);

		const trigger = screen.getByRole('button', {name: 'Generate'});

		fireEvent.click(trigger);

		expect(onOpen).toHaveBeenCalledTimes(1);
		expect(getState().command?.triggerId).toBe('generate');

		fireEvent.click(trigger);

		expect(onOpen).toHaveBeenCalledTimes(1);
		expect(getState().command).toBeNull();
	});

	it('marks only the trigger that is driving the host as expanded', () => {
		renderTL(
			<>
				<AIAssistantTriggerButton
					instructionDefinitionScope="cms"
					label="Toolbar"
					triggerId="toolbar"
				/>
				<AIAssistantTriggerButton
					instructionDefinitionScope="cms"
					label="Attachment"
					triggerId="attachment"
				/>
			</>
		);

		const toolbar = screen.getByRole('button', {name: 'Toolbar'});
		const attachment = screen.getByRole('button', {name: 'Attachment'});

		expect(toolbar).toHaveAttribute('aria-expanded', 'false');

		fireEvent.click(toolbar);

		expect(toolbar).toHaveAttribute('aria-expanded', 'true');
		expect(attachment).toHaveAttribute('aria-expanded', 'false');

		fireEvent.click(attachment);

		expect(toolbar).toHaveAttribute('aria-expanded', 'false');
		expect(attachment).toHaveAttribute('aria-expanded', 'true');

		fireEvent.click(attachment);

		expect(attachment).toHaveAttribute('aria-expanded', 'false');
		expect(getState().command).toBeNull();
	});

	it('remembers the expanded choice for a trigger with a default', () => {
		open({...command('page-editor'), defaultExpanded: true});

		expect(getState().expanded).toBe(true);

		setExpanded(false);
		close();
		open({...command('page-editor'), defaultExpanded: true});

		expect(getState().expanded).toBe(false);
	});

	it('does not remember the expanded choice for a trigger without a default', () => {
		open(command('toolbar'));
		setExpanded(true);
		close();
		open(command('toolbar'));

		expect(getState().expanded).toBe(false);
	});
});

describe('AIAssistant default commands', () => {
	afterEach(() => {
		unregisterDefaultCommand('first');
		unregisterDefaultCommand('second');
	});

	it('falls back to the previous command after unregistering the latest', () => {
		registerDefaultCommand(command('first'));
		registerDefaultCommand(command('second'));

		unregisterDefaultCommand('second');

		expect(getDefaultCommand()?.triggerId).toBe('first');
	});

	it('has no default command until one is registered', () => {
		expect(getDefaultCommand()).toBeNull();
	});

	it('notifies subscribers when the default command changes', () => {
		const listener = jest.fn();

		const unsubscribe = subscribe(listener);

		registerDefaultCommand(command('first'));

		expect(listener).toHaveBeenCalledTimes(1);
		expect(getDefaultCommandKey()).toBe('first');

		registerDefaultCommand({...command('first'), label: 'again'} as never);

		expect(listener).toHaveBeenCalledTimes(1);

		unsubscribe();
	});

	it('prefers the command that carries a context over a later one without it', () => {
		registerDefaultCommand({
			...command('first'),
			context: {externalReferenceCode: 'erc'},
		});
		registerDefaultCommand(command('second'));

		expect(getDefaultCommand()?.triggerId).toBe('first');
	});

	it('registers the command of a mounted trigger button', () => {
		const {unmount} = renderTL(
			<AIAssistantTriggerButton
				instructionDefinitionScope="cms"
				label="Generate"
				triggerId="first"
			/>
		);

		expect(getDefaultCommand()?.instructionDefinitionScope).toBe('cms');

		unmount();

		expect(getDefaultCommand()).toBeNull();
	});

	it('returns the most recently registered default command', () => {
		registerDefaultCommand(command('first'));
		registerDefaultCommand(command('second'));

		expect(getDefaultCommand()?.triggerId).toBe('second');
	});
});
