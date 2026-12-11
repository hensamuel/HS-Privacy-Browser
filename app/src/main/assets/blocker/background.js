"use strict";
// Listener síncrono: nenhuma consulta externa, nenhum registro de URL.
browser.webRequest.onBeforeRequest.addListener(
  details=>classify(details.url,details.type)?{cancel:true}:{},
  {urls:["<all_urls>"]},["blocking"]
);
