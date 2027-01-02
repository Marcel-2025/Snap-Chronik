// Brücke zwischen Oberfläche und Hauptprozess (nur diese Funktionen sind erreichbar).
const { contextBridge, ipcRenderer } = require('electron');
const call = (ch) => (...a) => ipcRenderer.invoke(ch, ...a);
contextBridge.exposeInMainWorld('scNative', {
  adsSave: call('ads:save'),
  cap: { shot: call('cap:shot'), recMode: call('cap:recMode'), recSave: call('cap:recSave'), saveCard: call('cap:saveCard'), list: call('cap:list'), openDir: call('cap:openDir'), show: call('cap:show'), copyImage: call('cap:copyImage'), copyText: call('cap:copyText'), format: call('cap:format') },
  info: call('app:info'), settingsGet: call('settings:get'), settingsSet: call('settings:set'), skins: call('skins:get'), cities: call('cities:get'),
  libs: call('libs:list'), pickFolder: call('libs:pick'), addLib: call('libs:add'), renameLib: call('libs:rename'), changeLib: call('libs:change'), removeLib: call('libs:remove'), scan: call('libs:scan'), syncLib: call('libs:sync'), watchLib: call('libs:watch'), albums: call('albums:get'), saveShot: call('shot:save'), setAlbums: call('albums:set'), stop: call('job:stop'),
  index: call('index:get'), favs: call('favs:get'), setFavs: call('favs:set'), saveThumb: call('thumb:save'), thumbMissing: call('thumb:missing'), thumbNative: call('thumb:native'), ratios: call('ratios:get'),
  showFile: call('file:show'), trashDelete: call('trash:delete'), openFile: call('file:open'), openLink: call('link:open'), clipWrite: call('clip:write'), snapData: call('snap:data'), socialData: call('social:data'), socialSnapshots: call('social:snapshots'), socialCompare: call('social:compare'), socialSection: call('social:section'), socialThread: call('social:thread'), socialCsv: call('social:csv'),
  repairList: call('tool:repairList'), repair: call('tool:repair'), sortCopy: call('tool:sortCopy'), duplicates: call('tool:duplicates'),
  vault: { state: call('vault:state'), unlock: call('vault:unlock'), lock: call('vault:lock'), setPin: call('vault:setPin'), list: call('vault:list'), add: call('vault:add'), restore: call('vault:restore'), remove: call('vault:remove') },
  phoneStart: call('phone:start'), phoneStop: call('phone:stop'), storeState: call('store:state'), storeBuy: call('store:buy'), storeTips: call('store:tips'), storeTip: call('store:tip'), storeReview: call('store:review'),
  onProgress: (fn) => ipcRenderer.on('progress', (_e, p) => fn(p)),
  onLibChanged: (fn) => ipcRenderer.on('lib:changed', (_e, p) => fn(p)),
});
