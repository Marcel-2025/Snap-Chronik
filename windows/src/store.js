// Microsoft-Store-Käufe – nur in der Store-Version (MSIX, process.windowsStore).
// Helfer resources/store/MCStore.exe (Windows.Services.Store, gleiches Protokoll wie CWStore/GXStore):
//   MCStore.exe state <hwnd>        -> { ok, products:[{token, storeId, price, title, sub}], owned:[token] }
//   MCStore.exe buy <token> <hwnd>  -> { ok, status }
// Setup/Portable: keine Käufe, der Shop zeigt den Weg zur Store-Version.
const path = require('path');
const { execFile } = require('child_process');
const development = require('./development');
let electronApp = null;
try { electronApp = require('electron').app || null; } catch { /* Node-Testumgebung */ }

const TEST_STORE = development.storeTestEnabled(electronApp, process.env);
const STORE = !!process.windowsStore || TEST_STORE;
const SUBS = { mc_premium_monat: 'P1M', mc_premium_jahr: 'P1Y' };
const PRODUCTS = ['mc_lifetime', 'mc_premium_monat', 'mc_premium_jahr', 'mc_pack_retro', 'mc_pack_neon', 'mc_pack_natur', 'mc_pack_alle'];

let fake = { owned: [] }; // nur für Tests ohne Windows (SC_STORE_TEST=1)
function fakeHelper(args) {
  const products = [
    { token: 'mc_premium_monat', storeId: '9TEST0000001', price: '1,99 €', title: 'Premium Monat', sub: { period: 1, unit: 'Month', trial: false } },
    { token: 'mc_premium_jahr', storeId: '9TEST0000002', price: '9,99 €', title: 'Premium Jahr', sub: { period: 1, unit: 'Year', trial: true, trialPeriod: 7, trialUnit: 'Day' } },
    { token: 'mc_lifetime', storeId: '9TEST0000003', price: '34,99 €', title: 'Premium für immer' },
    { token: 'mc_pack_retro', storeId: '9TEST0000004', price: '1,99 €', title: 'Retro Film' },
    { token: 'mc_pack_neon', storeId: '9TEST0000005', price: '1,99 €', title: 'Neon Nacht' },
    { token: 'mc_pack_natur', storeId: '9TEST0000006', price: '1,99 €', title: 'Natur' },
    { token: 'mc_pack_alle', storeId: '9TEST0000007', price: '3,99 €', title: 'Alle Pakete' },
  ];
  if (args[0] === 'buy') { const p = products.find((x) => x.token === args[1]); if (p && !fake.owned.includes(p.token)) fake.owned.push(p.token); return { ok: !!p, status: p ? 'Succeeded' : 'NotPurchased' }; }
  return { ok: true, products, owned: fake.owned };
}
function helper(args) {
  if (TEST_STORE) return Promise.resolve(fakeHelper(args));
  const exe = path.join(process.resourcesPath || '', 'store', 'MCStore.exe');
  return new Promise((res) => execFile(exe, args, { windowsHide: true, timeout: 600000 }, (err, out) => {
    try { res(JSON.parse(String(out).trim().split(/\r?\n/).pop())); } catch { res({ ok: false, error: err ? err.message : 'Keine Antwort vom Store-Helfer' }); }
  }));
}
const unit = { Day: 'D', Week: 'W', Month: 'M', Year: 'Y' };
function toState(r) {
  if (!STORE) return { store: false, owned: [], products: [] };
  if (!r || (!r.products && r.ok === false)) return { store: true, owned: [], products: [], error: 'Microsoft Store nicht erreichbar' + (r && r.error ? ': ' + r.error : '') };
  const products = (r.products || []).filter((p) => PRODUCTS.includes(p.token)).map((p) => ({
    id: p.token, price: p.price, title: p.title || '', sub: SUBS[p.token] || null,
    trial: p.sub && p.sub.trial ? 'P' + p.sub.trialPeriod + (unit[p.sub.trialUnit] || 'D') : '',
  }));
  return { store: true, owned: [...(r.owned || [])], products, error: r.error || '' };
}
const STATUS = { NotPurchased: 'Kauf abgebrochen.', NetworkError: 'Keine Verbindung zum Microsoft Store.', ServerError: 'Der Microsoft Store meldet einen Fehler – bitte später erneut versuchen.' };
async function storeState(hwnd) { return toState(STORE ? await helper(['state', String(hwnd || 0)]) : null); }
async function storeBuy(token, hwnd) {
  if (!STORE) return { ...toState(null), msg: 'Käufe gibt es in der Microsoft-Store-Version.' };
  const r = await helper(['buy', token, String(hwnd || 0)]);
  const s = await storeState(hwnd); if (!r.ok) s.msg = STATUS[r.status] || r.error || 'Kauf nicht abgeschlossen.';
  return s;
}
// 1.5.0: Danke-Geschenke über SCTip.exe (eigener kleiner Helfer, löst das Verbrauchsgut nach dem Kauf sofort ein)
const TIPS = ['tip_small', 'tip_medium', 'tip_large'];
function tipHelper(args) {
  if (TEST_STORE) {
    const products = [{ token: 'tip_small', storeId: '9TESTTIP0001', price: '1,99 €', title: 'Kaffee' }, { token: 'tip_medium', storeId: '9TESTTIP0002', price: '4,99 €', title: 'Kuchen' }, { token: 'tip_large', storeId: '9TESTTIP0003', price: '9,99 €', title: 'Geschenk' }];
    if (args[0] === 'tip') return Promise.resolve({ ok: products.some((p) => p.token === args[1]), status: 'Succeeded', fulfilled: 'Succeeded' });
    if (args[0] === 'review') return Promise.resolve({ ok: true, status: 'Succeeded' });
    return Promise.resolve({ ok: true, products });
  }
  const exe = path.join(process.resourcesPath || '', 'store', 'SCTip.exe');
  return new Promise((res) => execFile(exe, args, { windowsHide: true, timeout: 600000 }, (err, out) => {
    try { res(JSON.parse(String(out).trim().split(/\r?\n/).pop())); } catch { res({ ok: false, error: err ? err.message : 'Keine Antwort vom Store-Helfer' }); }
  }));
}
async function tips(hwnd) { if (!STORE) return { store: false, products: [] }; const r = await tipHelper(['tips', String(hwnd || 0)]); return { store: true, products: (r.products || []).filter((p) => TIPS.includes(p.token)).map((p) => ({ id: p.token, price: p.price, title: p.title })), error: r.ok ? '' : (r.error || '') }; }
async function tip(token, hwnd) { if (!STORE || !TIPS.includes(token)) return { ok: false }; const r = await tipHelper(['tip', token, String(hwnd || 0)]); return { ok: !!r.ok, status: r.status || '', msg: r.ok ? '' : (STATUS[r.status] || r.error || 'Kauf nicht abgeschlossen.') }; }
async function review(hwnd) { if (!STORE) return { ok: false }; const r = await tipHelper(['review', String(hwnd || 0)]); return { ok: !!r.ok, status: r.status || '' }; }
module.exports = { STORE, SUBS, PRODUCTS, TIPS, storeState, storeBuy, tips, tip, review };
