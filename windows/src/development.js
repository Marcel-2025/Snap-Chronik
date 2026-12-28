// Entwicklungs-Helfer für Pro-Tests.
// - Entwicklung aus dem Quellcode: `npm run start:premium` (SC_PREMIUM_DEV=1, nur unpaketiert).
// - Test-Build (`BUILD_TEST.bat`, electron-builder.test.json): package.json bekommt beim Bauen
//   "scTestBuild": true. Nur dann gibt es in den Einstellungen den Schalter „Pro zum Testen freischalten“.
// - Release/Store-Builds (package.json, electron-builder.msix.json) haben dieses Feld nie → kein Schalter, keine Freischaltung.
const DEV_OWNED = ['mc_lifetime', 'mc_pack_alle', 'mc_pack_retro', 'mc_pack_neon', 'mc_pack_natur'];

function isPackagedApp(app) {
  return !!(app && app.isPackaged);
}

function isTestBuild(pkg) {
  return !!(pkg && pkg.scTestBuild === true);
}

function premiumDevOwned(app, env, opts) {
  const o = opts || {};
  if (o.testBuild === true && o.devPro === true) return DEV_OWNED.slice();
  if (isPackagedApp(app) || !env || env.SC_PREMIUM_DEV !== '1') return [];
  return DEV_OWNED.slice();
}

function storeTestEnabled(app, env) {
  return !isPackagedApp(app) && !!env && env.SC_STORE_TEST === '1';
}

module.exports = { DEV_OWNED, isPackagedApp, isTestBuild, premiumDevOwned, storeTestEnabled };
