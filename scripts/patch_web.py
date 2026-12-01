from pathlib import Path

page = Path("app-src/app/page.tsx")
source = page.read_text(encoding="utf-8")

def replace_once(old: str, new: str, label: str):
    global source
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one match for {label}, found {count}")
    source = source.replace(old, new, 1)

replace_once(
"  const fileRef=useRef<HTMLInputElement>(null)\n",
"  const fileRef=useRef<HTMLInputElement>(null)\n  function nativeWidget(){return (window as any).Capacitor?.Plugins?.ScheduleWidget}\n",
"native bridge"
)

replace_once(
"  useEffect(()=>{ if(loaded) localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)) },[schedule,loaded])\n",
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,loaded])\n",
"schedule persistence and widget sync"
)

replace_once(
"  function exportJson(){const blob=new Blob([JSON.stringify({schedule},null,2)],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='uroki-schedule.json';a.click();URL.revokeObjectURL(url)}\n",
"  async function exportJson(){const json=JSON.stringify({schedule},null,2);const native=nativeWidget();if(native?.exportJson){try{const result=await native.exportJson({json});if(!result?.cancelled)setNotice('Резервная копия JSON сохранена.');}catch{setNotice('Не удалось сохранить JSON. Попробуй ещё раз.')}return}const blob=new Blob([json],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='uroki-schedule.json';document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1500)}\n",
"JSON export"
)

replace_once(
"Данные хранятся на этом устройстве в браузере.",
"Расписание хранится на этом устройстве. Чтобы добавить виджет, удерживай пустое место рабочего стола, открой «Виджеты» и выбери «Уроки».",
"widget instructions"
)




replace_once(
"const palette = ['#7c6cf2','#e58b45','#36a58a','#d66b91','#4f91d5','#b18a43','#7e8795','#a16bd1','#d16a55','#559b72']\n",
"const palette = ['#7c6cf2','#e58b45','#36a58a','#d66b91','#4f91d5','#b18a43','#7e8795','#a16bd1','#d16a55','#559b72']\nconst subjectPresets = [{name:'Алгебра',color:'#e85b45'},{name:'Геометрия',color:'#d97745'},{name:'Русский язык',color:'#9b70df'},{name:'Литература',color:'#b16bd1'},{name:'Английский язык',color:'#4f91d5'},{name:'История',color:'#b18a43'},{name:'Обществознание',color:'#c18a48'},{name:'География',color:'#36a58a'},{name:'Биология',color:'#559b72'},{name:'Химия',color:'#25a58a'},{name:'Физика',color:'#4f91d5'},{name:'Информатика',color:'#5577d5'},{name:'Физкультура',color:'#d66b55'},{name:'Музыка',color:'#d66b91'},{name:'ИЗО',color:'#a16bd1'},{name:'Технология',color:'#7e8795'},{name:'Разговоры о важном',color:'#7c6cf2'}]\nfunction subjectDefaultColor(subject:string){const s=subject.toLocaleLowerCase('ru').replace(/ё/g,'е');const preset=subjectPresets.find(p=>p.name.toLocaleLowerCase('ru')===s);if(preset)return preset.color;let hash=0;for(let i=0;i<s.length;i++)hash=(hash*31+s.charCodeAt(i))|0;return palette[Math.abs(hash)%palette.length]}\n",
"subject catalog and stable subject color"
)
replace_once(
"  const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0])\n",
"  const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0]); const [subjectColors,setSubjectColors]=useState<Record<string,string>>({})\n",
"subject color state"
)
replace_once(
"  useEffect(()=>{ try { const saved=localStorage.getItem('uroki-schedule-v1'); if(saved) setSchedule(JSON.parse(saved)) } catch{} setLoaded(true); if('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(()=>{}) },[])\n",
"  useEffect(()=>{ try { const savedColors=JSON.parse(localStorage.getItem('uroki-subject-colors-v1')||'{}'); setSubjectColors(savedColors); const saved=localStorage.getItem('uroki-schedule-v1'); if(saved){const data=JSON.parse(saved);setSchedule(Object.fromEntries(days.map(d=>[d,(data[d]||[]).map((l:any)=>({...l,color:savedColors[l.subject]||l.color||subjectDefaultColor(l.subject)}))])))} } catch{} setLoaded(true); if('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(()=>{}) },[])\n",
"load schedule and subject colors"
)
replace_once(
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,loaded])\n",
"  useEffect(()=>{ if(loaded) { localStorage.setItem('uroki-schedule-v1',JSON.stringify(schedule)); localStorage.setItem('uroki-subject-colors-v1',JSON.stringify(subjectColors)); nativeWidget()?.saveSchedule({json:JSON.stringify({schedule})}).catch(()=>{}) } },[schedule,subjectColors,loaded])\n",
"persist schedule and subject colors"
)
replace_once(
"  function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}\n",
"  function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}\n  function chooseSubject(name:string,defaultColor:string){setSubject(name);setColor(subjectColors[name]||defaultColor)}\n",
"subject selection handler"
)
import re
source, save_count = re.subn(
    r"  function saveLesson\(\)\{.*?setModal\(false\) \}",
    "  function saveLesson(){ if(!subject.trim()) return; const name=subject.trim(); const chosenColor=color||subjectColors[name]||subjectDefaultColor(name); const item={id:editing?.id||uid(),subject:name,room:room.trim(),start,end,color:chosenColor}; setSubjectColors(s=>({...s,[name]:chosenColor})); setSchedule(s=>{const next:any={...s}; for(const d of days) next[d]=(s[d]||[]).map(x=>x.subject===name?{...x,color:chosenColor}:x); if(editing) next[day]=(next[day]||[]).map((x:any)=>x.id===editing.id?item:x); else next[day]=[...(next[day]||[]),item]; return next});setModal(false) }",
    source, count=1
)
if save_count != 1:
    raise SystemExit("Could not patch saveLesson")
