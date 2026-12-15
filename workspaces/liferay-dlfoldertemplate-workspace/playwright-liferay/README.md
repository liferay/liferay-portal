# Playwright

`playwright-liferay` is managed and provided by Liferay. Do not edit it.

`playwright-custom` holds this workspace's tests and customizations. Create it when needed.

## Running the Tests

Run every command from `playwright-liferay`:

```bash
yarn install
yarn install-browsers
yarn test
```

- **Reports:** Reports are written to `playwright-liferay/playwright-report` (HTML) and `playwright-liferay/test-results/TEST-playwright.xml` (JUnit).
- **Startup:** The tests start up an environment with Docker Compose when it is not already running and will shut it down when the tests finish. If an environment is already up when the tests are invoked, it will be used instead. Run `yarn start` and `yarn stop` to keep one up between runs. This only happens when `PORTAL_URL` points at `localhost` or `127.0.0.1`. For any other host, the tests run against that portal as it is.
- **Type Checking:** Run `yarn typecheck`.

## Writing Tests

Tests go in `playwright-custom/tests`. Import what Liferay provides from `playwright-liferay/core`:

- `fixtures/backendPageTest` provides `backendPage`, a second page signed in as the administrator.
- `fixtures/dataApiHelpersTest` provides `apiHelpers`, which calls the headless APIs and cleans up data after each test.
- `fixtures/featureFlagsTest` sets feature flags for the tests.
- `fixtures/loginTest` signs in before each test.
- `utils` holds helpers that wait for alerts, page loads, and elements to appear or disappear.

Combine the fixtures with `mergeTests`, as in this test in `playwright-custom/tests`:

```typescript
import {mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../playwright-liferay/core/fixtures/dataApiHelpersTest';
import {loginTest} from '../../playwright-liferay/core/fixtures/loginTest';

const test = mergeTests(loginTest(), dataApiHelpersTest());
```

## Customizing

Each of these files is optional:

- `playwright-custom/.env.local` sets `PORTAL_URL` (default: `http://localhost:8080`) and `LIFERAY_USER_PASSWORD` (default: `test`).
- `playwright-custom/env` is mounted into the portal as `/mnt/liferay/files`. Put files such as `portal-ext.properties` here.
- `playwright-custom/package.json` declares extra dependencies, which `yarn install` installs. Do not list `@playwright/test`. Playwright stops every test run when the tests load a second copy.
- `playwright-custom/playwright.config.ts` overrides `playwright-liferay/playwright.config.ts`, so list only the settings you change. Each setting merges with Liferay's according to its type:

	- An array, such as `reporter`, replaces Liferay's array.
	- A single value, such as `timeout`, replaces Liferay's value.
	- An object, such as `use`, keeps Liferay's settings and adds or replaces only the ones you list.

	For example:

	```typescript
	import {defineConfig} from '@playwright/test';

	export default defineConfig({

		// Liferay's HTML, JUnit, and list reporters no longer run.

		reporter: [['dot']],

		// Liferay's 90 second timeout no longer applies.

		timeout: 120 * 1000,

		// Liferay's baseURL, screenshot, and trace settings still apply.

		use: {
			video: 'retain-on-failure',
		},
	});
	```