
;(function (config) {
    const webpack = require('webpack');

    // 1) Salida como módulo ES
    config.experiments = Object.assign({}, config.experiments, { outputModule: true });
    config.output = Object.assign({}, config.output, { module: true, chunkFormat: 'module' });
    delete config.output.libraryTarget;
    delete config.output.globalObject;
    config.output.library = { type: 'module' };

    // 2) Quitar todo lo que use eval()
    const usaEval = (p) => p && (
        p instanceof webpack.EvalSourceMapDevToolPlugin ||
        p instanceof webpack.EvalDevToolModulePlugin ||
        /^Eval/.test((p.constructor && p.constructor.name) || '')
    );
    const habiaEval = (config.plugins || []).some(usaEval) || /eval/.test(String(config.devtool));
    config.plugins = (config.plugins || []).filter((p) => !usaEval(p));
    if (/eval/.test(String(config.devtool))) config.devtool = false;
    if (habiaEval) {
        config.devtool = false;
        config.plugins.push(new webpack.SourceMapDevToolPlugin({
            test: /\.((c|m)?js|css)($|\?)/i,
            filename: '[file].map[query]',
            module: true,
            columns: true,
            ignoreList: /NATIVE_IMPLEMENTATIONS.kt/
        }));
    }

    // 3) La recarga en caliente (HMR) no funciona con paquetes de tipo módulo
    if (config.devServer) {
        config.devServer.hot = false;
        config.devServer.liveReload = true;
    }

    console.log('[EcoVolt] webpack.config.d aplicado: salida módulo ES, sin eval');
})(config);