replace_once(
"      color: palette[lessonIndex % palette.length]\n",
"      color: subjectDefaultColor(subject)\n",
"Eljur import subject color"
)
replace_once(
"return [{id:uid(),subject,room:roomMatch?.[1]||'',start,end,color:palette[index%palette.length]}]",
"return [{id:uid(),subject,room:roomMatch?.[1]||'',start,end,color:subjectDefaultColor(subject)}]",
"table import subject color"
)
replace_once(
"color:x.color||palette[i%palette.length]",
"color:subjectDefaultColor(String(x.subject||x.title||x.name||'Урок'))",
"JSON import subject color"
)
replace_once(
"<label>Название предмета<input value={subject} onChange={e=>setSubject(e.target.value)} placeholder=\"Например, Математика\" autoFocus/></label>",
"<label>Предмет</label><div className=\"subject-catalog\">{subjectPresets.map(p=><button type=\"button\" key={p.name} className=\"small-btn\" onClick={()=>chooseSubject(p.name,p.color)} style={{borderColor:subject===p.name?(subjectColors[p.name]||p.color):undefined,background:subject===p.name?(subjectColors[p.name]||p.color)+'30':undefined}}><span style={{display:'inline-block',width:9,height:9,borderRadius:20,background:subjectColors[p.name]||p.color}}/>{p.name}</button>)}</div><label>Свой предмет<input value={subject} onChange={e=>{setSubject(e.target.value);setColor(subjectColors[e.target.value]||subjectDefaultColor(e.target.value))}} placeholder=\"Введи название своего предмета\" autoFocus/></label>",
"catalog in add lesson dialog"
)

