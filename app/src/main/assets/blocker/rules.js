/* Regras próprias, sem telemetria e sem scripts injetados nas páginas. */
"use strict";
const FILTER_HOSTS = Object.freeze([
  "doubleclick.net", "googlesyndication.com", "googleadservices.com",
  "adservice.google.com", "google-analytics.com", "googletagmanager.com",
  "analytics.google.com", "scorecardresearch.com", "adnxs.com",
  "advertising.com", "criteo.com", "criteo.net", "taboola.com",
  "outbrain.com", "rubiconproject.com", "pubmatic.com",
  "openx.net", "casalemedia.com", "adsrvr.org", "demdex.net",
  "quantserve.com", "hotjar.com", "hotjar.io", "mouseflow.com",
  "clarity.ms", "segment.io", "mixpanel.com",
  "amazon-adsystem.com", "adform.net", "adroll.com", "bidswitch.net",
  "bidgear.com", "lijit.com", "smaato.net", "smartadserver.com",
  "yieldmo.com", "yieldlab.net", "contextweb.com", "33across.com",
  "bluekai.com", "exelator.com", "tapad.com", "krxd.net", "rlcdn.com",
  "mathtag.com", "serving-sys.com", "media.net", "moatads.com",
  "doubleverify.com", "adsafeprotected.com", "innovid.com",
  "js-agent.newrelic.com", "nr-data.net", "fullstory.com", "logrocket.io",
  "heapanalytics.com", "api.amplitude.com", "api2.amplitude.com", "app.adjust.com",
  "appsflyer.com", "control.kochava.com", "demdex.com", "chartbeat.com",
  "parsely.com", "statcounter.com", "clicktale.net", "contentsquare.net"
]);
function normalizeHost(h){return h.toLowerCase().replace(/^\[|\]$/g,"").replace(/\.+$/,"")}
function isLocalHost(raw){
  const h=normalizeHost(raw);
  if(h==="localhost"||h.endsWith(".localhost")||h.endsWith(".local")||
     h.endsWith(".internal")||h.endsWith(".home.arpa")||h==="home.arpa")return true;
  if(h.includes(":")){
    // URL normaliza IPv6, inclusive representações IPv4 mapeadas.
    if(h==="::"||h==="::1"||h.startsWith("::ffff:")||/^f[cd]/.test(h)||/^fe[89ab]/.test(h)||/^ff/.test(h)||h.startsWith("64:ff9b:1:"))return true;
    return false;
  }
  if(!h.includes("."))return true;
  if(!/^\d+\.\d+\.\d+\.\d+$/.test(h))return false;
  const [a,b]=h.split(".").map(Number);
  return a===0||a===10||a===127||a===169&&b===254||a===172&&b>=16&&b<=31||
    a===192&&b===168||a===100&&b>=64&&b<=127||a===198&&(b===18||b===19)||a>=224;
}
function classify(url,type){
  let u;try{u=new URL(url)}catch{return null}
  if(!["http:","https:","ws:","wss:"].includes(u.protocol))return null;
  const host=normalizeHost(u.hostname);
  if(isLocalHost(host))return "local";
  // Filtros de publicidade não impedem navegação direta; LAN é bloqueada sempre.
  if(type!=="main_frame"&&FILTER_HOSTS.some(d=>host===d||host.endsWith("."+d)))return "tracker";
  return null;
}
if(typeof module!=="undefined")module.exports={classify,isLocalHost};
