import {tr,LANGS} from './locale.js';
import {uiEnglish,uiCore,uiAliases} from './ui-seed.js';
let current='tr';
const bundles={},families={};let staticNodes=[],staticAttrs=[];
export const currentUiLanguage=()=>current;
export function setUiLanguage(lang){current=LANGS[lang]?lang:'tr'}
export function setUiBundle(lang,ui={},family={}){bundles[lang]=ui;families[lang]=family}
export function uiText(value,lang=current,english){
 if(typeof value!=='string'||lang==='tr')return value;
 const translated=uiCore[lang]?.[value]??(uiAliases[value]?tr(lang,uiAliases[value]):undefined)??bundles[lang]?.[value]??uiEnglish[value]??english??value;
 // Preserve spacing of concatenated static prefixes/suffixes, not user data.
 return value.match(/^\s*/)[0]+String(translated).trim()+value.match(/\s*$/)[0];
}
export function localizedFamily(de,source){if(current==='tr')return source;return families[current]?.[de]||''}
export function applyStaticUI(capture=false){
 if(capture){
  const tree=document.createTreeWalker(document.documentElement,NodeFilter.SHOW_TEXT);
  let n;while((n=tree.nextNode())){if(n.parentElement.closest('script,style,[translate="no"]'))continue;const s=n.nodeValue.trim();if(s&&Object.hasOwn(uiEnglish,s))staticNodes.push([n,s,n.nodeValue.match(/^\s*/)[0],n.nodeValue.match(/\s*$/)[0]])}
  for(const el of document.querySelectorAll('[aria-label],[title],[placeholder],[alt]'))for(const k of ['aria-label','title','placeholder','alt']){const v=el.getAttribute(k);if(v&&Object.hasOwn(uiEnglish,v))staticAttrs.push([el,k,v])}
 }
 for(const [n,s,pre,post] of staticNodes)if(n.isConnected)n.nodeValue=pre+uiText(s)+post;
 for(const [el,k,v] of staticAttrs)if(el.isConnected)el.setAttribute(k,uiText(v));
 document.title='DeutschNivo · '+uiText('Akademik Almanca');
}