# Backup metadata and per-subject weekly statistics.
replace_once(
"type Lesson = { id: string; subject: string; room: string; start: string; end: string; color: string }",
"type Lesson = { id: string; subject: string; room: string; start: string; end: string; color: string }",
"homework model"
)
replace_once(
"const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0]); const [subjectColors,setSubjectColors]=useState<Record<string,string>>({})",
"const [subject,setSubject]=useState(''); const [room,setRoom]=useState(''); const [start,setStart]=useState('08:30'); const [end,setEnd]=useState('09:10'); const [color,setColor]=useState(palette[0]); const [subjectColors,setSubjectColors]=useState<Record<string,string>>({})",
"homework state"
)
replace_once(
"function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}",
"function openAdd(){setEditing(null);setSubject('');setRoom('');setStart('08:30');setEnd('09:10');setColor(palette[0]);setModal(true)}",
"clear homework on new lesson"
)
replace_once(
"function openEdit(l:Lesson){setEditing(l);setSubject(l.subject);setRoom(l.room);setStart(l.start);setEnd(l.end);setColor(l.color);setModal(true)}",
"function openEdit(l:Lesson){setEditing(l);setSubject(l.subject);setRoom(l.room);setStart(l.start);setEnd(l.end);setColor(l.color);setModal(true)}",
"edit homework"
)
replace_once(
"const item={id:editing?.id||uid(),subject:name,room:room.trim(),start,end,color:chosenColor};",
"const item={id:editing?.id||uid(),subject:name,room:room.trim(),start,end,color:chosenColor};",
"save homework"
)
replace_once(
"color:subjectDefaultColor(String(x.subject||x.title||x.name||'Урок'))",
"color:x.color||subjectDefaultColor(String(x.subject||x.title||x.name||'Урок'))",
"preserve imported homework and colors"
)
replace_once(
"async function exportJson(){const json=JSON.stringify({schedule},null,2);",
"async function exportJson(){const json=JSON.stringify({format:'uroki-backup',version:2,exportedAt:new Date().toISOString(),schedule,subjectColors},null,2);",
"complete backup format"
)
replace_once(
"<label>Кабинет<input value={room} onChange={e=>setRoom(e.target.value)} placeholder=\"Например, 215\"/></label>",
"<label>Кабинет<input value={room} onChange={e=>setRoom(e.target.value)} placeholder=\"Например, 215\"/></label>",
"homework editor"
)
replace_once(
"</section>\n    {notice&&",
"</section>\n    <section className=\"summary-row\"><div className=\"summary-card\" style={{gridColumn:'1 / -1'}}><span>СТАТИСТИКА ПО ПРЕДМЕТАМ</span><div style={{display:'grid',gridTemplateColumns:'repeat(auto-fit,minmax(130px,1fr))',gap:10,marginTop:12}}>{Object.entries(Object.values(schedule).flat().reduce((acc:Record<string,number>,l)=>{acc[l.subject]=(acc[l.subject]||0)+1;return acc},{})).sort((a,b)=>b[1]-a[1]).map(([name,count])=><div key={name} style={{display:'flex',justifyContent:'space-between',gap:8}}><span>{name}</span><b>{count}</b></div>)}</div></div></section>\n    {notice&&",
"weekly subject statistics"
)


import re
source, import_color_count = re.subn(
    r"setSchedule\(preview\);setDay",
    "setSchedule(preview);setSubjectColors(Object.fromEntries(Object.values(preview).flat().map((l:any)=>[l.subject,l.color])));setDay",
    source, count=1
)
if import_color_count != 1:
    raise SystemExit("Could not preserve imported subject colors")

replace_once(
"function fileChosen(e:React.ChangeEvent<HTMLInputElement>){const f=e.target.files?.[0];if(!f)return;const reader=new FileReader();reader.onload=()=>setRaw(String(reader.result||''));reader.readAsText(f);e.target.value=''}",
"function fileChosen(e:React.ChangeEvent<HTMLInputElement>){const f=e.target.files?.[0];if(!f)return;if(f.size>5*1024*1024){setNotice('Файл слишком большой. Максимальный размер — 5 МБ.');e.target.value='';return}const reader=new FileReader();reader.onload=()=>setRaw(String(reader.result||''));reader.onerror=()=>setNotice('Не удалось прочитать файл. Попробуй другой файл.');reader.readAsText(f);e.target.value=''}",
"limit imported file size and handle read errors"
)


