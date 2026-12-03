/* Photo and text stay in memory until cleared or the app closes. */
'use strict';
const OcrText=(()=>{
 let text='',image='',zoom=1;
 const safeImage=value=>typeof value==='string'&&value.length<=1100000&&/^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(value);
 function photo(){return image?`<section class="ocr-photo"><button data-ocr="view" aria-label="View photo"><img src="${image}" alt="Source photo"><span>${icon('search')}</span></button><button class="icon-button" data-ocr="remove-photo" aria-label="Remove photo">${icon('close')}</button></section>`:'';}
 function markup(){return `<header class="start-header"><h1>Text</h1></header><div class="ocr-actions"><button class="primary" data-ocr="camera">${icon('camera')}Take photo</button><button class="secondary" data-ocr="import">${icon('image')}Import image</button></div><div id="ocr-photo">${photo()}</div><label class="ocr-label" for="ocr-text">Recognized text</label><textarea id="ocr-text" spellcheck="false" maxlength="100000" placeholder="Text from your photo appears here…">${esc(text)}</textarea><div class="ocr-footer"><button class="secondary" data-ocr="copy" ${text?'':'disabled'}>${icon('copy')}Copy text</button><button class="icon-button" data-ocr="clear" aria-label="Clear text" ${text?'':'disabled'}>${icon('trash')}</button></div>`;}
 function controls(){document.querySelectorAll('[data-ocr="copy"],[data-ocr="clear"]').forEach(b=>b.disabled=!text);}
 function update(){const field=document.querySelector('#ocr-text');if(field)field.value=text;const pane=document.querySelector('#ocr-photo');if(pane)pane.innerHTML=photo();controls();}

 document.addEventListener('input',e=>{if(e.target.id==='ocr-text'){text=e.target.value;controls();}});
 document.addEventListener('click',async e=>{
  const button=e.target.closest('[data-ocr]');if(!button)return;
  switch(button.dataset.ocr){
   case 'camera':if(window.Android){Android.captureText();}else toast('Photo capture is available in the Android app.');break;
   case 'import':if(window.Android){Android.pick('ocr');}else toast('Text recognition is available in the Android app.');break;
   case 'copy':if(!text)return;if(window.Android){Android.copyOcrText(text);toast('Text copied.');}else try{await navigator.clipboard.writeText(text);toast('Text copied.');}catch(e){document.querySelector('#ocr-text')?.select();toast('Select and copy the text.');}break;
   case 'clear':text='';update();break;
   case 'remove-photo':image='';update();break;
   case 'view':if(!image)return;zoom=1;modal('Photo',`<div class="ocr-photo-zoom"><button class="secondary" data-ocr="zoom-out" aria-label="Zoom out">−</button><output id="ocr-zoom">100%</output><button class="secondary" data-ocr="zoom-in" aria-label="Zoom in">+</button></div><div class="ocr-photo-full"><img id="ocr-full-image" src="${image}" alt="Source photo"></div>`);break;
   case 'zoom-in':case 'zoom-out':zoom=Math.max(1,Math.min(4,zoom+(button.dataset.ocr==='zoom-in'?.5:-.5)));const full=document.querySelector('#ocr-full-image');if(full){full.style.width=zoom*100+'%';document.querySelector('#ocr-zoom').textContent=zoom*100+'%';}break;
  }
 });
 window.nativeOcrStarted=()=>{activeOperation='ocr';busy('Reading text…');};
 window.nativeOcrImage=preview=>{if(!safeImage(preview))return;image=preview;text='';showPage('text-start');update();};
 window.nativeOcrResult=result=>{activeOperation=null;idle();text=String(result.text||'').replace(/[ \t]*(?:\r\n|[\r\n])(?:[ \t]*(?:\r\n|[\r\n]))*[ \t]*/g,' ').trim().slice(0,100000);if(safeImage(result.image))image=result.image;showPage('text-start');update();toast(text?(result.uncertain>0?'Text ready. Review unclear words.':'Text ready.'):'No text found. Try a sharper, well-lit photo.');};
 return {markup};
})();
