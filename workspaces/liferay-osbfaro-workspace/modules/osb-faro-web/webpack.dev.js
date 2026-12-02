const common = require('./webpack.common');
const path = require('path');
const {createOnProxyReq, createOnProxyRes} = require('./webpack.dev.proxy');
const {merge} = require('webpack-merge');
const webpack = require('webpack');

require('dotenv').config();

const TARGET = (process.env.FARO_URL || 'http://0.0.0.0:8080').replace(
	/\/$/,
	''
);

const COOKIE = process.env.FARO_COOKIE || '';

// The pages import the ES module from __liferay__, outside the public path
// that webpack-dev-middleware serves, so the dev build emits it into the public
// path and that request is rewritten to it.

const ES_MODULE_PATH = path.posix.join(
	common.publicPath,
	common.config.entry.index.filename
);

module.exports = merge(common.config, {
	devServer: {
		client: {
			overlay: false,
		},
		host: '0.0.0.0',
		port: 3000,

		proxy: [
			{
				changeOrigin: true,
				context: ['**'],
				on: {
					proxyReq: createOnProxyReq(COOKIE, TARGET),
					proxyRes: createOnProxyRes(TARGET),
				},
				selfHandleResponse: true,
				target: TARGET,
			},
		],
		setupMiddlewares: (middlewares) => {
			middlewares.unshift({
				middleware: (req, res, next) => {
					if (req.url.split('?')[0] === ES_MODULE_PATH) {
						req.url = `${common.publicPath}index.js`;
					}

					next();
				},
				name: 'osb-faro-web-es-module',
			});

			return middlewares;
		},
	},

	// Non-eval source map: React Router v7's ESM build uses `import.meta.hot`,
	// which throws "Cannot use 'import.meta' outside a module" when a module is
	// wrapped in eval() (as `eval-*` devtools do). A non-eval devtool keeps the
	// real ES module context (output.module is true) so `import.meta` is valid.

	devtool: 'cheap-module-source-map',
	entry: {
		index: {
			filename: 'index.js',
		},
	},
	mode: 'development',
	module: {
		rules: [
			{
				include: common.include,
				loader: 'liferay-lang-key-dev-loader',
				test: /\.(js|ts)x?$/,
			},
		],
	},
	output: {
		chunkFilename: '[name].[chunkhash:8].js',
		publicPath: common.PUBLIC_PATH,
	},
	plugins: [
		new webpack.DefinePlugin({
			FARO_DEV_MODE: true,
		}),
	],
});