replace_once(
"    result[currentDay].push({",
"    if (result[currentDay].length >= 30 || Object.values(result).reduce((n,a)=>n+a.length,0) >= 120) continue\n    result[currentDay].push({",
"cap lessons parsed from Eljur HTML"
)
replace_once(
"  function importText(){const parsed=parseSchedule(raw);const count=Object.values(parsed).reduce((n,a)=>n+a.length,0);if(!count){setPreview(null);setNotice('Не удалось распознать расписание. Загрузи сохранённую страницу ЭлЖур в формате MHT/MHTML или HTML.');return}setPreview(parsed)}",
"  function importText(){if(raw.length>5*1024*1024){setPreview(null);setNotice('Текст слишком большой. Максимальный размер — 5 МБ.');return}const parsed=parseSchedule(raw);const count=Object.values(parsed).reduce((n,a)=>n+a.length,0);if(!count){setPreview(null);setNotice('Не удалось распознать расписание. Загрузи сохранённую страницу ЭлЖур в формате MHT/MHTML или HTML.');return}setPreview(parsed)}",
"limit pasted import size"
)
replace_once(
"    for (const key of Object.keys(source)) {",
"    if (!source || typeof source !== 'object') return result\n    let totalImported=0\n    for (const key of Object.keys(source)) {",
"validate imported schedule object"
)
replace_once(
"      result[day]=source[key].map((x:any,i:number)=>({id:uid(),subject:String(x.subject||x.title||x.name||'Урок'),room:String(x.room||x.cabinet||''),start:parseTime(String(x.start||x.time||'')),end:parseTime(String(x.end||'')),color:x.color||subjectDefaultColor(String(x.subject||x.title||x.name||'Урок'))}))",
"      const items=source[key].slice(0,Math.min(30,120-totalImported));totalImported+=items.length\n      result[day]=items.map((x:any)=>{const name=String(x?.subject||x?.title||x?.name||'Урок').slice(0,120);const importedColor=String(x?.color||'');return {id:uid(),subject:name,room:String(x?.room||x?.cabinet||'').slice(0,40),start:parseTime(String(x?.start||x?.time||'')),end:parseTime(String(x?.end||'')),color:/^#[0-9a-f]{6}$/i.test(importedColor)?importedColor:subjectDefaultColor(name)}})",
"bound and sanitize JSON imports"
)


source, table_cap_count = re.subn(
    r"result\[col\.day\]\.push\(\.\.\.parsed\)",
    "appendImportedLessons(result,col.day,parsed)",
    source
)
source, text_cap_count = re.subn(
    r"result\[current\]\.push\(\.\.\.parsed\)",
    "appendImportedLessons(result,current,parsed)",
    source
)
replace_once(
"function lessonFromCell(value: string, day: string, index: number, rowText=''): Lesson[] {",
"function appendImportedLessons(result:Schedule,day:string,lessons:Lesson[]){const total=Object.values(result).reduce((n,a)=>n+a.length,0);const allowed=Math.max(0,Math.min(30-(result[day]||[]).length,120-total));result[day].push(...lessons.slice(0,allowed))}\nfunction lessonFromCell(value: string, day: string, index: number, rowText=''): Lesson[] {",
"cap tabular and text import lesson counts"
)


config_path = Path("app-src/capacitor.config.ts")
if config_path.exists():
    config_text = config_path.read_text(encoding="utf-8")
    config_text = config_text.replace("  bundledWebRuntime: false,\n", "")
    config_path.write_text(config_text, encoding="utf-8")

manifest_path = Path("app-src/app/manifest.ts")
if manifest_path.exists():
    manifest_text = manifest_path.read_text(encoding="utf-8")
    manifest_text = manifest_text.replace('"any maskable"', '"maskable"').replace("'any maskable'", "'maskable'")
    manifest_path.write_text(manifest_text, encoding="utf-8")

page.write_text(source, encoding="utf-8")
print("Patched app: subject catalog, stable subject colors, custom color persistence and same-subject color propagation.")
